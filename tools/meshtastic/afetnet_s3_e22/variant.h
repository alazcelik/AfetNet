// Meshtastic board file for the AfetNet hardware, used ONLY for range comparisons.
// Board: Waveshare ESP32-S3-DEV-KIT-NXRX, radio: EBYTE E22-900M30S (SX1262 + PA/LNA).
// Same wiring as AfetNet (firmware/src/config.h), so no rewiring is needed.

// ---- Radio: E22-900M30S ----
#define USE_SX1262
#define SX126X_CS 10    // NSS   (E22 pad 19)
#define SX126X_SCK 12   // SCK   (pad 18)
#define SX126X_MOSI 11  // MOSI  (pad 17)
#define SX126X_MISO 13  // MISO  (pad 16)
#define SX126X_RESET 9  // NRST  (pad 15)
#define SX126X_BUSY 8   // BUSY  (pad 14)
#define SX126X_DIO1 18  // DIO1  (pad 13)
#define SX126X_TXEN 17  // TXEN  (pad 7), driven by the ESP32
#define SX126X_RXEN 16  // RXEN  (pad 6), driven by the ESP32
#define SX126X_DIO3_TCXO_VOLTAGE 1.8
#define SX126X_MAX_POWER 22

// The E22's amplifier adds about 9 dB. Meshtastic subtracts this, so the
// "TX power" set in the app is the power out of the module, and the EU_868
// limit (27 dBm) is respected unless "licensed" is switched on.
#define TX_GAIN_LORA 9

#define LORA_CS SX126X_CS
#define LORA_SCK SX126X_SCK
#define LORA_MOSI SX126X_MOSI
#define LORA_MISO SX126X_MISO
#define LORA_DIO1 SX126X_DIO1

// ---- Screen on I2C ----
#define I2C_SDA 4
#define I2C_SCL 5
#ifdef AFETNET_BASE
#define USE_SH1106    // Waveshare 1.3" OLED
#define RESET_OLED 6
#else
#define USE_SSD1306   // 0.96" OLED
#endif

// ---- Board ----
#define BUTTON_PIN 0  // BOOT button = Meshtastic's user button
#define BUTTON_NEED_PULLUP
#define HAS_NEOPIXEL
#define NEOPIXEL_COUNT 1
#define NEOPIXEL_DATA 38
#define NEOPIXEL_TYPE (NEO_GRB + NEO_KHZ800)

#define HAS_GPS 0     // no GPS fitted yet
#undef GPS_RX_PIN
#undef GPS_TX_PIN
