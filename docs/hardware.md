# Hardware

## Parts per node

Full shopping list (all from Robocombo): [bom.md](bom.md).

| Part | Price (Dec 2026) | Notes |
|---|---|---|
| ESP32-S3 Mini (ESP32-S3FH4R2) | 445.50 TL | Dual core, Wi-Fi + BLE, USB-C. Replaces the S2 Mini (pins below still S2; port pending) |
| Ra-01 SX1278 LoRa module, 433 MHz | 246 TL | 2 mm edge pads; solder wires to them. No antenna included |
| 17.3 cm straight wire (quarter-wave antenna) | — | Soldered to the ANT pad; straight and vertical |
| 0.96" OLED, I2C (SSD1306) | 117 TL | On the I2C pins |
| Jumper wire / thin hookup wire | — | About 7 connections per node |
| USB power bank | already owned | For testing |

Shared: soldering iron and solder, USB-C **data** cable.

Later (finished box): one 18650 cell + protected TP4056 charger + switch,
feeding the board's 5V pin directly (no boost converter), a 3 W solar panel,
and a sealed ABS box. Details and checks to do first:
[bom.md](bom.md).

## Wiring: ESP32-S2 Mini ↔ SX1278

> **Note:** we're switching to the ESP32-S3 Mini. The SX1278 side of this table
> stays the same; the board pin numbers will change when we port the firmware.

The SPI pins below are the S2 Mini's default hardware SPI pins, so the radio
library finds them without extra setup. All pin numbers are defined once in
`firmware/src/config.h`.

| SX1278 pin | S2 Mini pin | What it does |
|---|---|---|
| 3.3V | 3V3 | Power. **3.3 V only.** |
| GND | GND | Ground (connect every GND pad on the module) |
| NSS | GPIO 12 | SPI chip select |
| SCK | GPIO 7 | SPI clock |
| MOSI | GPIO 11 | SPI data, board → radio |
| MISO | GPIO 9 | SPI data, radio → board |
| RESET | GPIO 5 | Radio reset |
| DIO0 | GPIO 3 | Interrupt: "packet sent" / "packet received" |
| DIO1 | not connected yet | Only needed for some advanced modes |

Pins to avoid on the S2 Mini: GPIO 0 (boot button), GPIO 15 (on-board LED).
Reserved for a future I2C sensor: SDA GPIO 33, SCL GPIO 35.

## Radio settings (starting point)

| Setting | Value | Why |
|---|---|---|
| Frequency | 433.775 MHz | Inside the 433.05–434.79 MHz licence-free band |
| Bandwidth | 125 kHz | Standard LoRa setting, good range/speed balance |
| Spreading factor | 9 | Longer range than SF7, still fast enough for text |
| Coding rate | 4/7 | Extra error correction |
| TX power | 10 dBm (lower it with the 3 dBi antenna, see below) | Stays within the low power limit for this band |
| Sync word | 0x12 (private) | Keeps our packets separate from LoRaWAN traffic |

**Check the rules:** the 433 MHz band is licence-free for low-power short-range
devices, typically with a 10 mW limit and a duty-cycle limit (the radio may only
transmit a small share of the time). Confirm the current rules from the
national regulator (BTK in Türkiye) before testing outdoors, and note the
source in `docs/decisions.md`.

### Antenna gain counts toward the power limit

The legal limit is on the power that leaves the **antenna**, not the chip
(10 mW ERP ≈ 10 dBm ERP). Radiated ≈ TX power + antenna gain − cable loss.

Our 17.3 cm quarter-wave wire has about the same gain as the reference antenna
the limit is measured against, so **10 dBm from the chip is fine**. If we ever
fit a higher-gain antenna (for example 3 dBi), lower TX power by roughly the
extra gain (to about 8 dBm). We lose almost no range doing that, because a
better antenna also improves *receiving*, and receiving isn't limited.
Recheck these numbers once the BTK limit is confirmed.

## Safety

- Attach the antenna **before** powering a module. Transmitting without one can
  destroy the radio.
- Never connect the module to 5 V.
- Don't charge 18650 cells unattended until the charging circuit is tested.
