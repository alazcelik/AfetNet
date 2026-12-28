"""Runs several AfetNet nodes (the real firmware code) in a pretend radio world.

    python3 tests/mesh/test_mesh.py

The radio world: every pair of nodes has a path loss. A packet arrives if its
SNR is above -12.5 dB (SF9), the receiver was not sending itself, and no other
packet of similar strength overlapped it. No hardware needed. It checks the
logic, not real range.
"""
import ctypes as C
import math
import random
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TMP = Path(tempfile.mkdtemp())
SNR_LIMIT = -12.5
NOISE = -117                       # dBm, thermal noise in 125 kHz + the receiver's own
PA_GAIN = 9                        # the E22's amplifier
SEND, BUSY, PHONE = C.CFUNCTYPE(C.c_int, C.c_char_p, C.c_int), C.CFUNCTYPE(C.c_int), C.CFUNCTYPE(None, C.c_char_p)


def build():
    lib = TMP / "node.so"
    (TMP / "Preferences.h").touch()            # host.cpp brings its own
    subprocess.run(["g++", "-std=gnu++17", "-O1", "-g", "-Wall", "-shared", "-fPIC", "-fno-gnu-unique",
                    "-I", TMP,
                    "-o", lib, HERE / "host.cpp"], check=True)
    return lib


def airtime_ms(n):                 # LoRa formula: SF9, 125 kHz, CR 4/7, preamble 8, CRC on
    symbols = 8 + math.ceil((8 * n - 4 * 9 + 28 + 16) / (4 * 9)) * 7
    return round((8 + 4.25 + symbols) * 512 / 125)


class Node:
    count = 0

    def __init__(self, world, name):
        Node.count += 1
        self.world, self.id, self.phone, self.inbox, self.extra_noise = world, name, [], [], 0
        copy = TMP / f"node{Node.count}.so"
        shutil.copy(LIB, copy)
        self.lib = C.CDLL(str(copy))
        self.lib.command.restype = C.c_char_p
        self.lib.getClock.restype = C.c_uint32
        self.lib.receive.argtypes = [C.c_char_p, C.c_float, C.c_float]
        self.calls = SEND(self.send), BUSY(self.busy), PHONE(lambda l: self.phone.append(l.decode(errors="replace")))
        self.lib.start(name.encode(), world.rng.randrange(1, 2**31), *self.calls)

    def send(self, packet, dbm):
        ms = airtime_ms(len(packet))
        self.world.on_air.append(dict(who=self, start=self.world.now, end=self.world.now + ms,
                                      packet=packet, dbm=dbm))
        self.world.log.append((self.world.now, self.id, packet.decode(errors="replace"), dbm, ms))
        return ms

    def busy(self):                # our radio notices a packet about 25 ms after it starts
        return int(any(t["who"] is not self and t["start"] + 25 < self.world.now < t["end"]
                       and self.world.snr(t, self) > SNR_LIMIT for t in self.world.on_air))

    def cmd(self, line, public=False):
        self.lib.setClock(max(self.world.now, self.lib.getClock()))
        return self.lib.command(line.encode(), int(public)).decode()

    def texts(self):
        return [l.split("|", 5)[5] for l in self.phone if l.startswith("A1|")]

    def lines(self, kind):
        return [l for l in self.phone if l.startswith(kind + "|")]


class World:
    def __init__(self, names, seed=1):
        self.rng, self.now, self.on_air, self.log, self.loss = random.Random(seed), 1000, [], [], {}
        self.nodes = [Node(self, n) for n in names]

    def link(self, a, b, loss):    # path loss in dB, both directions
        self.loss[a, b] = self.loss[b, a] = loss

    def snr(self, t, to):
        loss = self.loss.get((t["who"], to), 999)
        return t["dbm"] + PA_GAIN - loss - NOISE - to.extra_noise

    def deliver(self, t):
        for n in self.nodes:
            snr = self.snr(t, n)
            if n is t["who"] or snr < SNR_LIMIT:
                continue
            others = [o for o in self.on_air if o is not t and o["start"] < t["end"] and o["end"] > t["start"]]
            if any(o["who"] is n or self.snr(o, n) > snr - 6 for o in others):
                continue               # it was sending itself, or two packets collided
            rssi = t["dbm"] + PA_GAIN - self.loss[t["who"], n]
            n.inbox.append((t["packet"], rssi, min(snr, 11)))   # the chip never reports much more than 11 dB

    def run(self, seconds):
        for _ in range(int(seconds * 200)):
            self.now += 5
            for t in [t for t in self.on_air if t["end"] <= self.now and not t.get("done")]:
                t["done"] = True
                self.deliver(t)
            self.on_air = [t for t in self.on_air if t["end"] > self.now - 3000]
            for n in self.nodes:
                if n.lib.getClock() > self.now:
                    continue           # still busy sending
                n.lib.setClock(self.now)
                while n.inbox:
                    n.lib.receive(*n.inbox.pop(0))
                n.lib.loopOnce()

    def sent(self, kind=None):     # packets on air; kind "|" chat, K, R, W, H
        return [l for l in self.log if kind is None or l[2][10] == kind]


