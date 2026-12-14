#pragma once
// The node's "brain": who we are, who we have heard, the chat history, and
// the command lines that the Android app (Bluetooth) and the iPhone page
// (Wi-Fi) both use. Nothing in here knows about Bluetooth or HTTP.
//
// ---- Radio frames (one LoRa packet each, plain UTF-8 text) ----
//   A1|<src>|<msgId>|<room>|<nick>|<text>   chat message
//   A1W|<src>|<nick>                        "who is there?" (manual scan)
//   A1H|<src>|<nick>                        "here I am" (reply to A1W)
//   A1K|<src>|<msgId>                       "I got your direct message" (ACK)
//   A1R|<src>|<msgId>                       "I have read your direct messages up to this one"
// <src> is a 4-hex node ID, <msgId> 8 hex. Rooms: * everyone,
// #name a public group, @ABCD a direct message to node ABCD.
//
// ---- Lines the node sends to the phone ----
//   M|<id>|<nick>|<txPower>|<sent>|<heard>|<lastRssi>|<lastSnr>   status
//   P|<id>|<nick>|<rssi>|<snr>|<secondsAgo>                       a heard node
//   K|<msgId>                                                     a DM was delivered
//   R|<msgId>                                                     a DM was read (and the ones before it)
//   A1|...                                                        a chat message
//   OK|...  or  ERR|<reason>                                      reply to a command
//
// ---- Command lines the phone sends ----
//   STATE               everything above, once, ending with OK|STATE
//   SEND|<room>|<text>  send a chat message
//   SCAN                ask nearby nodes to answer
//   NICK|<name>         set this node's name
//   PWR|<dBm>           set transmit power
//   READ|<msgId>        the user has read this direct message: tell its sender

#include <Preferences.h>

// Defined in main.cpp
String sendFrame(String frame, bool respectDutyCycle);
bool setTxPower(int dBm);
void flash(uint8_t r, uint8_t g, uint8_t b);
// Defined in ble.h: pushes a line to the connected phone (if any)
void tellPhone(const String &line);

char myId[5];                 // e.g. "3F2A", from the chip's factory MAC address
String myNick;
int txPower = DEFAULT_TX_POWER_DBM;
uint32_t sentCount = 0, heardCount = 0;
float lastRssi = 0, lastSnr = 0;
String lastText = "-";        // shown on the OLED

String displayName() { return myNick.length() ? myNick : "Node " + String(myId); }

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

// Checks a chat frame. `incoming` = it came from the radio.
bool validChat(const String &frame, bool incoming) {
  if (!frame.startsWith("A1|") || frame.length() > 200 || hasControlChars(frame)) return false;
  String src = field(frame, 1), id = field(frame, 2), room = field(frame, 3);
  String nick = field(frame, 4), text = field(frame, 5, true);
  if (!isHex(src, 4) || !isHex(id, 8) || nick.length() > 20 || nick.indexOf('|') >= 0) return false;
  if (text.length() == 0 || text.length() > 140) return false;
  if (incoming && src == myId) return false;           // our own echo
  if (room == "*") return true;
  if (room.startsWith("#")) return room.length() >= 2 && room.length() <= 21;
  if (room.startsWith("@") && isHex(room.substring(1), 4))
    return incoming ? room.substring(1) == myId : room.substring(1) != myId;
  return false;                                         // a room we don't understand
}

// ---------- nodes we have heard ----------
struct Peer { String id, nick; float rssi, snr; uint32_t lastSeen; };
constexpr int MAX_PEERS = 24;
Peer peers[MAX_PEERS];
int peerCount = 0;

String peerLine(const Peer &p) {
  return "P|" + p.id + "|" + p.nick + "|" + String(p.rssi, 0) + "|" + String(p.snr, 1) +
         "|" + String((millis() - p.lastSeen) / 1000);
}

