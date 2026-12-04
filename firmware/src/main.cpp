// main.cpp - Milestone M1: radio hello test
//
// Goal: prove that two boards can talk over LoRa before building anything
// bigger on top.
//   - The SENDER transmits "hello <number>" every few seconds.
//   - The RECEIVER prints every packet it hears, with its signal strength:
//       RSSI = how strong the signal is (dBm; -40 is very strong, -120 is weak)
//       SNR  = how far the signal stands above background noise (dB)
//
// Which role a board gets is chosen at build time (see platformio.ini).

#include <Arduino.h>
#include <SPI.h>
#include <RadioLib.h>
#include "config.h"

#if !defined(NODE_ROLE_SENDER) && !defined(NODE_ROLE_RECEIVER)
#error "Build with -e sender or -e receiver (see platformio.ini)"
#endif

// The radio object. DIO1 isn't wired yet, so it's "not connected" (NC).
SX1278 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO0, PIN_LORA_RST,
                          RADIOLIB_NC, SPI);

// Stops the program with a clear message if the radio reports an error.
// RadioLib error codes are listed in its documentation ("Status codes").
void checkRadio(int state, const char *step) {
  if (state == RADIOLIB_ERR_NONE) return;
  Serial.printf("Radio error during %s: code %d\n", step, state);
  Serial.println("Check the wiring and that the antenna is attached.");
  while (true) {
    digitalWrite(PIN_LED, !digitalRead(PIN_LED));  // fast blink = error
    delay(100);
  }
}

void blinkLed() {
  digitalWrite(PIN_LED, HIGH);
  delay(50);
  digitalWrite(PIN_LED, LOW);
}

#ifdef NODE_ROLE_RECEIVER
// The radio pulls DIO0 high when a packet arrives. This tiny function runs
// at that moment (an "interrupt") and only raises a flag; the real work
// happens in loop(). Interrupt functions must be short and live in fast RAM,
// which is what IRAM_ATTR asks for.
volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }
#endif

void setup() {
  Serial.begin(115200);
  delay(2000);  // give the USB serial port time to appear on the computer
  pinMode(PIN_LED, OUTPUT);

#ifdef NODE_ROLE_SENDER
  Serial.println("\n=== LoRa mesh box: M1 SENDER ===");
#else
  Serial.println("\n=== LoRa mesh box: M1 RECEIVER ===");
#endif

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);

  int state = radio.begin(LORA_FREQ_MHZ, LORA_BANDWIDTH_KHZ, LORA_SPREADING,
                          LORA_CODING_RATE, LORA_SYNC_WORD, LORA_TX_POWER_DBM,
                          LORA_PREAMBLE_LEN);
  checkRadio(state, "radio.begin");
  Serial.printf("Radio ready on %.3f MHz, SF%d\n", LORA_FREQ_MHZ,
                LORA_SPREADING);

#ifdef NODE_ROLE_RECEIVER
  radio.setPacketReceivedAction(onPacket);
  checkRadio(radio.startReceive(), "startReceive");
  Serial.println("Listening...");
#endif
}

#ifdef NODE_ROLE_SENDER
uint32_t counter = 0;

void loop() {
  String message = "hello " + String(counter);

  unsigned long start = millis();
  int state = radio.transmit(message);
  unsigned long airtime = millis() - start;

  if (state == RADIOLIB_ERR_NONE) {
    Serial.printf("Sent \"%s\" (%lu ms on air)\n", message.c_str(), airtime);
    blinkLed();
  } else {
    Serial.printf("Send failed, code %d\n", state);
  }

  counter++;
  delay(SEND_INTERVAL_MS);
}
#endif

#ifdef NODE_ROLE_RECEIVER
void loop() {
  if (!packetArrived) return;
  packetArrived = false;

  String message;
  int state = radio.readData(message);

  if (state == RADIOLIB_ERR_NONE) {
    Serial.printf("Received \"%s\"  RSSI %.1f dBm  SNR %.1f dB\n",
                  message.c_str(), radio.getRSSI(), radio.getSNR());
    blinkLed();
  } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
    Serial.println("Received a damaged packet (CRC error)");
  } else {
    Serial.printf("Read failed, code %d\n", state);
  }

  radio.startReceive();  // listen for the next packet
}
#endif
