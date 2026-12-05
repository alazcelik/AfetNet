# Hardware

## Parts per node

Full shopping list (all from Robocombo): [bom.md](bom.md).

| Part | Price (Dec 2026) | Notes |
|---|---|---|
| Waveshare ESP32-S3-WROOM-1 board | 675.50 TL | Dual core, Wi-Fi + BLE, USB-C, 4 MB flash + 8 MB PSRAM |
| EBYTE E22-900M30S (SX1262, 868 MHz, SPI) | 614 TL | Edge pads need soldering. PA + LNA, up to 30 dBm: **firmware must cap power** |
| SMA-K → IPX cable, 12 cm (Robotistan) | 44 TL | Gives the box an SMA port for external antennas |
| 868 MHz 5 dBi SMA-J antenna (Robotistan) | 74 TL | Screws onto the SMA port |
| 0.96" OLED, I2C (SSD1306) | 117 TL | Status, RSSI, battery level |
| USB power bank | already owned | For testing |

Later (finished box): one 18650 cell + protected TP4056 charger + switch,
feeding the board's 5V pin and the E22's VCC directly (no boost converter).

## Wiring: ESP32-S3 board ↔ E22-900M30S

The board pin numbers will be chosen in the next firmware step (porting M1 to
the S3), using the Waveshare board's pinout. They'll be defined once in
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

### Which E22 pads to solder

The E22-900M30S has **22 edge pads**. We use about **12**:

| Pads | How many | Why |
|---|---|---|
| NSS, SCK, MOSI, MISO, NRST, BUSY, DIO1, TXEN, RXEN | 9 | Signals listed above |
| VCC | 1 (or both, if your revision has two VCC pads) | Power |
| GND | 2 or more | Ground. More GND connections = steadier power when the amplifier transmits |
| ANT | 0 | Not needed: the antenna goes through the IPEX socket |
| DIO2 | 0 | Optional. SX1262 can drive the RF switch from DIO2; we use a GPIO for TXEN instead |
| Remaining GND | 0 | Only needed when the module is soldered flat onto a PCB |

**Pad numbering differs between datasheet versions**, so check the labels
against the E22-900M30S manual for your module's revision before soldering.

**Easier method if the pads are 2.54 mm apart:** the manual's pad drawing
shows 2.54 mm. Measure first: 10 pads should span about 25.4 mm. If so,
solder a straight **male pin header strip** into the edge pads (or mount the
module on a small perfboard with headers). Then the module plugs into
female-female jumper wires like any other module, and no loose wires hang off
the tiny pads.

### Which wire to use

| Connection | Best choice | Why |
|---|---|---|
| E22 signals → ESP32 | **Female-female Dupont jumpers** onto soldered pin headers (best), or **26–28 AWG stranded silicone wire** / 28 AWG rainbow ribbon cable soldered to the pads | Silicone insulation doesn't melt back while soldering; stranded wire flexes without breaking; ribbon keeps 9 signals tidy |
| E22 VCC and GND | **24–26 AWG**, as short as possible | The amplifier can draw several hundred mA while transmitting; thicker, shorter wire = less voltage drop |
| Antenna | **IPEX → SMA-K pigtail, 1.13 mm coax, 10–15 cm** | Short coax keeps loss low (about 0.5 dB). Never extend with thin coax; for longer runs use thicker RG316/RG174 |

Keep SPI wires short (under about 15 cm); long loose wires can cause
unreliable SPI communication.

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

The E22-900M30S **can** put out 1 W (30 dBm), which is over that limit. Our
5 dBi antenna also adds about 3 dB compared with the reference antenna the
limit is measured against.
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
