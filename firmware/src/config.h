// config.h
// Every pin number and radio setting lives here, so changing the wiring or
// the radio settings only ever means editing this one file.
// See docs/hardware.md for the wiring table and the reasons behind each value.

#pragma once

// ---- Wiring: Waveshare ESP32-S3-DEV-KIT -> EBYTE E22-900M30S ----
// (E22 pad numbers from the EBYTE manual in brackets)
#define PIN_LORA_NSS   10  // SPI chip select          (pad 19)
#define PIN_LORA_MOSI  11  // SPI data, board -> radio (pad 17)
#define PIN_LORA_SCK   12  // SPI clock                (pad 18)
#define PIN_LORA_MISO  13  // SPI data, radio -> board (pad 16)
#define PIN_LORA_RST   9   // radio reset              (pad 15)
#define PIN_LORA_BUSY  8   // radio "wait, I'm busy"   (pad 14)
#define PIN_LORA_DIO1  18  // "packet sent/received"   (pad 13)
#define PIN_LORA_TXEN  17  // antenna switch: transmit (pad 7)
#define PIN_LORA_RXEN  16  // antenna switch: receive  (pad 6)

#define PIN_OLED_SDA   4   // OLED I2C data
#define PIN_OLED_SCL   5   // OLED I2C clock

#define PIN_RGB_LED    38  // on-board RGB LED, flashes on each packet

// ---- Radio settings ----
// 869.525 MHz is the middle of the 869.40-869.65 MHz SRD sub-band
// (highest power allowed there, 10 % duty cycle). See docs/hardware.md.
#define LORA_FREQ_MHZ        869.525
#define LORA_BANDWIDTH_KHZ   125.0
#define LORA_SPREADING       9        // 7 = fast/short range, 12 = slow/long range
#define LORA_CODING_RATE     7        // 4/7
#define LORA_SYNC_WORD       0x12     // private network (not LoRaWAN)
#define LORA_PREAMBLE_LEN    8
#define LORA_TCXO_VOLTAGE    1.8      // the E22-900M30S has a 1.8 V TCXO (manual)

// Power setting of the SX1262 chip inside the E22. The E22's own amplifier
// adds roughly +8 to +10 dB on top, so 0 here is about 8-10 dBm at the
// antenna: plenty for two boards on a desk, and gentle on USB power.
// Never go above 14 here: with the 5 dBi antenna that would exceed the
// band's limit (docs/hardware.md).
#define LORA_TX_POWER_DBM    0

// ---- M1 test ----
#define SEND_INTERVAL_MS     5000     // one packet every ~5 seconds
#define SEND_JITTER_MS       1500     // + random 0-1.5 s, so two nodes rarely send at the same moment
