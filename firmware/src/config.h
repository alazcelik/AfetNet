#pragma once

// ---- Wiring: Waveshare ESP32-S3-DEV-KIT -> EBYTE E22-900M30S ----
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
#define PIN_OLED_RST   6   // base station 1.3" OLED reset

#define PIN_RGB_LED    38  // on-board RGB LED

// ---- Default Radio Settings (overridden by NVS once saved in Settings) ----
#define LORA_FREQ_MHZ        869.525
#define LORA_SYNC_WORD       0x12     // private network
#define LORA_PREAMBLE_LEN    8
#define LORA_TCXO_VOLTAGE    1.8      // E22-900M30S 1.8V TCXO

// Presets: 0 = Fast (SF7/250k), 1 = Balanced (SF9/125k), 2 = Long Range (SF11/125k)
#define DEFAULT_RADIO_PRESET 1
#define DEFAULT_TX_POWER_DBM 10       // safe default; adjustable -9..22 in web UI
