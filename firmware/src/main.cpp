#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#include <RadioLib.h>
#include <U8g2lib.h>
#include <Preferences.h>
#include <DNSServer.h>
#include "config.h"

SX1262 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO1, PIN_LORA_RST,
                          PIN_LORA_BUSY, SPI);

#ifdef BASE_STATION
U8G2_SH1106_128X64_NONAME_F_HW_I2C oled(U8G2_R0, PIN_OLED_RST);
#define NODE_KIND "base"
#else
U8G2_SSD1306_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);
#define NODE_KIND "node"
#endif

DNSServer dnsServer;
Preferences cfgStore;

char myId[5];
String myNick = "";
int txPower = DEFAULT_TX_POWER_DBM;
int radioPreset = DEFAULT_RADIO_PRESET;

uint32_t sentCount = 0, heardCount = 0;
String lastMsg = "-";
float lastRssi = 0, lastSnr = 0;

// ---- Peer table (passive + manual scan) ----
struct Peer {
  String id;
  String nick;
  float rssi;
  float snr;
  uint32_t lastSeenMs;
};
constexpr int MAX_PEERS = 24;
Peer peers[MAX_PEERS];
int peerCount = 0;

void updatePeer(const String &id, const String &nick, float rssi, float snr) {
  if (id.length() != 4 || id == myId) return;
  for (int i = 0; i < peerCount; i++) {
    if (peers[i].id == id) {
      if (nick.length()) peers[i].nick = nick;
      peers[i].rssi = rssi;
      peers[i].snr = snr;
      peers[i].lastSeenMs = millis();
      return;
    }
  }
  int slot = peerCount < MAX_PEERS ? peerCount++ : 0;
  if (peerCount == MAX_PEERS) {
    uint32_t oldest = UINT32_MAX;
    for (int i = 0; i < MAX_PEERS; i++) {
      if (peers[i].lastSeenMs < oldest) { oldest = peers[i].lastSeenMs; slot = i; }
    }
  }
  peers[slot] = { id, nick.length() ? nick : ("Node " + id), rssi, snr, millis() };
}

// ---- DM ACK tracking ----
constexpr int MAX_ACKS = 32;
String ackedIds[MAX_ACKS];
int ackHead = 0;

void recordAck(const String &msgId) {
  for (int i = 0; i < MAX_ACKS; i++) if (ackedIds[i] == msgId) return;
  ackedIds[ackHead] = msgId;
  ackHead = (ackHead + 1) % MAX_ACKS;
}

// ---- Delayed non-blocking control replies (WHO -> HERE, DM -> ACK) ----
String pendingReply = "";
uint32_t pendingReplyAt = 0;

void scheduleReply(const String &frame, uint32_t delayMs) {
  pendingReply = frame;
  pendingReplyAt = millis() + delayMs;
}

volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }

void ledColor(uint8_t r, uint8_t g, uint8_t b) { neopixelWrite(PIN_RGB_LED, r, g, b); }
void flash(uint8_t r, uint8_t g, uint8_t b) { ledColor(r, g, b); delay(50); ledColor(0, 0, 0); }

void showScreen(const char *status) {
  oled.clearBuffer();
  oled.setFont(u8g2_font_6x10_tf);
  oled.setCursor(0, 10);  oled.printf("AfetNet %s %s", NODE_KIND, myId);
  oled.setCursor(0, 22);  oled.printf("Pwr %ddBm  P%d  N:%d", txPower, radioPreset, peerCount);
  oled.setCursor(0, 36);  oled.print("Last: "); oled.print(lastMsg.substring(0, 15));
  oled.setCursor(0, 48);  oled.printf("RSSI %.0f  SNR %.1f", lastRssi, lastSnr);
  oled.setCursor(0, 62);  oled.print(status);
  oled.sendBuffer();
}

void checkRadio(int state, const char *step) {
  if (state == RADIOLIB_ERR_NONE) return;
  Serial.printf("Radio error during %s: code %d\n", step, state);
  char line[32]; snprintf(line, sizeof line, "RADIO ERROR %d", state);
  showScreen(line);
  while (true) { ledColor(40, 0, 0); delay(150); ledColor(0, 0, 0); delay(150); }
}

bool applyRadioConfig() {
  float bw = 125.0;
  uint8_t sf = 9, cr = 7;
  if (radioPreset == 0) { sf = 7;  bw = 250.0; cr = 5; } // Fast
  else if (radioPreset == 2) { sf = 11; bw = 125.0; cr = 8; } // Long Range
  if (txPower < -9) txPower = -9;
  if (txPower > 22) txPower = 22;

  int st = radio.begin(LORA_FREQ_MHZ, bw, sf, cr, LORA_SYNC_WORD,
                       txPower, LORA_PREAMBLE_LEN, LORA_TCXO_VOLTAGE);
  if (st != RADIOLIB_ERR_NONE) {
    Serial.printf("applyRadioConfig err %d\n", st);
    return false;
  }
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);
  radio.setPacketReceivedAction(onPacket);
  radio.startReceive();
  showScreen("radio updated");
  return true;
}

void saveConfig() {
  if (cfgStore.begin("cfg", false)) {
    cfgStore.putInt("pwr", txPower);
    cfgStore.putInt("pre", radioPreset);
    cfgStore.putString("nick", myNick);
    cfgStore.end();
  }
}

void loadConfig() {
  if (cfgStore.begin("cfg", true)) {
    txPower = cfgStore.getInt("pwr", DEFAULT_TX_POWER_DBM);
    radioPreset = cfgStore.getInt("pre", DEFAULT_RADIO_PRESET);
    myNick = cfgStore.getString("nick", "");
    cfgStore.end();
  }
}

