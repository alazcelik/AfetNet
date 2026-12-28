#pragma once
// How a message travels: the envelope around every packet, who we can hear,
// how much power to use, relaying, and staying inside the 10% rule.
// Nothing in here knows about chats, phones or the radio chip itself, so
// tests/mesh/ can run this exact code on a PC.
//
// ---- The envelope ----
// Every packet starts with 10 characters, for example  A2 3F2A 3 0 24 :
//   A2     AfetNet, version 2
//   3F2A   the node that sent THIS copy (a relay writes its own ID here)
//   3      how many more times it may be passed on
//   0      attempt: 0 = first try, 1 = second try
//   24     transmit power + 10, so 24 means 14 dBm
// After it comes the frame from node.h, without its "A1".
//
// ---- Relaying (managed flooding) ----
// A node that hears a packet for the FIRST time waits a short random moment
// and sends it once more, with one relay less left. Packets it has seen
// before are ignored, so nothing goes round in circles.
//
// ---- Automatic power ----
// LoRa at SF9 can still be decoded when it is about 12 dB weaker than the
// noise (SNR -12.5 dB). Every packet says how much power it was sent with, so
//     SNR we measured - power they used = the SNR a 0 dBm packet would have.
// We call that number the "link". It works in both directions, so
//     power we need = SNR we want there - link.
// An ACK also tells us how well WE were heard. That is better than our own
// guess, because the other place may be noisier than ours.

// Defined in main.cpp
bool radioSend(String packet, int dBm);   // sends and waits until it is out; false = radio error
bool radioBusy();                         // is somebody else sending right now?
void radioWaitQuiet();                    // wait (briefly) until nobody else is
// Defined in ble.h: pushes a line to the connected phone (if any)
void tellPhone(const String &line);

char myId[5];                 // e.g. "3F2A", from the chip's factory MAC address

// ---------- small text helpers ----------
bool isHex(const String &s, unsigned length) {
  if (s.length() != length) return false;
  for (char c : s) if (!isxdigit((unsigned char)c)) return false;
  return true;
}

// Returns field number `index` of a '|'-separated line. The last field
// (`rest` = true) keeps any '|' characters inside it.
String field(const String &line, int index, bool rest = false) {
  int start = 0;
  for (int i = 0; i < index; i++) {
    start = line.indexOf('|', start);
    if (start < 0) return "";
    start++;
  }
  int end = rest ? -1 : line.indexOf('|', start);
  return end < 0 ? line.substring(start) : line.substring(start, end);
}

bool hasControlChars(const String &s) {
  for (char c : s) if ((unsigned char)c < 32) return true;
  return false;
}

// ---------- the envelope ----------
constexpr unsigned ENVELOPE = 10;                     // its length in characters
struct Envelope { String via; int relaysLeft, attempt, power; };

String pack(const String &frame, int relaysLeft, int attempt, int dBm) {
  char start[40];
  snprintf(start, sizeof start, "A2%s%d%d%02d", myId, relaysLeft, attempt, dBm + 10);
  return String(start) + frame.substring(2);          // the envelope replaces "A1"
}

bool unpack(const String &packet, Envelope &e, String &frame) {
  if (packet.length() <= ENVELOPE || !packet.startsWith("A2") || hasControlChars(packet)) return false;
  for (unsigned i = 6; i < ENVELOPE; i++) if (!isdigit((unsigned char)packet[i])) return false;
  e.via = packet.substring(2, 6);
  e.relaysLeft = packet[6] - '0';
  e.attempt = packet[7] - '0';
  e.power = packet.substring(8, 10).toInt() - 10;
  frame = "A1" + packet.substring(ENVELOPE);
  return isHex(e.via, 4) && e.via != myId && e.relaysLeft <= MAX_RELAYS && e.power <= 22;
}

// ---------- packets we have already seen ----------
constexpr int SEEN = 64;
String seen[SEEN];
int seenNext = 0;

// Type + sender + message ID + attempt. A second attempt counts as a new
// packet, otherwise the relays would refuse to pass it on.
String seenKey(const String &frame, int attempt) {
  return frame.substring(2, 3) + field(frame, 1) + field(frame, 2) + String(attempt);
}

// True if we had it already. If not, it is remembered from now on.
bool seenBefore(const String &frame, int attempt) {
  String key = seenKey(frame, attempt);
  for (const String &s : seen) if (s == key) return true;
  seen[seenNext] = key;
  seenNext = (seenNext + 1) % SEEN;
  return false;
}

// ---------- nodes we know ----------
struct Peer {
  String id, nick;
  float rssi, snr;            // of the last packet (from the relay, if `via` is set)
  uint32_t lastSeen;
  String via;                 // "" = we hear it directly, otherwise the relay's ID
  float guess, told;          // the "link" (see top): our own guess / what its ACK told us
  uint32_t guessAt, toldAt;   // when, 0 = never
};
constexpr int MAX_PEERS = 24;
Peer peers[MAX_PEERS];
int peerCount = 0;

String peerLine(const Peer &p) {
  return "P|" + p.id + "|" + p.nick + "|" + String(p.rssi, 0) + "|" + String(p.snr, 1) +
         "|" + String((millis() - p.lastSeen) / 1000) + "|" + p.via;
}

Peer *findPeer(const String &id) {
  for (int i = 0; i < peerCount; i++) if (peers[i].id == id) return &peers[i];
  return nullptr;
}

// Finds the node, or adds it (in a free slot, or in place of the one not heard for longest).
Peer &getPeer(const String &id) {
  if (Peer *known = findPeer(id)) return *known;
  int slot = 0;
  if (peerCount < MAX_PEERS) slot = peerCount++;
  else for (int i = 1; i < MAX_PEERS; i++)
    if (millis() - peers[i].lastSeen > millis() - peers[slot].lastSeen) slot = i;
  peers[slot] = Peer{};
  peers[slot].id = id;
  peers[slot].nick = "Node " + id;
  return peers[slot];
}