void heardNode(const String &id, const String &nick, float rssi, float snr) {
  if (!isHex(id, 4) || id == myId) return;
  int slot = -1;
  for (int i = 0; i < peerCount; i++) if (peers[i].id == id) slot = i;
  if (slot < 0) {                       // new node: take a free slot or the oldest one
    if (peerCount < MAX_PEERS) slot = peerCount++;
    else {
      slot = 0;
      for (int i = 1; i < MAX_PEERS; i++) if (peers[i].lastSeen < peers[slot].lastSeen) slot = i;
    }
    peers[slot].nick = "Node " + id;
  }
  peers[slot].id = id;
  if (nick.length() && nick.length() <= 20) peers[slot].nick = nick;
  peers[slot].rssi = rssi;
  peers[slot].snr = snr;
  peers[slot].lastSeen = millis();
  tellPhone(peerLine(peers[slot]));
}

// ---------- delivered direct messages (ACKs) ----------
constexpr int MAX_ACKS = 32;
String acked[MAX_ACKS];
int ackNext = 0;

void gotAck(const String &msgId) {
  if (!isHex(msgId, 8)) return;
  for (const String &a : acked) if (a == msgId) return;
  acked[ackNext] = msgId;
  ackNext = (ackNext + 1) % MAX_ACKS;
  tellPhone("K|" + msgId);
}

// ---------- read direct messages (read receipts) ----------
// Same idea as ACKs, but sent when the other person actually opens the chat.
// One A1R covers that message and every earlier one in the chat.
String readIds[MAX_ACKS];
int readNext = 0;

void gotRead(const String &msgId) {
  if (!isHex(msgId, 8)) return;
  for (const String &r : readIds) if (r == msgId) return;
  readIds[readNext] = msgId;
  readNext = (readNext + 1) % MAX_ACKS;
  tellPhone("R|" + msgId);
}

// ---------- chat history: last 24 messages, kept across restarts ----------
constexpr int HISTORY = 24;
String history[HISTORY];
unsigned historyCount = 0;            // total ever stored; slot = count % HISTORY
Preferences chatStore, cfgStore;
bool chatStoreOK = false;

void remember(const String &frame) {
  unsigned slot = historyCount++ % HISTORY;
  history[slot] = frame;
  if (chatStoreOK) chatStore.putString(("m" + String(slot)).c_str(), String(historyCount) + "|" + frame);
}

void loadHistory() {
  chatStoreOK = chatStore.begin("chat", false);
  if (!chatStoreOK) return;
  for (unsigned i = 0; i < HISTORY; i++) {
    String rec = chatStore.getString(("m" + String(i)).c_str(), "");
    if (!rec.length()) continue;
    unsigned n = rec.toInt();
    String frame = rec.substring(rec.indexOf('|') + 1);
    if (!frame.startsWith("A1|")) continue;
    history[i] = frame;
    if (n > historyCount) historyCount = n;
  }
}

// ---------- settings (name + power) ----------
void loadSettings() {
  cfgStore.begin("cfg", true);
  myNick = cfgStore.getString("nick", "");
  txPower = constrain(cfgStore.getInt("pwr", DEFAULT_TX_POWER_DBM), TX_POWER_MIN, TX_POWER_MAX);
  cfgStore.end();
}

void saveSettings() {
  cfgStore.begin("cfg", false);
  cfgStore.putString("nick", myNick);
  cfgStore.putInt("pwr", txPower);
  cfgStore.end();
}

String metaLine() {
  return "M|" + String(myId) + "|" + myNick + "|" + String(txPower) + "|" + String(sentCount) +
         "|" + String(heardCount) + "|" + String(lastRssi, 0) + "|" + String(lastSnr, 1);
}

// Everything the phone needs after connecting, one line each.
String stateLines() {
  String out = metaLine() + "\n";
  for (int i = 0; i < peerCount; i++) out += peerLine(peers[i]) + "\n";
  for (const String &a : acked) if (a.length()) out += "K|" + a + "\n";
  for (const String &r : readIds) if (r.length()) out += "R|" + r + "\n";
  for (unsigned i = 0; i < HISTORY; i++) {           // oldest first
    const String &f = history[(historyCount + i) % HISTORY];
    if (f.length()) out += f + "\n";
  }
  return out;
}

// ---------- replies we send a moment later (scan answers, ACKs) ----------
// Waiting a short random time stops several nodes answering at once.
struct Later { String frame; uint32_t at; };
Later later[4];