String transmitRaw(const String &frame, bool countAsChat) {
  int state = radio.transmit(frame);
  packetArrived = false;
  radio.startReceive();
  if (state != RADIOLIB_ERR_NONE) return "Radio error " + String(state);
  if (countAsChat) {
    sentCount++;
    flash(0, 0, 40);
  }
  return "";
}

// Enforce 10% duty cycle for chat messages
String transmitText(String msg) {
  static uint32_t last = 0, pause = 0;
  uint32_t elapsed = millis() - last;
  if (elapsed < pause) return "Wait " + String((pause - elapsed + 999) / 1000) + "s (duty cycle)";
  if (msg.length() > 200) return "Message too long";
  uint32_t before = millis();
  String err = transmitRaw(msg, true);
  last = millis();
  pause = 10 * (last - before + 10);
  if (err.length()) return err;
  Serial.println("TX: " + msg);
  showScreen("sent");
  return "";
}

String sendScanPing() {
  String nick = myNick.length() ? myNick : ("Node-" + String(myId));
  String frame = "A1W|" + String(myId) + "|" + nick;
  String err = transmitRaw(frame, false);
  if (!err.length()) {
    Serial.println("Scan ping sent");
    flash(0, 25, 40);
  }
  return err;
}

#include "chat.h"

void setup() {
  Serial.begin(115200);
  while (!Serial && millis() < 2500) delay(10);
  ledColor(0, 0, 0);

  uint64_t mac = ESP.getEfuseMac();
  snprintf(myId, sizeof myId, "%04X", (unsigned)((mac >> 32) & 0xFFFF));
  randomSeed(esp_random());
  loadConfig();

  Wire.begin(PIN_OLED_SDA, PIN_OLED_SCL);
  oled.begin();
  showScreen("starting radio...");
  Serial.printf("\n=== AfetNet node %s (Pwr:%d Preset:%d) ===\n", myId, txPower, radioPreset);

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);
  if (!applyRadioConfig()) checkRadio(-1, "applyRadioConfig");

  startChat();
  dnsServer.start(53, "*", WiFi.softAPIP());
  showScreen("192.168.4.1");
}

void loop() {
  dnsServer.processNextRequest();
  web.handleClient();

  // Send scheduled non-blocking control reply (HERE or ACK)
  if (pendingReply.length() && (int32_t)(millis() - pendingReplyAt) >= 0) {
    String frame = pendingReply;
    pendingReply = "";
    transmitRaw(frame, false);
  }

  // Handle incoming LoRa packet
  if (packetArrived) {
    packetArrived = false;
    String msg;
    int state = radio.readData(msg);
    if (state == RADIOLIB_ERR_NONE) {
      lastRssi = radio.getRSSI();
      lastSnr = radio.getSNR();

      if (msg.startsWith("A1W|")) {
        // Manual scan ping: A1W|<src>|<nick>
        int p1 = msg.indexOf('|', 4);
        if (p1 == 8) {
          String src = msg.substring(4, 8);
          String nick = msg.substring(9);
          updatePeer(src, nick, lastRssi, lastSnr);
          String myN = myNick.length() ? myNick : ("Node-" + String(myId));
          scheduleReply("A1H|" + String(myId) + "|" + myN, 120 + (esp_random() % 500));
          flash(0, 30, 30);
        }
      } else if (msg.startsWith("A1H|")) {
        // Scan reply: A1H|<src>|<nick>
        int p1 = msg.indexOf('|', 4);
        if (p1 == 8) {
          updatePeer(msg.substring(4, 8), msg.substring(9), lastRssi, lastSnr);
          flash(0, 40, 20);
        }
      } else if (msg.startsWith("A1K|")) {
        // DM ACK: A1K|<from>|<msgId>
        int p1 = msg.indexOf('|', 4);
        if (p1 == 8) {
          String from = msg.substring(4, 8);
          String mid = msg.substring(9);
          updatePeer(from, "", lastRssi, lastSnr);
          recordAck(mid);
        }
      } else if (msg.startsWith("A1|")) {
        if (validFrame(msg, true)) {
          // Extract source, msgId, room, nick for passive peer detection + DM ACK
          int p1 = msg.indexOf('|', 3);
          int p2 = msg.indexOf('|', p1 + 1);
          int p3 = msg.indexOf('|', p2 + 1);
          int p4 = msg.indexOf('|', p3 + 1);
          String src = msg.substring(3, p1);
          String mid = msg.substring(p1 + 1, p2);
          String room = msg.substring(p2 + 1, p3);
          String nick = msg.substring(p3 + 1, p4);

          updatePeer(src, nick, lastRssi, lastSnr);
          remember(msg);
          heardCount++;
          lastMsg = nick + ": " + msg.substring(p4 + 1);
          showScreen("heard packet");
          flash(0, 40, 0);

          // Auto-ACK direct messages addressed to us
          if (room == "@" + String(myId)) {
            scheduleReply("A1K|" + String(myId) + "|" + mid, 80 + (esp_random() % 80));
          }
        }
      }
      Serial.printf("RX \"%s\"  RSSI %.1f  SNR %.1f\n", msg.c_str(), lastRssi, lastSnr);
    } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
      Serial.println("CRC error");
    }
    radio.startReceive();
  }

  if (Serial.available()) {
    String text = Serial.readStringUntil('\n');
    text.trim();
    if (text.length()) {
      char id[9]; snprintf(id, sizeof id, "%08X", (unsigned)esp_random());
      String nick = myNick.length() ? myNick : "Serial";
      String line = "A1|" + String(myId) + "|" + id + "|*|" + nick + "|" + text;
      String err = transmitText(line);
      if (err.length()) Serial.println(err);
      else remember(line);
    }
  }
}
