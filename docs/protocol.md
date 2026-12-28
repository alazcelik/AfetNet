# Mesh protocol

How AfetNet packets look and travel. The code is in `firmware/src/mesh.h`
(envelope, relaying, power, 10 % rule) and `firmware/src/node.h` (chat,
receipts). Checked in a simulation (`tests/mesh/`), **not yet on three real
nodes**.

## A packet = envelope + frame

One LoRa packet is one line of UTF-8 text. It starts with a 10-character
**envelope**, which every relay rewrites:

| Characters | Example | Meaning |
|---|---|---|
| 2 | `A2` | AfetNet, version 2. Anything else is ignored |
| 4 | `3F2A` | the node that sent **this copy** (writer or relay) |
| 1 | `3` | how many more times it may be passed on |
| 1 | `0` | attempt: 0 = first try, 1 = second try |
| 2 | `24` | transmit power + 10, so 24 = 14 dBm |

Then comes the **frame**, which never changes on the way:

| Frame | Meaning |
|---|---|
| `\|<from>\|<msgId>\|<room>\|<nick>\|<text>` | chat message. `from` 4-hex node ID, `msgId` 8 random hex, room `*` everyone, `#name` group, `@ABCD` direct message (DM). Nick ≤ 20 bytes, text ≤ 140 bytes |
| `K\|<from>\|<msgId>\|@<to>\|<link>` | ACK: "I got your DM". `link` = how well it was heard (below), empty if it came through a relay |
| `R\|<from>\|<msgId>\|@<to>` | read receipt; covers every earlier DM too |
| `W\|<from>\|<nick>` | scan: "who is there?" Never relayed |
| `H\|<from>\|<nick>` | scan answer, after a random 120–620 ms |

Example: `A23F2A3024|3F2A|0011AABB|*|Ada|Merhaba`

## Relaying: managed flooding

1. A node that hears a packet for the **first time** waits a random
   200–1000 ms, then sends it **once** more, with one relay less left.
2. A packet it has **already seen** is ignored. It remembers the last 64 (type,
   writer, message ID and attempt), so nothing goes round in circles.
3. A message is passed on **at most 3 times**.
4. Before sending, a node checks if it is receiving something, and waits.

Why flooding: no routing tables, and nobody has to know who is where. That suits
a disaster, where boxes move and get switched on and off.

**DMs save airtime.** If we heard the other node directly in the last 5 minutes,
the DM goes straight to it, without relays. No ACK after 2.5 s: it is sent once
more, at full power and with relays. A relay passes on DMs for others but never
stores or shows them. (They are still not encrypted: a LoRa receiver can read them.)

## Automatic power

LoRa at SF9 still works when the signal is about 12 dB weaker than the noise
(SNR −12.5 dB). Every packet says how much power it was sent with, so a
receiver can work out the **link**:

    link = SNR measured − power they used       (the SNR a 0 dBm packet would have)
    power needed = SNR wanted at the other side − link

*Example: a packet sent with 14 dBm arrives with SNR 4 dB. Link = 4 − 14 = −10.
To arrive there with SNR 0, we need 0 − (−10) = 10 dBm.*

| What is sent | Power |
|---|---|
| DM to a node we hear directly | SNR 0 dB there (12 dB spare). If it fails, the second try is at the maximum |
| Its ACK / read receipt | SNR 6 dB there, because nobody confirms an ACK |
| Message to everyone or a group | SNR 6 dB at the **weakest** node of the last 30 minutes; maximum if we know nobody |
| Relayed packets, scans, second tries | maximum: they must reach nodes we know nothing about |

The ACK carries the link the other side measured. That beats our own guess,
because their place may be noisier than ours. Links older than 5 minutes are
not used. The range is −9 to **14 dBm** (chip setting; the E22 adds about 9 dB),
so the firmware can't go over the legal limit.

For range tests the power can be **locked** in the app. Then every packet uses it.

What it's good for: less disturbance for other nodes, and less current while
sending. It does **not** add range.

## The 10 % rule

A node may send 10 % of the time, counted over an hour. Every millisecond on air
adds 11 ms of "debt"; debt goes away as time passes. Our own chat messages stop
at 15 s of debt (about 4 short messages in a row), relays and ACKs at 60 s, so
one busy chat can't stop the mesh.

## Limits we know about

- Two relays that send at the same moment can destroy each other's packet at a
  node that hears both. In the simulation with two relays side by side, 92 of
  100 messages to everyone arrived. DMs get a second try, these don't.
- Messages are not encrypted, and IDs can be faked.
- Nodes with the old firmware (`A1` packets) can't talk to this version.

### Phone ↔ node

The Android app (Bluetooth) and the Wi-Fi page use the same text lines.

Phone → node: `STATE`, `SEND|<room>|<text>`, `SCAN`, `NICK|<name>`, `PWR|AUTO`,
`PWR|<dBm>` (lock the power, −9…14; refused on the public Wi-Fi page),
`READ|<msgId>` (the user has seen this DM).

Node → phone: `M|id|nick|power|sent|heard|rssi|snr|AUTO or LOCK|relayed` (status),
`P|id|nick|rssi|snr|secondsAgo|via` (a known node; `via` = the relay, empty if
direct), `K|msgId` (DM delivered), `R|msgId` (DM read, and the ones before it),
`A1|...` (chat message), `H|msgId|relays|via` (that message was relayed), `OK|...` / `ERR|reason`. `STATE` ends with `OK|STATE`.

Bluetooth: one service (`0a2b71e5-…`), the phone writes lines to RX and gets
lines as notifications on TX; lines end with `\n` and may be split across BLE
packets. Wi-Fi: `GET /state`, `POST /cmd` (body = one command line).