NEAR, OK, FAR = 90, 125, 145       # path loss: next to each other / a few streets / hardly / 999 = nothing


def line(n, loss=OK, seed=1):      # A - B - C - ... each node only hears its neighbours
    w = World([f"{i + 0xA0:02X}{i + 0xA0:02X}" for i in range(n)], seed)
    for a, b in zip(w.nodes, w.nodes[1:]):
        w.link(a, b, loss)
    return w


# ---------------------------------------------------------------- the tests

def test_message_reaches_c_only_through_b():
    w = line(3); a, b, c = w.nodes
    assert a.cmd("SEND|*|Merhaba").startswith("OK|SENT")
    w.run(10)
    assert b.texts() == ["Merhaba"] and c.texts() == ["Merhaba"], "everyone gets it exactly once"
    assert c.lines("H")[0].endswith(f"|1|{b.id}"), "C knows it came through B"
    assert len(w.sent("|")) == 3, "each node sends it once, then it stops"
    w = line(3); a, b, c = w.nodes
    w.link(a, b, 999); w.link(b, c, 999)                               # and without B?
    a.cmd("SEND|*|Merhaba"); w.run(10)
    assert c.texts() == []


def test_dm_through_relay_is_private_and_confirmed():
    w = line(3); a, b, c = w.nodes
    msg = a.cmd(f"SEND|@{c.id}|gizli").split("|")[2]
    w.run(15)
    assert c.texts() == ["gizli"] and b.texts() == []
    assert msg not in b.cmd("STATE"), "the relay must not store it"
    assert a.lines("K") == ["K|" + msg] and b.lines("K") == []
    assert len(w.sent("|")) == 2, "one relay, no second try"
    assert c.cmd("READ|" + msg) == "OK|READ"
    w.run(10)
    assert a.lines("R") == ["R|" + msg] and b.lines("R") == []


def test_at_most_three_relays():
    w = line(6); w.nodes[0].cmd("SEND|*|x"); w.run(20)
    assert [len(n.texts()) for n in w.nodes] == [1, 1, 1, 1, 1, 0], "relayed by 3 nodes, so the 6th gets nothing"


def test_everyone_in_range():
    w = World(["A0A0", "B0B0", "C0C0", "D0D0", "E0E0"])
    for i, a in enumerate(w.nodes):
        for b in w.nodes[i + 1:]:
            w.link(a, b, OK)
    w.nodes[0].cmd("SEND|#ekip|hi"); w.run(15)
    assert all(n.texts() == ["hi"] for n in w.nodes)
    assert len(w.sent("|")) == 5


def test_power_goes_down_when_close_and_up_when_far():
    w = line(2, NEAR); a, b = w.nodes
    for i in range(5):
        assert a.cmd(f"SEND|@{b.id}|{i}").startswith("OK"); w.run(12)
    powers = [l[3] for l in w.sent("|")]
    assert powers[0] == 14 and powers[-1] == -9 and powers == sorted(powers, reverse=True), powers
    w.link(a, b, 138)                       # B walks away: the first try is too weak now
    assert a.cmd(f"SEND|@{b.id}|uzak").startswith("OK"); w.run(12)
    tries = w.sent("|")[5:]
    assert [t[3] for t in tries] == [-9, 14], tries
    assert b.texts() == ["0", "1", "2", "3", "4", "uzak"] and len(a.lines("K")) == 6
    w.log.clear()
    a.cmd(f"SEND|@{b.id}|hala uzak"); w.run(12)
    assert len(w.sent("|")) == 1 and w.sent("|")[0][3] > 5, "it learned: strong enough at once"


def test_noisy_receiver_is_learned_from_the_ack():
    w = line(2, 115); a, b = w.nodes
    b.extra_noise = 12                      # B stands next to something noisy, A can't know that
    b.cmd("SEND|*|hi"); w.run(5)            # so A's own guess is too good
    a.cmd(f"SEND|@{b.id}|1"); w.run(15)
    a.cmd(f"SEND|@{b.id}|2"); w.run(15)
    last = w.sent("|")[-1]
    assert b.texts() == ["hi", "1", "2"] and w.snr(dict(who=a, dbm=last[3]), b) >= -1, last


def test_message_to_everyone_reaches_the_weakest_known_node():
    w = line(3, NEAR); a, b, c = w.nodes; w.link(a, c, 133)
    b.cmd("SEND|*|b"); w.run(6); c.cmd("SEND|*|c"); w.run(6)
    w.log.clear()
    a.cmd("SEND|*|to all"); w.run(8)
    assert w.sent("|")[0][3] >= 6, "C is far, so not at the power B would need"
    w = line(2, NEAR); w.nodes[0].cmd("SEND|*|x")
    assert w.sent("|")[0][3] == 14, "knows nobody: maximum"