void sendLater(const String &frame, uint32_t minMs, uint32_t maxMs) {
  for (Later &l : later) if (!l.frame.length()) {
    l.frame = frame;
    l.at = millis() + minMs + esp_random() % (maxMs - minMs);
    return;
  }
}

void sendDueReplies() {                // called from loop()
  for (Later &l : later) if (l.frame.length() && (int32_t)(millis() - l.at) >= 0) {
    String f = l.frame;
    l.frame = "";
    sendFrame(f, false);               // tiny control packets skip the duty-cycle wait
  }
}

// ---------- a packet arrived over LoRa ----------
void onRadioFrame(const String &f, float rssi, float snr) {
  lastRssi = rssi;
  lastSnr = snr;
  String src = field(f, 1);

  if (f.startsWith("A1W|")) {                          // someone is scanning: answer
    heardNode(src, field(f, 2, true), rssi, snr);
    sendLater("A1H|" + String(myId) + "|" + displayName(), 120, 620);
    flash(0, 30, 30);
  } else if (f.startsWith("A1H|")) {                   // an answer to our scan
    heardNode(src, field(f, 2, true), rssi, snr);
    flash(0, 30, 30);
  } else if (f.startsWith("A1K|")) {                   // our DM was delivered
    heardNode(src, "", rssi, snr);
    gotAck(field(f, 2));
  } else if (f.startsWith("A1R|")) {                   // our DM was read
    heardNode(src, "", rssi, snr);
    gotRead(field(f, 2));
  } else if (validChat(f, true)) {                     // a chat message
    heardNode(src, field(f, 4), rssi, snr);
    remember(f);
    heardCount++;
    lastText = field(f, 4) + ": " + field(f, 5, true);
    tellPhone(f);
    if (field(f, 3) == "@" + String(myId))             // a DM to us: confirm it
      sendLater("A1K|" + String(myId) + "|" + field(f, 2), 80, 160);
    flash(0, 40, 0);
  } else {
    return;                                            // not ours: no status update
  }
  tellPhone(metaLine());
}

// ---------- a command line from the phone ----------
String runCommand(String line) {
  line.trim();
  String cmd = field(line, 0);

  if (cmd == "STATE") return stateLines() + "OK|STATE";   // the marker tells the app the history is complete

  if (cmd == "SEND") {
    String room = field(line, 1), text = field(line, 2, true);
    text.trim();
    char id[9];
    snprintf(id, sizeof id, "%08X", (unsigned)esp_random());
    String frame = "A1|" + String(myId) + "|" + id + "|" + room + "|" + myNick + "|" + text;
    if (!validChat(frame, false)) return "ERR|Check the room name and keep the message under 140 bytes";
    String err = sendFrame(frame, true);
    if (err.length()) return "ERR|" + err;
    sentCount++;
    remember(frame);
    tellPhone(frame);
    tellPhone(metaLine());
    return "OK|SENT|" + String(id);
  }

  if (cmd == "SCAN") {
    String err = sendFrame("A1W|" + String(myId) + "|" + displayName(), true);
    return err.length() ? "ERR|" + err : "OK|SCAN";
  }

  if (cmd == "READ") {                                 // the phone showed this DM to the user
    String msgId = field(line, 1);
    if (!isHex(msgId, 8)) return "ERR|Bad message ID";
    sendLater("A1R|" + String(myId) + "|" + msgId, 100, 400);
    return "OK|READ";
  }

  if (cmd == "NICK") {
    String nick = field(line, 1, true);
    nick.trim();
    if (nick.length() > 20 || nick.indexOf('|') >= 0 || hasControlChars(nick))
      return "ERR|Name: at most 20 bytes, no '|'";
    myNick = nick;
    saveSettings();
    tellPhone(metaLine());
    return "OK|NICK";
  }

  if (cmd == "PWR") {
    int p = constrain(field(line, 1).toInt(), TX_POWER_MIN, TX_POWER_MAX);
    if (!setTxPower(p)) return "ERR|Radio refused that power";
    txPower = p;
    saveSettings();
    tellPhone(metaLine());
    return "OK|PWR|" + String(p);
  }

  return "ERR|Unknown command";
}
