// AfetNet node firmware: LoRa chat between nodes, used from a phone over
// Bluetooth (Android app) or the node's own Wi-Fi page (any phone).
//
//   main.cpp  radio, screen, LED, setup() and loop()
//   node.h    node brain: frames, nodes heard, history, phone commands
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

uint32_t quietUntil = 0;     // duty cycle: no chat/scan transmissions before this time

// Sends one frame, then goes back to listening. Returns "" or an error.
// The 869.4-869.65 MHz band allows sending 10% of the time, so after a
// packet that took t ms on air we stay quiet for 9t ms.
String sendFrame(String frame, bool respectDutyCycle) {     // by value: RadioLib wants a non-const String
  int32_t wait = (int32_t)(quietUntil - millis());
  if (respectDutyCycle && wait > 0)
    return "Wait " + String((wait + 999) / 1000) + " s (10% duty cycle)";
  uint32_t start = millis();
  int state = radio.transmit(frame);
  uint32_t airtime = millis() - start;
  uint32_t until = millis() + 9 * airtime;
  if ((int32_t)(until - quietUntil) > 0) quietUntil = until;
  packetArrived = false;      // the "sent" interrupt also raised this flag
  radio.startReceive();
  if (state != RADIOLIB_ERR_NONE) return "Radio error " + String(state);
  Serial.printf("TX (%lu ms): %s\n", (unsigned long)airtime, frame.c_str());
  flash(0, 0, 40);
  return "";
}

#include "node.h"
#include "ble.h"
#include "web.h"

bool setTxPower(int dBm) {
  bool ok = radio.setOutputPower(dBm) == RADIOLIB_ERR_NONE;
  radio.startReceive();
  return ok;
}

// ---------- screen ----------
void showScreen() {
  oled.clearBuffer();
  oled.setFont(u8g2_font_6x10_tf);
  oled.setCursor(0, 10);
  oled.printf("AfetNet %s %s", NODE_KIND, myId);
  oled.setCursor(0, 22);
  oled.printf("%ddBm  nodes:%d %s", txPower, peerCount, phoneConnected ? "BT" : "");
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
  Serial.printf("\n=== AfetNet %s %s, %d dBm ===\n", NODE_KIND, myId, txPower);

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);   // must come before begin()
  int state = radio.begin(LORA_FREQ_MHZ, LORA_BW_KHZ, LORA_SF, LORA_CR, LORA_SYNC_WORD,
                          txPower, LORA_PREAMBLE_LEN, LORA_TCXO_VOLTAGE);
  if (state != RADIOLIB_ERR_NONE) stopWithError(state);
  radio.setPacketReceivedAction(onPacket);
  radio.startReceive();

  startWifi();
  startBluetooth();
  showScreen();
}

void loop() {
  serviceWifi();
  serviceBluetooth();
  sendDueReplies();

  if (packetArrived) {
    packetArrived = false;
    String frame;
    int state = radio.readData(frame);
    if (state == RADIOLIB_ERR_NONE) {
      Serial.printf("RX \"%s\"  RSSI %.0f  SNR %.1f\n", frame.c_str(), radio.getRSSI(), radio.getSNR());
      onRadioFrame(frame, radio.getRSSI(), radio.getSNR());
    } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
      Serial.println("RX damaged packet (CRC error)");
    }
    radio.startReceive();
  }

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
