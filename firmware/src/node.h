#pragma once
// The node's "brain": the chat, its history, delivery and read receipts, and
// the command lines that the Android app (Bluetooth) and the iPhone page
// (Wi-Fi) both use. How packets travel (envelope, relaying, power) is in mesh.h.
//
// ---- Frames (plain UTF-8 text; on the air the envelope replaces "A1") ----
//   A1|<from>|<msgId>|<room>|<nick>|<text>   chat message
//   A1K|<from>|<msgId>|<to>|<link>           "I got your direct message" (ACK)
//   A1R|<from>|<msgId>|<to>                  "I have read your direct messages up to this one"
//   A1W|<from>|<nick>                        "who is there?" (manual scan, never relayed)
//   A1H|<from>|<nick>                        "here I am" (reply to A1W)
// <from> is a 4-hex node ID, <msgId> 8 hex. Rooms: * everyone,
// #name a public group, @ABCD a direct message to node ABCD. <to> is also @ABCD.
// <link> = how well we heard you (see mesh.h), empty if it came through a relay.
//
// ---- Lines the node sends to the phone ----
//   M|<id>|<nick>|<power>|<sent>|<heard>|<lastRssi>|<lastSnr>|<AUTO or LOCK>|<relayed>   status
//   P|<id>|<nick>|<rssi>|<snr>|<secondsAgo>|<via>   a node we know; via = the relay, empty if direct
//   K|<msgId>                                       a DM was delivered
//   R|<msgId>                                       a DM was read (and the ones before it)
//   A1|...                                          a chat message
//   H|<msgId>|<relays>|<via>                        that message came through relays
//   OK|...  or  ERR|<reason>                        reply to a command
//
// ---- Command lines the phone sends ----
//   STATE               everything above, once, ending with OK|STATE
//   SEND|<room>|<text>  send a chat message
//   SCAN                ask nearby nodes to answer
//   NICK|<name>         set this node's name
//   PWR|AUTO            pick the transmit power automatically (normal)
//   PWR|<dBm>           lock the transmit power, for range tests (app only)
//   READ|<msgId>        the user has read this direct message: tell its sender

#include <Preferences.h>
#include "mesh.h"

// Defined in main.cpp
void flash(uint8_t r, uint8_t g, uint8_t b);

String myNick;
uint32_t sentCount = 0, heardCount = 0;
float lastRssi = 0, lastSnr = 0;
String lastText = "-";        // shown on the OLED

String displayName() { return myNick.length() ? myNick : "Node " + String(myId); }

bool isNodeRoom(const String &room) { return room.startsWith("@") && isHex(room.substring(1), 4); }
bool isMe(const String &room) { return room == "@" + String(myId); }

bool validNick(const String &nick) {
  return nick.length() <= 20 && nick.indexOf('|') < 0 && !hasControlChars(nick);
}

// Checks a chat frame, ours or one from the radio.
bool validChat(const String &frame) {
  if (!frame.startsWith("A1|") || frame.length() > 200 || hasControlChars(frame)) return false;
  String room = field(frame, 3), text = field(frame, 5, true);
  if (!isHex(field(frame, 1), 4) || !isHex(field(frame, 2), 8) || !validNick(field(frame, 4))) return false;
  if (text.length() == 0 || text.length() > 140) return false;
  if (room.startsWith("#")) return room.length() >= 2 && room.length() <= 21;
  return room == "*" || isNodeRoom(room);
}

// ---------- delivered direct messages (ACKs) ----------
constexpr int MAX_ACKS = 32;
String acked[MAX_ACKS];
int ackNext = 0;

// Direct messages still waiting for their ACK.
struct Waiting { String frame; uint32_t until; };
Waiting waiting[4];

void waitForAck(const String &frame, uint32_t ms) {
  for (Waiting &w : waiting) if (!w.frame.length()) { w = {frame, millis() + ms}; return; }
}                                      // all full: that message just doesn't get a second try

void gotAck(const String &msgId) {
  for (Waiting &w : waiting) if (w.frame.length() && field(w.frame, 2) == msgId) w.frame = "";
  for (const String &a : acked) if (a == msgId) return;
  acked[ackNext] = msgId;
  ackNext = (ackNext + 1) % MAX_ACKS;
  tellPhone("K|" + msgId);
}

// No ACK in time: what we believed about that node was wrong, so forget it,
// and try once more at full power with the relays helping.
void retryUnanswered() {               // called from loop()
  for (Waiting &w : waiting) if (w.frame.length() && (int32_t)(millis() - w.until) >= 0) {
    if (Peer *p = findPeer(field(w.frame, 3).substring(1))) p->guessAt = p->toldAt = 0;
    sendLater(w.frame, MAX_RELAYS, 1, TX_POWER_MAX, 0, 300);
    w.frame = "";
  }
}

// ---------- read direct messages (read receipts) ----------
// Same idea as ACKs, but sent when the other person actually opens the chat.
// One A1R covers that message and every earlier one in the chat.
String readIds[MAX_ACKS];
int readNext = 0;