bool isFresh(uint32_t at) { return at != 0 && millis() - at < LINK_FRESH_MS; }
bool hasLink(const Peer &p) { return isFresh(p.guessAt) || isFresh(p.toldAt); }

// We received a packet straight from this node.
void heardDirect(const String &id, const String &nick, float rssi, float snr, int theirPower) {
  Peer &p = getPeer(id);
  if (nick.length()) p.nick = nick;
  p.rssi = rssi;
  p.snr = snr;
  p.via = "";
  p.guess = snr - theirPower;
  p.lastSeen = p.guessAt = millis();
  tellPhone(peerLine(p));
}

// A message from this node reached us through a relay.
void heardThrough(const String &id, const String &nick, const String &via, float rssi, float snr) {
  Peer &p = getPeer(id);
  if (nick.length()) p.nick = nick;
  p.lastSeen = millis();
  if (!hasLink(p)) {          // a direct link, if we have one, is worth more
    p.via = via;
    p.rssi = rssi;
    p.snr = snr;
  }
  tellPhone(peerLine(p));
}

// ---------- automatic power ----------
bool powerLocked = false;     // range tests: always use lockedPower
int lockedPower = DEFAULT_LOCK_DBM;
int lastPower = TX_POWER_MAX; // what the last packet was sent with (for the phone and the screen)

int powerForLink(float link, float wantedSnr) {
  return constrain((int)ceilf(wantedSnr - link), TX_POWER_MIN, TX_POWER_MAX);
}

// One node we hear directly. What it told us counts more than our own guess.
int powerFor(const Peer &p, float wantedSnr) {
  if (!hasLink(p)) return TX_POWER_MAX;
  return powerForLink(isFresh(p.toldAt) ? p.told : p.guess, wantedSnr);
}

// Everybody: enough for the weakest node of the last half hour. Nobody
// confirms these messages, so when we are not sure we use the maximum.
int powerForEveryone() {
  int power = TX_POWER_MIN;
  bool any = false;
  for (int i = 0; i < peerCount; i++) {
    const Peer &p = peers[i];
    if (millis() - p.lastSeen > PEER_RECENT_MS) continue;
    if (!hasLink(p)) return TX_POWER_MAX;            // it exists, but how well does it hear us?
    float link = 99;                                 // the worse of the two numbers, to be safe
    if (isFresh(p.guessAt)) link = min(link, p.guess);
    if (isFresh(p.toldAt)) link = min(link, p.told);
    power = max(power, powerForLink(link, SNR_WANTED_SAFE));
    any = true;
  }
  return any ? power : TX_POWER_MAX;
}

// ---------- the 10% rule ----------
// In this band a node may send 10% of the time, counted over an hour. Every
// millisecond on air adds 11 ms of "debt", and debt goes away as time passes.
// Our own chats stop at a small debt; relays and ACKs may go further, so a
// busy chat can't stop the mesh. 11 instead of 10 leaves room for that.
uint32_t debtMs = 0, debtAt = 0;

uint32_t airtimeDebt() {
  uint32_t passed = millis() - debtAt;
  debtMs = passed >= debtMs ? 0 : debtMs - passed;
  debtAt = millis();
  return debtMs;
}

// ---------- sending ----------
uint32_t relayedCount = 0;

// Puts a frame in its envelope and sends it now. Returns "" or an error.
String sendFrame(const String &frame, int relays, int attempt, int dBm, uint32_t maxDebt) {
  uint32_t debt = airtimeDebt();
  if (debt > maxDebt) return "Wait " + String((debt - maxDebt + 999) / 1000) + " s (10% duty cycle)";
  if (powerLocked) dBm = lockedPower;
  radioWaitQuiet();
  uint32_t start = millis();
  bool ok = radioSend(pack(frame, relays, attempt, dBm), dBm);
  uint32_t airtime = millis() - start;
  airtimeDebt();
  debtMs += 11 * airtime;
  if (!ok) return "Radio error";
  lastPower = dBm;
  seenBefore(frame, attempt);                        // so we ignore it when a relay repeats it
  return "";
}

// Frames that go out a moment later: relays, ACKs, scan answers, second tries.
// The random wait stops several nodes from answering at the same time.
struct Later { String frame; int relays, attempt, dBm; uint32_t at; };
Later later[8];

void sendLater(const String &frame, int relays, int attempt, int dBm, uint32_t minMs, uint32_t maxMs) {
  for (Later &l : later) if (!l.frame.length()) {
    l = {frame, relays, attempt, dBm, millis() + minMs + esp_random() % (maxMs - minMs)};
    return;
  }                                                  // all 8 slots full: this one is lost
}

void sendDueFrames() {                               // called from loop()
  airtimeDebt();
  for (Later &l : later) {
    if (!l.frame.length() || (int32_t)(millis() - l.at) < 0) continue;
    if (radioBusy()) {                               // let the other one finish, then wait a bit again
      l.at = millis() + 50 + esp_random() % 300;
      continue;
    }
    Later now = l;
    l.frame = "";
    String err = sendFrame(now.frame, now.relays, now.attempt, now.dBm, DEBT_LIMIT_MESH_MS);
    if (!err.length() && field(now.frame, 1) != myId) relayedCount++;
    return;                                          // one per loop(): listen in between
  }
}

// Passes a packet on. Always at full power: a relay is there to reach nodes
// that the sender (and maybe we) know nothing about.
void relay(const String &frame, const Envelope &e) {
  sendLater(frame, e.relaysLeft - 1, e.attempt, TX_POWER_MAX, 200, 1000);
}
