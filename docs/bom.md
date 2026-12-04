# Bill of materials (BOM)

**Budget: under 5,000 TL for 3 nodes. Shop: Robocombo, in one order.**

Requirements behind this list:
- **868 MHz** band.
- **Separate modules**, no all-in-one LoRa boards.
- **Meshtastic-capable hardware.** AfetNet runs our own firmware, but the
  same hardware could also run Meshtastic, for comparison tests.
- The radio module's edge pads **need soldering**, done with help from a
  teacher, school lab or makerspace.

Prices are read from Robocombo's own product pages on **4 December 2026**,
KDV (VAT) included. Prices change, so check the cart total before paying.
Robocombo ships free over 2,000 TL (otherwise 150 TL), so **buy everything in
one order**.

Not included because we already have them: wires, resistors, pin headers,
solder, tools, USB cables, power banks.

## The order

| Part | Qty | Each | Total |
|---|---|---|---|
| [ESP32-S3 Mini (ESP32-S3FH4R2)](https://www.robocombo.com/esp32-s3-mini-gelistirme-karti-esp32-s3fh4r2-4331) | 3 | 445.50 | 1,336.50 |
| [EBYTE E22-900M30S (SX1262, 868 MHz, SPI)](https://robocombo.com/ebyte-e22-900m30s-sx1262-lora-module-868mhz-wirele-4783) | 3 | 614.00 | 1,842.00 |
| [EBYTE TX915-FPC 868/915 MHz 2 dBi antenna (IPEX)](https://robocombo.com/ebyte-lora-anten-915868mhz-2dbi-pcb-anten-tx-915-4292) | 3 | 138.50 | 415.50 |
| [0.96" OLED, I2C, SSD1306](https://www.robocombo.com/0.96-inch-128x64-i2c-oled-ekran-ssd1306-beyaz-2897) | 3 | 117.00 | 351.00 |
| [Aspilsan INR18650-A28 2800 mAh cell](https://robocombo.com/aspilsan-inr18650-a28-3-7v-2800mah-li-ion-pil-4709) | 3 | 184.50 | 553.50 |
| [18650 single holder, with wires](https://www.robocombo.com/18650-tip-pil-yuvasi) | 3 | 18.50 | 55.50 |
| [TP4056 charger, **protected** (korumalı)](https://www.robocombo.com/1s-37v-lipo-pil-sarj-modulu) | 3 | 9.50 | 28.50 |
| [Slide on/off switch (IC-205)](https://robocombo.com/surgulu-onoff-switch-180-ic-205-3357) | 3 | 6.50 | 19.50 |

**Total: 4,602.00 TL**, free shipping. **398 TL left.**

What the 398 TL could go to later (each would be a separate order, so add
150 TL shipping unless combined):
- A spare E22-900M30S (614 TL), the best insurance against a soldering
  mistake, but it doesn't fit right now.
- Boxes, e.g. [68 × 130 × 44 mm project box](https://robocombo.com/pages/arama?q=proje%20kutusu)
  (136 TL each).

## Why these parts

### ESP32-S3 Mini

- **Meshtastic doesn't support the ESP32-S2 at all.** It runs on ESP32,
  ESP32-S3 and some other chips. So for Meshtastic-capable hardware, the S3
  is required, not just nicer.
- Two cores: Wi-Fi and the web page on one, our radio and relaying code on the
  other.
- Bluetooth LE: a phone app over Bluetooth stays possible.
- **Caveat:** it has 4 MB of flash. Most Meshtastic builds for the S3 assume
  8 MB. A Meshtastic build for this board needs its flash size set to 4 MB
  in the build settings; people have done exactly this for 4 MB S3 Mini
  boards. Our own firmware is far smaller and has no problem.

### EBYTE E22-900M30S radio

- **SX1262 chip:** the radio Meshtastic supports best, and RadioLib supports
  it too. The E22-900M30S is one of the most common modules in Meshtastic
  DIY builds.
- It has a **power amplifier (PA)** for transmitting and a **low-noise
  amplifier (LNA)** for receiving. The LNA makes it hear weak signals better,
  which helps range in both directions.
- It **can** transmit up to 1 W (30 dBm), which is above the legal limit, so
  **our firmware must cap the power** (see `hardware.md`).
- Two extra control pins, **TXEN and RXEN**, switch the module's antenna
  between sending and receiving. The ESP32 drives them, and RadioLib can
  handle this automatically.
- **Power it from 5 V or the battery directly, not from the board's 3.3 V
  pin.** When transmitting it draws far more current than the board's small
  3.3 V regulator can supply.

Cheaper alternative, not chosen: **E220-900M22S** (215 TL). It's smaller and
uses little power, but its LLCC68 chip is a cut-down SX1262 that can't use the
slowest, longest-range LoRa settings. Meshtastic only supports it partly
(its default "LongFast" setting works). We picked full Meshtastic support.

### 2 dBi flexible antenna

Plugs into the E22's IPEX socket, so the antenna itself needs no soldering.
It's thin and flexible and can be stuck inside or on the outside of a box. A
2 dBi antenna is a normal, moderate choice; we'll compare range in M2.

### OLED, battery, charger, switch

Same reasons as before: the OLED shows signal strength during range tests,
the Aspilsan cell is made in Türkiye, and the protected TP4056 stops the cell
from over-charging or draining too far.

## Soldering plan (with help)

Per node:
- **E22-900M30S:** about 12 edge pads (power, ground, SPI, NRST, BUSY, DIO1,
  TXEN, RXEN). Solder short wires to them, then connect the wires to the S3
  Mini. This is the hard part; do it with someone experienced.
- **S3 Mini pin headers**, if they arrive unsoldered. These are big 2.54 mm
  through-holes and much easier.
- **OLED:** usually comes with its headers already soldered.

Practice on a cheap part first if possible. Check every joint with a
multimeter before power-up, and attach the antenna **before** the first
power-up.

## Firmware impact

This changes M1. The radio class changes from SX1278 to SX1262 (RadioLib
`SX1262`), the band moves to 868 MHz, there are new pins (BUSY, DIO1, TXEN,
RXEN), and the board is the ESP32-S3. That port is the next firmware step.
