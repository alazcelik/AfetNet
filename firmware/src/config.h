// config.h
// Every pin number and radio setting lives here, so changing the wiring or
// the radio settings only ever means editing this one file.
// See docs/hardware.md for the wiring table and the reasons behind each value.

#pragma once

// ---- Wiring: ESP32-S2 Mini -> SX1278 ----
#define PIN_LORA_SCK   7   // SPI clock
#define PIN_LORA_MISO  9   // SPI data, radio -> board
#define PIN_LORA_MOSI  11  // SPI data, board -> radio
#define PIN_LORA_NSS   12  // SPI chip select
#define PIN_LORA_RST   5   // radio reset
#define PIN_LORA_DIO0  3   // "packet sent / received" interrupt

#define PIN_LED        15  // on-board LED, blinks on each packet

// ---- Radio settings ----
#define LORA_FREQ_MHZ        433.775  // inside the 433.05-434.79 MHz band
#define LORA_BANDWIDTH_KHZ   125.0
#define LORA_SPREADING       9        // 7 = fast/short range, 12 = slow/long range
#define LORA_CODING_RATE     7        // 4/7
#define LORA_SYNC_WORD       0x12     // private network (not LoRaWAN)
#define LORA_TX_POWER_DBM    10       // keep within the band's power limit
#define LORA_PREAMBLE_LEN    8

// ---- M1 test ----
#define SEND_INTERVAL_MS     5000     // sender: one packet every 5 seconds