void gotRead(const String &msgId) {
  for (const String &r : readIds) if (r == msgId) return;
  readIds[readNext] = msgId;
  readNext = (readNext + 1) % MAX_ACKS;
  tellPhone("R|" + msgId);
}

// Sends an ACK or read receipt. Straight to the node if we just heard it well
// enough to know the power, otherwise through the relays.
void sendReceipt(const String &frame, const String &to, bool direct, int attempt, uint32_t minMs, uint32_t maxMs) {
  Peer *p = findPeer(to);
  if (direct && attempt == 0 && p && hasLink(*p))
    sendLater(frame, 0, attempt, powerFor(*p, SNR_WANTED_SAFE), minMs, maxMs);
  else
    sendLater(frame, MAX_RELAYS, attempt, TX_POWER_MAX, minMs, maxMs);
}

// ---------- chat history: last 24 messages, kept across restarts ----------
constexpr int HISTORY = 24;
String history[HISTORY];
String historyVia[HISTORY];           // "<relays>|<via>" if it came through relays (not kept across restarts)
unsigned historyCount = 0;            // total ever stored; slot = count % HISTORY
Preferences chatStore, cfgStore;
bool chatStoreOK = false;

void remember(const String &frame, const String &via = "") {
  unsigned slot = historyCount++ % HISTORY;
  history[slot] = frame;
  historyVia[slot] = via;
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

// Finds a stored message by its ID, "" if we don't have it.
String findMessage(const String &msgId) {
  for (const String &f : history) if (f.length() && field(f, 2) == msgId) return f;
  return "";
}

// ---------- settings (name + power) ----------
void loadSettings() {
  cfgStore.begin("cfg", true);
  myNick = cfgStore.getString("nick", "");
  powerLocked = cfgStore.getBool("lock", false);
  lockedPower = constrain(cfgStore.getInt("pwr", DEFAULT_LOCK_DBM), TX_POWER_MIN, TX_POWER_MAX);
  if (powerLocked) lastPower = lockedPower;
  cfgStore.end();
}

void saveSettings() {
  cfgStore.begin("cfg", false);
  cfgStore.putString("nick", myNick);
  cfgStore.putBool("lock", powerLocked);
  cfgStore.putInt("pwr", lockedPower);
  cfgStore.end();
}

String metaLine() {
  return "M|" + String(myId) + "|" + myNick + "|" + String(lastPower) + "|" + String(sentCount) +
         "|" + String(heardCount) + "|" + String(lastRssi, 0) + "|" + String(lastSnr, 1) +
         "|" + (powerLocked ? "LOCK" : "AUTO") + "|" + String(relayedCount);
}

// Everything the phone needs after connecting, one line each.
String stateLines() {
  String out = metaLine() + "\n";
  for (int i = 0; i < peerCount; i++) out += peerLine(peers[i]) + "\n";
  for (const String &a : acked) if (a.length()) out += "K|" + a + "\n";
  for (const String &r : readIds) if (r.length()) out += "R|" + r + "\n";
  for (unsigned i = 0; i < HISTORY; i++) {           // oldest first
    unsigned slot = (historyCount + i) % HISTORY;
    if (!history[slot].length()) continue;
    out += history[slot] + "\n";
    if (historyVia[slot].length()) out += "H|" + field(history[slot], 2) + "|" + historyVia[slot] + "\n";
  }
  return out;
}

// ---------- a packet arrived over LoRa ----------
void onChat(const String &f, const Envelope &e, bool direct, float snr) {
  String from = field(f, 1), msgId = field(f, 2);
  if (!findMessage(msgId).length()) {                  // a second try of a DM may already be here
    String via = direct ? "" : String(MAX_RELAYS - e.relaysLeft) + "|" + e.via;
    remember(f, via);
    heardCount++;
    lastText = (field(f, 4).length() ? field(f, 4) : from) + ": " + field(f, 5, true);
    tellPhone(f);
    if (via.length()) tellPhone("H|" + msgId + "|" + via);
    flash(0, 40, 0);
  }
  if (isMe(field(f, 3))) {                             // a DM to us: confirm it, also the second time
    String link = direct ? String(snr - e.power, 0) : "";
    sendReceipt("A1K|" + String(myId) + "|" + msgId + "|@" + from + "|" + link, from, direct, e.attempt, 80, 160);
  }
}

void onRadioPacket(const String &packet, float rssi, float snr) {
  Envelope e;
  String f;
  if (!unpack(packet, e, f)) return;                   // not from AfetNet, or an older version
  char type = f[2];                                    // '|' chat, or K, R, W, H
  String from = field(f, 1);
  String nick = type == '|' ? field(f, 4) : type == 'W' || type == 'H' ? field(f, 2, true) : "";
  bool ok = type == '|' ? validChat(f)
          : type == 'W' || type == 'H' ? isHex(from, 4) && validNick(nick)
          : type == 'K' || type == 'R' ? isHex(from, 4) && isHex(field(f, 2), 8) && isNodeRoom(field(f, 3))
          : false;
  if (!ok) return;

  lastRssi = rssi;
  lastSnr = snr;
  bool direct = e.via == from;                         // straight from its writer, or from a relay?
  heardDirect(e.via, direct ? nick : "", rssi, snr, e.power);
  if (from == myId) return;                            // our own message, repeated by a relay

  if (type == 'W') {                                   // someone is scanning: answer
    sendLater("A1H|" + String(myId) + "|" + displayName(), 0, 0, TX_POWER_MAX, 120, 620);
    flash(0, 30, 30);
  } else if (type == 'H') {                            // an answer to a scan: heardDirect() did the work
    flash(0, 30, 30);
  } else {
    if (seenBefore(f, e.attempt)) return;              // another copy of something we had
    if (!direct) heardThrough(from, nick, e.via, rssi, snr);
    String to = field(f, 3);
    if (!isMe(to) && e.relaysLeft > 0) relay(f, e);    // not (only) for us: pass it on

    if (type == '|' && (isMe(to) || !isNodeRoom(to))) onChat(f, e, direct, snr);
    if (type == 'K' && isMe(to)) {
      String link = field(f, 4);
      Peer *p = findPeer(from);
      if (direct && link.length() && p) { p->told = link.toInt(); p->toldAt = millis(); }
      gotAck(field(f, 2));
    }
    if (type == 'R' && isMe(to)) gotRead(field(f, 2));
  }
  tellPhone(metaLine());
}

// ---------- a command line from the phone ----------
// `publicPage`: it came from the open Wi-Fi page, which anybody nearby can use.
String runCommand(String line, bool publicPage = false) {
  line.trim();
  String cmd = field(line, 0);

  if (cmd == "STATE") return stateLines() + "OK|STATE";   // the marker tells the app the history is complete

  if (cmd == "SEND") {
    String room = field(line, 1), text = field(line, 2, true);
    text.trim();
    char id[9];
    snprintf(id, sizeof id, "%08X", (unsigned)esp_random());
    String frame = "A1|" + String(myId) + "|" + id + "|" + room + "|" + myNick + "|" + text;
    if (!validChat(frame) || isMe(room)) return "ERR|Check the room name and keep the message under 140 bytes";

    // A DM to a node we hear directly goes straight there, quietly and without
    // relays. Everything else is passed on by everyone who hears it.
    int relays = MAX_RELAYS, power = TX_POWER_MAX;
    if (!isNodeRoom(room)) power = powerForEveryone();
    else if (Peer *p = findPeer(room.substring(1)); p && hasLink(*p)) {
      relays = 0;
      power = powerFor(*p, SNR_WANTED_DM);
    }
    String err = sendFrame(frame, relays, 0, power, DEBT_LIMIT_CHAT_MS);
    if (err.length()) return "ERR|" + err;
    if (isNodeRoom(room)) waitForAck(frame, relays ? ACK_WAIT_RELAYED_MS : ACK_WAIT_DIRECT_MS);
    sentCount++;
    remember(frame);
    tellPhone(frame);
    tellPhone(metaLine());
    return "OK|SENT|" + String(id);
  }

  if (cmd == "SCAN") {
    String err = sendFrame("A1W|" + String(myId) + "|" + displayName(), 0, 0, TX_POWER_MAX, DEBT_LIMIT_CHAT_MS);
    return err.length() ? "ERR|" + err : "OK|SCAN";
  }

  if (cmd == "READ") {                                 // the phone showed this DM to the user
    String msgId = field(line, 1);
    if (!isHex(msgId, 8)) return "ERR|Bad message ID";
    String from = field(findMessage(msgId), 1);        // whose message was it?
    if (from.length() && from != myId)                 // (too old to be in our history: nothing to send)
      sendReceipt("A1R|" + String(myId) + "|" + msgId + "|@" + from, from, true, 0, 100, 400);
    return "OK|READ";
  }

  if (cmd == "NICK") {
    String nick = field(line, 1, true);
    nick.trim();
    if (!validNick(nick)) return "ERR|Name: at most 20 bytes, no '|'";
    myNick = nick;
    saveSettings();
    tellPhone(metaLine());
    return "OK|NICK";
  }

  if (cmd == "PWR") {
    if (publicPage) return "ERR|Power can only be changed in the app";
    String value = field(line, 1);
    int dBm = value.toInt();
    if (value != "AUTO" && (String(dBm) != value || dBm < TX_POWER_MIN || dBm > TX_POWER_MAX))
      return "ERR|Power: AUTO, or " + String(TX_POWER_MIN) + " to " + String(TX_POWER_MAX) + " dBm";
    powerLocked = value != "AUTO";
    if (powerLocked) lockedPower = lastPower = dBm;
    saveSettings();
    tellPhone(metaLine());
    return "OK|PWR|" + value;
  }

  return "ERR|Unknown command";
}
