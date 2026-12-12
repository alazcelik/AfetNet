// main.cpp - every node sends AND listens (no sender/receiver roles)
//
// Each node:
//   - listens all the time,
//   - every ~5 s (plus a random delay) sends "hello <its ID> <counter>",
//   - prints and shows on the OLED every packet it hears, with
//       RSSI = signal strength (dBm; -40 very strong, -120 weak)
//       SNR  = how far the signal stands above the noise (dB)
// The random delay matters: if two nodes always sent at the same moment,
// their packets would collide and neither would be heard.

#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#include <RadioLib.h>
#include <U8g2lib.h>
#include "config.h"

SX1262 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO1, PIN_LORA_RST,
                          PIN_LORA_BUSY, SPI);
U8G2_SSD1306_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);

char myId[5];               // short node ID from the chip's MAC address
uint32_t sentCount = 0, heardCount = 0;
String lastMsg = "-";
float lastRssi = 0, lastSnr = 0;
unsigned long nextSend = 0;

volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }

void ledColor(uint8_t r, uint8_t g, uint8_t b) { neopixelWrite(PIN_RGB_LED, r, g, b); }
void flash(uint8_t r, uint8_t g, uint8_t b) { ledColor(r, g, b); delay(60); ledColor(0, 0, 0); }

void showScreen(const char *status) {
  oled.clearBuffer();
  oled.setFont(u8g2_font_6x10_tf);
  oled.setCursor(0, 10);  oled.printf("AfetNet node %s", myId);
  oled.setCursor(0, 22);  oled.printf("Sent %lu  Heard %lu", sentCount, heardCount);
  oled.setCursor(0, 36);  oled.print("Last: "); oled.print(lastMsg);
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

void scheduleNextSend() { nextSend = millis() + SEND_INTERVAL_MS + random(SEND_JITTER_MS); }

void setup() {
  Serial.begin(115200);
  while (!Serial && millis() < 3000) delay(10);
  ledColor(0, 0, 0);

  uint64_t mac = ESP.getEfuseMac();  // unique per chip
  snprintf(myId, sizeof myId, "%04X", (unsigned)((mac >> 32) & 0xFFFF));
  randomSeed(esp_random());

  Wire.begin(PIN_OLED_SDA, PIN_OLED_SCL);
  oled.begin();
  showScreen("starting radio...");
  Serial.printf("\n=== AfetNet node %s ===\n", myId);

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);
  checkRadio(radio.begin(LORA_FREQ_MHZ, LORA_BANDWIDTH_KHZ, LORA_SPREADING,
                         LORA_CODING_RATE, LORA_SYNC_WORD, LORA_TX_POWER_DBM,
                         LORA_PREAMBLE_LEN, LORA_TCXO_VOLTAGE), "radio.begin");

  radio.setPacketReceivedAction(onPacket);
  checkRadio(radio.startReceive(), "startReceive");
  Serial.println("Listening, sending every ~5 s");
  showScreen("listening");
  scheduleNextSend();
}

void loop() {
  // 1) A packet arrived: read it, show it, keep listening.
  if (packetArrived) {
    packetArrived = false;
    String msg;
    int state = radio.readData(msg);
    if (state == RADIOLIB_ERR_NONE) {
      heardCount++;
      lastMsg = msg; lastRssi = radio.getRSSI(); lastSnr = radio.getSNR();
      Serial.printf("Heard \"%s\"  RSSI %.1f dBm  SNR %.1f dB\n", msg.c_str(), lastRssi, lastSnr);
      showScreen("heard a packet");
      flash(0, 40, 0);  // green = received
    } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
      Serial.println("Damaged packet (CRC error)");
    }
    radio.startReceive();
  }

  // 2) Time to send: transmit (this pauses listening for ~150 ms), then listen again.
  if (millis() >= nextSend) {
    String msg = "hello " + String(myId) + " " + String(sentCount);
    int state = radio.transmit(msg);
    if (state == RADIOLIB_ERR_NONE) {
      sentCount++;
      Serial.printf("Sent \"%s\"\n", msg.c_str());
      showScreen("sent");
      flash(0, 0, 40);  // blue = sent
    } else {
      Serial.printf("Send failed, code %d\n", state);
    }
    packetArrived = false;  // transmit-done also raises DIO1; ignore that
    radio.startReceive();
    scheduleNextSend();
  }
}
