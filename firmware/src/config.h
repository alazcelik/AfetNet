#pragma once
// All pin numbers and radio settings live here, and only here.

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
#define PIN_OLED_RST   6   // only the base station's 1.3" OLED uses a reset pin

#define PIN_RGB_LED    38  // on-board RGB LED

// ---- Radio: fixed "Balanced" settings, the same on every node ----
// Nodes only hear each other if ALL of these match, so they are not
// changeable from the app.
#define LORA_FREQ_MHZ      869.525  // 869.40-869.65 MHz sub-band: 10% duty cycle, 500 mW ERP
#define LORA_BW_KHZ        125.0    // bandwidth
#define LORA_SF            9        // spreading factor (higher = longer range, slower)
#define LORA_CR            7        // coding rate 4/7 (extra error correction)
#define LORA_SYNC_WORD     0x12     // private LoRa network
#define LORA_PREAMBLE_LEN  8
#define LORA_TCXO_VOLTAGE  1.8      // the E22-900M30S has a 1.8 V crystal oscillator

// ---- Transmit power (SX1262 chip setting, before the E22's amplifier) ----
// The E22's amplifier adds about +8 to +10 dB on top of this number.
// Up to 14 dBm (about 22-24 dBm out) stays inside the legal limit with our
// antenna. 15-22 dBm is up to about 1 W out: over the limit, and too much
// current for USB power (the board resets). The app warns above 14.
#define TX_POWER_MIN          -9
#define TX_POWER_MAX          22
#define TX_POWER_LEGAL_MAX    14
#define DEFAULT_TX_POWER_DBM  10

// ---- Bluetooth (BLE) link to the Android app ----
// Our own service: the phone writes command lines to RX and gets lines back
// as notifications on TX. Both directions are plain text ending in '\n'.
#define BLE_SERVICE_UUID  "0a2b71e5-631e-4f94-a2f7-7f4c6d95f277"
#define BLE_RX_UUID       "8e420379-dad9-4c23-8ccb-6f4ff8e7df07"  // phone -> node
#define BLE_TX_UUID       "5e8e0d44-cddb-410f-9e61-1326702d20a3"  // node -> phone
