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

Later (finished box): one 18650 cell + protected TP4056 charger + switch.
How that feeds the board is still open (see "Powering the E22" below).

## Powering the E22

Facts from the E22-900M30S user manual (EBYTE):

| Spec | Value |
|---|---|
| Supply voltage | 2.5 – 5.5 V, typical 5.0 V ("≥ 5.0 V ensures output power") |
| Absolute maximum | 5.5 V: above that the module is **permanently damaged** |
| Logic level | **3.3 V** (same as the ESP32-S3, so no level shifter) |
| Transmit current | about **650 mA** in short bursts at full power |
| Receive current | about 14 mA |
| Sleep current | about 3 µA |

**Where it takes power from:**

- **Testing (now):** board's **5V pin**, which comes from the USB power bank.
  The board's 3V3 pin can't be used: its small regulator can't supply 650 mA
  bursts on top of the ESP32, and the voltage would sag and reset the board.
- **Finished box (later):** the E22 can run **straight from the 18650**,
  because a Li-ion cell's 3.0–4.2 V is inside its 2.5–5.5 V range. At lower
  voltage it can't reach the full 30 dBm, but we don't need that: the legal
  limit means we only use about 24 dBm module output (see "Power limit").
  The ESP32 board still needs its own supply; that's decided at M7.
- **Never** connect it to anything above 5.5 V.
- Every GND is shared: board, E22, OLED, battery.

**Capacitors at the E22:** one **470 µF 16 V electrolytic** across VCC and GND
(stores energy for the 650 mA transmit bursts) plus one **100 nF ceramic**
(the manual asks for a ceramic filter capacitor; it handles fast noise).
Solder both right at the module's VCC/GND pads. The electrolytic has a
polarity: the stripe marks **minus**, which goes to GND. Backwards, it can
burst.

## Wiring: ESP32-S3 board ↔ E22-900M30S

The board pin numbers will be chosen in the next firmware step (porting M1 to
the S3), using the Waveshare board's pinout. They'll be defined once in
`firmware/src/config.h` and listed here. The signals we need:

| E22 pin | Connects to | What it does |
|---|---|---|
| VCC | 5V / battery (**not** 3V3) | Power. The amplifier draws far more than the board's 3.3 V regulator can give |
| GND | GND | Ground (connect every GND pad) |
| NSS | IO10 | SPI chip select |
| SCK | IO12 | SPI clock |
| MOSI | IO11 | SPI data, board → radio |
| MISO | IO13 | SPI data, radio → board |
| NRST | IO9 | Radio reset |
| BUSY | IO8 | Radio says "wait, I'm busy" (SX1262 only, not on SX1278) |
| DIO1 | IO18 | Interrupt: "packet sent" / "packet received" (SX1262 uses DIO1, not DIO0) |
| TXEN | IO17 | Switches the antenna to the transmit amplifier |
| RXEN | IO16 | Switches the antenna to the receive amplifier |

The OLED uses I2C: **SDA → IO4, SCL → IO5, VCC → 3V3, GND → GND**.

![Pinning guide on the real parts](pinning_guide.png)

![Wiring diagram](wiring.png)

Why these pins: all on the board row that has the 5V pin, so wires stay short
and on one side. IO10–13 are the ESP32-S3's default SPI pins. Avoided: IO19/20
(USB), IO35–37 (used by the 8 MB PSRAM), IO38 (RGB LED), IO0/3/45/46 (boot
pins: a wrong level at power-on stops the board from starting), IO43/44
(serial monitor). Pad positions come from EBYTE's own drawing (E22 manual,
"Size and pin definition"): hold the module shield up, text readable, IPEX
bottom-right. Top edge left → right: 11 GND, 10 VCC, 9 VCC, 8 DIO2, 7 TXEN,
6 RXEN, 5–1 GND. Bottom edge left → right: 12 GND, 13 DIO1, 14 BUSY, 15 NRST,
16 MISO, 17 MOSI, 18 SCK, 19 NSS, 20 GND, 21 ANT, 22 GND. Check with a
multimeter: GND pads beep to the metal shield, VCC pads don't. Firmware note: the E22-900M30S has a 1.8 V TCXO, so RadioLib's `begin()` must be
given `tcxoVoltage = 1.8`. These pins go into
`firmware/src/config.h` when M1 is ported to the S3.

### Which E22 pads to solder

![E22 back, pads labelled](e22_back_labeled.png)

Back view (gold pads up): the same pads mirrored left-right. The small corner
slot on the top-left here is the one above the IPEX socket's corner on the front.

The E22-900M30S has **22 edge pads** (numbers from the EBYTE manual). We use **12**:

| Pads | How many | Why |
|---|---|---|
| RXEN (6), TXEN (7), DIO1 (13), BUSY (14), NRST (15), MISO (16), MOSI (17), SCK (18), NSS (19) | 9 | Signals listed above |
| VCC (9, 10) | 2 | Power. Both pads, joined together |
| GND (11) | 1 | Ground, right next to VCC (10), so the capacitors sit across pads 10 and 11. Pad 12 is on the other edge; it's the same ground inside the module, so it can stay empty |
| ANT (21) | 0 | Not needed: the antenna goes through the IPEX socket |
| DIO2 (8) | 0 | Optional. The manual says DIO2 can drive TXEN instead of a GPIO; we use a GPIO so the firmware controls it directly |
| GND (1–5, 12, 20, 22) | 0 | Only needed when the module is soldered flat onto a PCB |

Check the labels printed on your module against this list before soldering:
EBYTE has changed pad layouts between module revisions before.

**Easier method:** the manual gives the pad pitch as **2.54 mm** (module size
38.5 × 24 × 3.6 mm). Confirm on the real part: 10 pads should span about
25.4 mm. Then solder a straight **male pin header strip** into the edge pads
(or mount the module on a small perfboard with headers). Then the module plugs into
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

**Worked example** (if BTK confirms 500 mW ERP):

| Step | Value |
|---|---|
| Limit: 500 mW ERP | 27 dBm ERP |
| ERP → EIRP (dipole reference is 2.15 dBi) | 27 + 2.15 = 29.15 dBm EIRP |
| Minus antenna gain | − 5 dBi |
| Plus cable loss | + 0.5 dB |
| **Highest module output** | **about 24.6 dBm → use 24 dBm or less** |

So the module only needs about a quarter of its 1 W, and a battery-powered E22
(3.0–4.2 V) can reach that easily.

## Safety

- Attach the antenna **before** powering a module. Transmitting without one can
  destroy the radio, and a 1 W amplifier makes this even more important.
- Power the E22 from 5 V or the battery, never from the board's 3V3 pin, never above 5.5 V.
- Logic pins between the S3 and the E22 are 3.3 V on both sides; connect them directly.
- Check every soldered joint with a multimeter (no shorts between pads)
  before the first power-up.
- Don't charge 18650 cells unattended until the charging circuit is tested.
