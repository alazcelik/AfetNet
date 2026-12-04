# Hardware

## Parts per node

Full shopping list (all from Robocombo): [bom.md](bom.md).

| Part | Price (Dec 2026) | Notes |
|---|---|---|
| ESP32-S3 Mini (ESP32-S3FH4R2) | 445.50 TL | Dual core, Wi-Fi + BLE, USB-C, 4 MB flash |
| EBYTE E22-900M30S (SX1262, 868 MHz, SPI) | 614 TL | Edge pads need soldering. PA + LNA, up to 30 dBm: **firmware must cap power** |
| EBYTE TX915-FPC 2 dBi antenna | 138.50 TL | Plugs into the E22's IPEX socket |
| 0.96" OLED, I2C (SSD1306) | 117 TL | Status, RSSI, battery level |
| USB power bank | already owned | For testing |

Later (finished box): one 18650 cell + protected TP4056 charger + switch,
feeding the board's 5V pin and the E22's VCC directly (no boost converter).

## Wiring: ESP32-S3 Mini ↔ E22-900M30S

The board pin numbers will be chosen in the next firmware step (porting M1 to
the S3), using the S3 Mini's pinout. They'll be defined once in
`firmware/src/config.h` and listed here. The signals we need:

| E22 pin | Connects to | What it does |
|---|---|---|
| VCC | 5V / battery (**not** 3V3) | Power. The amplifier draws far more than the board's 3.3 V regulator can give |
| GND | GND | Ground (connect every GND pad) |
| NSS | GPIO (TBD) | SPI chip select |
| SCK | GPIO (TBD) | SPI clock |
| MOSI | GPIO (TBD) | SPI data, board → radio |
| MISO | GPIO (TBD) | SPI data, radio → board |
| NRST | GPIO (TBD) | Radio reset |
| BUSY | GPIO (TBD) | Radio says "wait, I'm busy" (SX1262 only, not on SX1278) |
| DIO1 | GPIO (TBD) | Interrupt: "packet sent" / "packet received" (SX1262 uses DIO1, not DIO0) |
| TXEN | GPIO (TBD) | Switches the antenna to the transmit amplifier |
| RXEN | GPIO (TBD) | Switches the antenna to the receive amplifier |

The OLED uses two I2C pins (SDA, SCL), also chosen in the port.

**Why TXEN and RXEN?** The E22 has one antenna but two amplifiers: one for
sending (PA) and one for receiving (LNA). An RF switch connects the antenna to
one of them. The ESP32 must flip that switch before each transmit and back
afterwards. RadioLib does this for us once we tell it which pins they are.

## Radio settings (starting point, to finalise in the port)

| Setting | Value | Why |
|---|---|---|
| Band | 868 MHz SRD band, sub-band 869.40–869.65 MHz | Highest allowed power and duty cycle in the 868 band (to confirm with BTK) |
| Bandwidth | 125 kHz | Standard LoRa setting, good range/speed balance |
| Spreading factor | 9 | Longer range than SF7, still fast enough for text |
| Coding rate | 4/7 | Extra error correction |
| TX power | start low (module output around 10 dBm) for desk tests | Never more than the legal limit; see below |
| Sync word | private (not Meshtastic's, not LoRaWAN's) | Keeps our packets separate from other LoRa traffic |

Meshtastic's European default channel also sits in this sub-band. Our
different sync word means each system ignores the other's packets, but we
still share airtime. We'll pick the exact frequency in the port.

### Power limit and the 1 W module

**Check the rules:** in the 868 MHz SRD band, the 869.40–869.65 MHz sub-band
is typically allowed **500 mW ERP (27 dBm) with a 10 % duty cycle**: the radio
may transmit at most 10 % of the time. Other parts of the band are typically
limited to 25 mW and 1 %. Confirm the current rules with BTK before testing
outdoors, and note the source in `docs/decisions.md`.

The E22-900M30S **can** put out 1 W (30 dBm), which is over that limit.
Module output = SX1262 chip setting + the module's amplifier gain (see the
E22 datasheet). So our firmware must:
1. Set the chip power low enough that the module output stays under the
   limit, counting the antenna gain too (radiated ≈ output + antenna gain −
   cable loss).
2. Keep total transmit time under the duty-cycle limit.

## Safety

- Attach the antenna **before** powering a module. Transmitting without one can
  destroy the radio, and a 1 W amplifier makes this even more important.
- Power the E22 from 5 V or the battery, never from the S3 Mini's 3V3 pin.
- Logic pins between the S3 and the E22 are 3.3 V; that's fine.
- Check every soldered joint with a multimeter (no shorts between pads)
  before the first power-up.
- Don't charge 18650 cells unattended until the charging circuit is tested.
