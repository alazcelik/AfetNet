// AfetNet node firmware: LoRa chat between nodes, used from a phone over
// Bluetooth (Android app) or the node's own Wi-Fi page (any phone).
//
//   main.cpp  radio, screen, LED, setup() and loop()
//   node.h    node brain: chat, history, receipts, phone commands
//   mesh.h    how packets travel: relaying, automatic power, 10% rule
//   ble.h     Bluetooth link to the Android app
//   web.h     Wi-Fi hotspot + web page (page.h) for iPhones
//   config.h  pins and radio settings
//
// Radio driver: RadioLib (https://github.com/jgromes/RadioLib)

#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#include <RadioLib.h>
#include <U8g2lib.h>
#include "config.h"

SX1262 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO1, PIN_LORA_RST, PIN_LORA_BUSY, SPI);

#ifdef BASE_STATION
U8G2_SH1106_128X64_NONAME_F_HW_I2C oled(U8G2_R0, PIN_OLED_RST);
#define NODE_KIND "base"
#else
U8G2_SSD1306_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);
#define NODE_KIND "node"
#endif

// ---------- LED ----------
void ledColor(uint8_t r, uint8_t g, uint8_t b) { neopixelWrite(PIN_RGB_LED, r, g, b); }
void flash(uint8_t r, uint8_t g, uint8_t b) { ledColor(r, g, b); delay(40); ledColor(0, 0, 0); }

// ---------- radio ----------
volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }   // runs in an interrupt: keep it tiny

// Go back to listening. We also ask the chip to note when it hears the start
// of a packet, so radioBusy() can tell that somebody is sending.
void listen() {
  radio.startReceive(RADIOLIB_SX126X_RX_TIMEOUT_INF,
                     RADIOLIB_IRQ_RX_DEFAULT_FLAGS | (1UL << RADIOLIB_IRQ_PREAMBLE_DETECTED),
                     RADIOLIB_IRQ_RX_DEFAULT_MASK, 0);
}

// These three are used by mesh.h. radioSend() waits until the packet is out.
bool radioSend(String packet, int dBm) {        // by value: RadioLib wants a non-const String
  radio.standby();
  int state = radio.setOutputPower(dBm);
  ledColor(0, 0, 40);                           // blue while we are on air
  if (state == RADIOLIB_ERR_NONE) state = radio.transmit(packet);
  ledColor(0, 0, 0);
  packetArrived = false;                        // the "sent" interrupt also raised this flag
  listen();
  Serial.printf("TX %d dBm, result %d: %s\n", dBm, state, packet.c_str());
  return state == RADIOLIB_ERR_NONE;
}

// "Preamble" = the start of a packet, "header" = the packet really began.
// Noise can look like a preamble, so without a header it only counts for 200 ms.
bool radioBusy() {
  static uint32_t since = 0;
  if (packetArrived) return true;               // one is waiting to be read
  bool header = radio.checkIrq(RADIOLIB_IRQ_HEADER_VALID) > 0;
  bool preamble = radio.checkIrq(RADIOLIB_IRQ_PREAMBLE_DETECTED) > 0;
  if (!header && !preamble) { since = 0; return false; }
  if (!since) since = millis();
  if (millis() - since < (header ? 2000 : 200)) return true;
  since = 0;
  listen();                                     // false alarm: clears the chip's notes
  return false;
}

#include "node.h"
#include "ble.h"
#include "web.h"

void readPacket() {
  if (!packetArrived) return;
  packetArrived = false;
  String packet;
  int state = radio.readData(packet);
  float rssi = radio.getRSSI(), snr = radio.getSNR();
  listen();
  if (state == RADIOLIB_ERR_NONE) {
    Serial.printf("RX \"%s\"  RSSI %.0f  SNR %.1f\n", packet.c_str(), rssi, snr);
    onRadioPacket(packet, rssi, snr);
  } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
    Serial.println("RX damaged packet (CRC error)");
  }
}

void radioWaitQuiet() {                         // a packet we are receiving now would be lost if we sent
  uint32_t start = millis();
  while (radioBusy() && millis() - start < 1500) {
    readPacket();
    delay(2);
  }
}

// ---------- screen ----------
void showScreen() {
  oled.clearBuffer();
  oled.setFont(u8g2_font_6x10_tf);
  oled.setCursor(0, 10);
  oled.printf("AfetNet %s %s", NODE_KIND, myId);
  oled.setCursor(0, 22);
  oled.printf("%s%ddBm n:%d r:%u %s", powerLocked ? "L" : "A", lastPower, peerCount,
              (unsigned)relayedCount, phoneConnected ? "BT" : "");   // A/L = automatic/locked, r = relayed
  oled.setCursor(0, 34);
  oled.print(lastText.substring(0, 21));
  oled.setCursor(0, 46);
  oled.printf("RSSI %.0f  SNR %.1f", lastRssi, lastSnr);
  oled.setCursor(0, 60);
  oled.printf("WiFi users:%d 192.168.4.1", WiFi.softAPgetStationNum());
  oled.sendBuffer();
}

void stopWithError(int code) {          // radio didn't start: show why, blink red forever
  Serial.printf("Radio error %d\n", code);
  oled.clearBuffer();
  oled.setCursor(0, 20);
  oled.printf("RADIO ERROR %d", code);
  oled.setCursor(0, 40);
  oled.print("check wiring");
  oled.sendBuffer();
  while (true) { ledColor(40, 0, 0); delay(150); ledColor(0, 0, 0); delay(150); }
}

void setup() {
  Serial.begin(115200);
  while (!Serial && millis() < 2500) delay(10);
  ledColor(0, 0, 0);

  uint64_t mac = ESP.getEfuseMac();
  snprintf(myId, sizeof myId, "%04X", (unsigned)((mac >> 32) & 0xFFFF));
  loadSettings();
  loadHistory();

  Wire.begin(PIN_OLED_SDA, PIN_OLED_SCL);
  oled.begin();
  oled.setFont(u8g2_font_6x10_tf);
  Serial.printf("\n=== AfetNet %s %s, power %s ===\n", NODE_KIND, myId,
                powerLocked ? String(lockedPower).c_str() : "automatic");

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);   // must come before begin()
  int state = radio.begin(LORA_FREQ_MHZ, LORA_BW_KHZ, LORA_SF, LORA_CR, LORA_SYNC_WORD,
                          TX_POWER_MIN, LORA_PREAMBLE_LEN, LORA_TCXO_VOLTAGE);
  if (state != RADIOLIB_ERR_NONE) stopWithError(state);
  radio.setPacketReceivedAction(onPacket);
  listen();

  startWifi();
  startBluetooth();
  showScreen();
}

void loop() {
  serviceWifi();
  serviceBluetooth();
  readPacket();
  retryUnanswered();
  sendDueFrames();

  // Typing in the serial monitor sends to everyone, handy for testing.
  if (Serial.available()) {
    String text = Serial.readStringUntil('\n');
    text.trim();
    if (text.length()) Serial.println(runCommand("SEND|*|" + text));
  }

  static uint32_t lastScreen = 0;       // refresh the screen twice a second
  if (millis() - lastScreen > 500) {
    lastScreen = millis();
    showScreen();
  }
}
