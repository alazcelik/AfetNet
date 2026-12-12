// main.cpp - every node sends AND listens (no sender/receiver roles)
//
// Each node:
//   - listens all the time,
//   - sends whatever you type in the serial monitor (press Enter),
//   - prints and shows on the OLED every packet it hears, with
//       RSSI = signal strength (dBm; -40 very strong, -120 weak)
//       SNR  = how far the signal stands above the noise (dB)

#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#include <RadioLib.h>
#include <U8g2lib.h>
#include "config.h"

SX1262 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO1, PIN_LORA_RST,
                          PIN_LORA_BUSY, SPI);
#ifdef BASE_STATION
// Base station: Waveshare 1.3" OLED (SH1106 chip, set to I2C), reset on a GPIO.
U8G2_SH1106_128X64_NONAME_F_HW_I2C oled(U8G2_R0, PIN_OLED_RST);
#define NODE_KIND "base"
#else
// Portable node: 0.96" OLED (SSD1306 chip).
U8G2_SSD1306_128X64_NONAME_F_HW_I2C oled(U8G2_R0, U8X8_PIN_NONE);
#define NODE_KIND "node"
#endif

char myId[5];               // short node ID from the chip's MAC address
uint32_t sentCount = 0, heardCount = 0;
String lastMsg = "-";
float lastRssi = 0, lastSnr = 0;

volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }

void ledColor(uint8_t r, uint8_t g, uint8_t b) { neopixelWrite(PIN_RGB_LED, r, g, b); }
void flash(uint8_t r, uint8_t g, uint8_t b) { ledColor(r, g, b); delay(60); ledColor(0, 0, 0); }

void showScreen(const char *status) {
  oled.clearBuffer();
  oled.setFont(u8g2_font_6x10_tf);
  oled.setCursor(0, 10);  oled.printf("AfetNet %s %s", NODE_KIND, myId);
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


// Allow at least nine airtimes of silence after each transmission.
String transmitText(String msg) {
  static uint32_t last = 0, pause = 0;
  uint32_t elapsed = millis()-last;
  if (elapsed < pause) return "Radio ready in "+String((pause-elapsed+999)/1000)+"s";
  if (msg.length()>200) return "Message too long";
  uint32_t before = millis();
  int state = radio.transmit(msg);
  last = millis();
  pause = 10*(last-before+10);
  packetArrived = false;
  checkRadio(radio.startReceive(),"resume");
  if (state != RADIOLIB_ERR_NONE) return "Radio error "+String(state);
  sentCount++;
  Serial.println(msg);
  showScreen("sent");
  flash(0,0,40);
  return "";
}

#include "chat.h"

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
  Serial.println("Listening. Type a message and press Enter to send it.");
  startChat();
  showScreen("http://192.168.4.1");
}

void loop() {
  // 1) A packet arrived: read it, show it, keep listening.
  if (packetArrived) {
    packetArrived = false;
    String msg;
    int state = radio.readData(msg);
    if (state == RADIOLIB_ERR_NONE) {
      if (msg.startsWith("A1|")) {
        if (!validFrame(msg,true)) {
          radio.startReceive();
          return;
        }
        remember(msg);
      }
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

  web.handleClient();
  // 2) You typed a line in the serial monitor: send it as "<ID>: <text>".
  //    Sending pauses listening for a moment, then we listen again.
  if (Serial.available()) {
    String text = Serial.readStringUntil('\n');
    text.trim();
    if (text.length() == 0) return;
    String msg = String(myId) + ": " + text;
    String error = transmitText(msg);
    if (error.length()) Serial.println(error);
  }
}
