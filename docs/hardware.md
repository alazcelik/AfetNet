# Hardware

## Parts per node

Full shopping list with shops and prices: [bom.md](bom.md).

| Part | Approx. price (Dec 2026) | Notes |
|---|---|---|
| ESP32-S2 Mini | 175 TL (Robocombo) | Wi-Fi, no Bluetooth, USB-C, headers usually unsoldered |
| Ra-01 SX1278 LoRa module, 433 MHz, with spring antenna | 265 TL (Direnc.net) | 2 mm edge pads; solder wires to them |
| Jumper wire / thin hookup wire | — | About 7 connections per node |
| USB power bank | already owned | For testing |

Shared: soldering iron and solder, USB-C **data** cable.

Later (finished box): 18650 cell + holder + protected TP4056 charger + switch,
feeding the S2 Mini's 5V pin directly (no boost converter), and an enclosure.
Optional BME280 sensor. Details and checks to do first: [bom.md](bom.md).

## Wiring: ESP32-S2 Mini ↔ SX1278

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
| TX power | 10 dBm | Stays within the low power limit for this band |
| Sync word | 0x12 (private) | Keeps our packets separate from LoRaWAN traffic |

**Check the rules:** the 433 MHz band is licence-free for low-power short-range
devices, typically with a 10 mW limit and a duty-cycle limit (the radio may only
transmit a small share of the time). Confirm the current rules from the
national regulator (BTK in Türkiye) before testing outdoors, and note the
source in `docs/decisions.md`.

## Safety

- Attach the antenna **before** powering a module. Transmitting without one can
  destroy the radio.
- Never connect the module to 5 V.
- Don't charge 18650 cells unattended until the charging circuit is tested.
