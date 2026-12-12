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

// The radio object: the SX1262 chip inside the E22, and the four pins
// RadioLib needs besides SPI (chip select, DIO1 interrupt, reset, busy).
SX1262 radio = new Module(PIN_LORA_NSS, PIN_LORA_DIO1, PIN_LORA_RST,
                          PIN_LORA_BUSY, SPI);

// The board has a small RGB LED instead of a plain one. neopixelWrite() is
// built into the ESP32 Arduino core: (pin, red, green, blue), 0-255 each.
void ledColor(uint8_t r, uint8_t g, uint8_t b) {
  neopixelWrite(PIN_RGB_LED, r, g, b);
}

// Stops the program with a clear message if the radio reports an error.
// RadioLib error codes are listed in its documentation ("Status codes").
void checkRadio(int state, const char *step) {
  if (state == RADIOLIB_ERR_NONE) return;
  Serial.printf("Radio error during %s: code %d\n", step, state);
  if (state == RADIOLIB_ERR_CHIP_NOT_FOUND) {
    // -2: the board can't talk to the radio at all over SPI.
    Serial.println("The radio did not answer. Check: 5V and GND reach pads");
    Serial.println("9/10 and 11, and the NSS, SCK, MOSI, MISO, NRST, BUSY wires.");
  } else {
    Serial.println("Check the wiring and that the antenna is attached.");
  }
  while (true) {  // stay here, blinking red, so the error is easy to spot
    ledColor(40, 0, 0);
    delay(150);
    ledColor(0, 0, 0);
    delay(150);
  }
}

// Short flash: blue = sent, green = received.
void flash(uint8_t r, uint8_t g, uint8_t b) {
  ledColor(r, g, b);
  delay(60);
  ledColor(0, 0, 0);
}

#ifdef NODE_ROLE_RECEIVER
// The radio pulls DIO1 high when a packet arrives. This tiny function runs
// at that moment (an "interrupt") and only raises a flag; the real work
// happens in loop(). Interrupt functions must be short and live in fast RAM,
// which is what IRAM_ATTR asks for.
volatile bool packetArrived = false;
void IRAM_ATTR onPacket() { packetArrived = true; }
#endif

void setup() {
  Serial.begin(115200);
  // After a reset the USB serial port disappears and comes back. Wait up to
  // 3 s for the computer to reconnect, so the first lines aren't lost.
  while (!Serial && millis() < 3000) delay(10);
  delay(500);
  ledColor(0, 0, 0);

#ifdef NODE_ROLE_SENDER
  Serial.println("\n=== AfetNet: M1 SENDER ===");
#else
  Serial.println("\n=== AfetNet: M1 RECEIVER ===");
#endif

  SPI.begin(PIN_LORA_SCK, PIN_LORA_MISO, PIN_LORA_MOSI, PIN_LORA_NSS);

  // The E22 has an amplifier for sending and another for receiving, and an
  // antenna switch between them. TXEN/RXEN pick one; RadioLib flips them
  // automatically every time it sends or listens.
  radio.setRfSwitchPins(PIN_LORA_RXEN, PIN_LORA_TXEN);

  int state = radio.begin(LORA_FREQ_MHZ, LORA_BANDWIDTH_KHZ, LORA_SPREADING,
                          LORA_CODING_RATE, LORA_SYNC_WORD, LORA_TX_POWER_DBM,
                          LORA_PREAMBLE_LEN, LORA_TCXO_VOLTAGE);
  checkRadio(state, "radio.begin");
  Serial.printf("Radio ready on %.3f MHz, SF%d, chip power %d dBm\n",
                LORA_FREQ_MHZ, LORA_SPREADING, LORA_TX_POWER_DBM);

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
    flash(0, 0, 40);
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
    flash(0, 40, 0);
  } else if (state == RADIOLIB_ERR_CRC_MISMATCH) {
    Serial.println("Received a damaged packet (CRC error)");
  } else {
    Serial.printf("Read failed, code %d\n", state);
  }

  radio.startReceive();  // listen for the next packet
}
#endif