def test_lost_ack():
    w = line(2, OK); a, b = w.nodes
    b.cmd("SEND|*|hi"); w.run(5)
    w.link(a, b, 999); w.loss[a, b] = OK    # B hears A, but A hears nothing back
    w.log.clear()
    a.cmd(f"SEND|@{b.id}|once"); w.run(12)
    assert len([l for l in w.sent("|") if l[1] == a.id]) == 2 and b.texts() == ["hi", "once"]
    assert len(w.sent("K")) == 2 and a.lines("K") == []


def test_locked_power_and_who_may_change_it():
    w = line(3); a, b, c = w.nodes
    for bad in ("PWR|22", "PWR|15", "PWR|-10", "PWR|", "PWR|x", "PWR|5 dBm"):
        assert a.cmd(bad).startswith("ERR"), bad
    assert a.cmd("PWR|14", public=True).startswith("ERR") and b.cmd("NICK|Ada", public=True) == "OK|NICK"
    for n in w.nodes:
        assert n.cmd("PWR|3") == "OK|PWR|3"
    a.cmd(f"SEND|@{c.id}|x"); a.cmd("SCAN"); w.run(20)
    assert {l[3] for l in w.log} == {3}, "locked: every packet, also relays and ACKs"
    assert "|LOCK|" in a.cmd("STATE") and a.cmd("PWR|AUTO") == "OK|PWR|AUTO" and "|AUTO|" in a.cmd("STATE")


def test_scan_shows_only_direct_neighbours():
    w = line(3); a, b, c = w.nodes; b.cmd("NICK|Bora")
    a.cmd("SCAN"); w.run(3)
    assert len(w.sent("W")) == 1 and len(w.sent("H")) == 1
    assert a.lines("P")[-1].startswith(f"P|{b.id}|Bora|") and not any(c.id in l for l in a.lines("P"))


def test_ten_percent_rule():
    w = line(3); a, b, c = w.nodes; refused = 0
    for i in range(1500):                   # everybody types as fast as possible for an hour and more
        for n in w.nodes:
            refused += n.cmd(f"SEND|*|{'x' * 100}{i}").startswith("ERR|Wait")
        w.run(3)
    assert refused > 100
    for n in w.nodes:
        mine = [(l[0], l[4]) for l in w.log if l[1] == n.id]
        for start in range(0, 900_000, 60_000):
            used = sum(ms for t, ms in mine if start <= t < start + 3_600_000)
            assert used <= 360_000, (n.id, used)


def test_power_never_above_the_limit():
    w = line(4, 140, seed=5)
    for i in range(30):
        w.nodes[i % 4].cmd(f"SEND|{['*', '@' + w.nodes[(i + 2) % 4].id][i % 2]}|{i}"); w.run(8)
    assert max(l[3] for l in w.log) <= 14 and min(l[3] for l in w.log) >= -9


def test_garbage_from_the_air():
    w = line(2); a = w.nodes[0]; r = random.Random(3)
    good = b"A2BBBB3024|BBBB|0011AABB|*|Ada|hi"
    old = [b"A1|BBBB|0011AABB|*|Ada|hi", b"A2A0A03024|BBBB|0011AABB|*|Ada|own ID as relay", b"A2BBBB9024|BBBB|0011AABB|*|A|x",
           b"A2BBBB3024H|BBBB|bad|name", b"A2BBBB3024K|BBBB|0011AABB|nobody|", b"", b"A2"]
    for p in old:
        a.lib.receive(p, -80, 5)
    assert a.phone == []
    for _ in range(20000):
        p = bytearray(good)
        for _ in range(r.randrange(1, 6)):
            p[r.randrange(len(p))] = r.randrange(1, 256)
        a.lib.receive(bytes(p[:r.randrange(len(p) + 1)]), -80, 5)
    a.lib.receive(good.replace(b"0011AABB", b"99999999"), -80, 5)
    assert a.texts()[-1] == "hi"


def test_many_random_messages():        # two relays, B and D, both hear A and C (a diamond)
    got = total = 0
    for seed in range(1, 6):
        w = World(["AAAA", "BBBB", "CCCC", "DDDD"], seed); a, b, c, d = w.nodes
        for x, y in ((a, b), (b, c), (a, d), (d, c), (b, d)):
            w.link(x, y, OK)
        for i in range(20):
            a.cmd(f"SEND|*|{i}"); w.run(8)
        assert len(c.texts()) == len(set(c.texts())), "no doubles"
        got += len(c.texts()); total += 20
    print(f"    A->C through two relays: {got} of {total} arrived")
    assert got >= 0.9 * total


if __name__ == "__main__":
    LIB = build()
    tests = [(n, f) for n, f in list(globals().items()) if n.startswith("test_")]
    failed = 0
    for name, test in tests:
        try:
            test()
            print("ok    ", name)
        except AssertionError as e:
            failed += 1
            import traceback
            print("FAILED", name, "line", traceback.extract_tb(e.__traceback__)[-1].lineno, str(e)[:300])
    shutil.rmtree(TMP)
    print(f"{len(tests) - failed} of {len(tests)} passed")
    sys.exit(bool(failed))
