# Bill of materials (BOM)

**Budget: about 5,000 TL for 3 nodes (stretched to ~5,300 for the full-size
board). Shops: Robocombo (main order) + Robotistan (antenna parts).**

Requirements behind this list:
- **868 MHz** band.
- **Separate modules**, no all-in-one LoRa boards.
- **Meshtastic-capable hardware.** AfetNet runs our own firmware, but the
  same hardware could also run Meshtastic, for comparison tests.
- The radio module's edge pads **need soldering**, done with help from a
  teacher, school lab or makerspace.

Prices are read from Robocombo's own product pages on **4 December 2026**,
KDV (VAT) included. Prices change, so check the cart total before paying.
Robocombo ships free over 2,000 TL (otherwise 150 TL). Robotistan ships free
over 1,500 TL; our small antenna order there pays its normal shipping fee.

Not included because we already have them: wires, resistors, pin headers,
solder, tools, USB cables, power banks.

## Order 1: Robocombo

| Part | Qty | Each | Total |
|---|---|---|---|
| [Waveshare ESP32-S3-WROOM-1 board (full size)](https://robocombo.com/esp32-s3-wroom-1-gelistirme-karti-240mhz-4332) | 3 | 675.50 | 2,026.50 |
| [EBYTE E22-900M30S (SX1262, 868 MHz, SPI)](https://robocombo.com/ebyte-e22-900m30s-sx1262-lora-module-868mhz-wirele-4783) | 3 | 614.00 | 1,842.00 |
| [0.96" OLED, I2C, SSD1306](https://www.robocombo.com/0.96-inch-128x64-i2c-oled-ekran-ssd1306-beyaz-2897) | 3 | 117.00 | 351.00 |
| [Aspilsan INR18650-A28 2800 mAh cell](https://robocombo.com/aspilsan-inr18650-a28-3-7v-2800mah-li-ion-pil-4709) | 3 | 184.50 | 553.50 |
| [18650 single holder, with wires](https://www.robocombo.com/18650-tip-pil-yuvasi) | 3 | 18.50 | 55.50 |
| [TP4056 charger, **protected** (korumalı)](https://www.robocombo.com/1s-37v-lipo-pil-sarj-modulu) | 3 | 9.50 | 28.50 |
| [Slide on/off switch (IC-205)](https://robocombo.com/surgulu-onoff-switch-180-ic-205-3357) | 3 | 6.50 | 19.50 |

**Robocombo total: 4,876.50 TL** (free shipping)

## Order 2: Robotistan (SMA antenna port + antennas)

Robocombo's own IPEX → SMA cable is out of stock, so these come from
Robotistan.

| Part | Qty | Each | Total |
|---|---|---|---|
| [Antenna Home AHCG.101 SMA-K → IPX cable, 12 cm](https://www.robotistan.com/antenna-home-ahcg-101-sma-ipx-donusturucu-kablo-12cm) | 3 | 44.02 | 132.06 |
| [Antenna Home AH1G.107A 868/915 MHz 5 dBi SMA-J antenna](https://www.robotistan.com/antenna-home-ah1g-107a-868-915mhz-5dbi-sma-j-anten) | 3 | 73.78 | 221.34 |

**Robotistan total: 353.40 TL** + shipping (under their 1,500 TL free limit).

## Grand total: 5,229.90 TL + Robotistan shipping

Not in the budget: a spare E22-900M30S (614 TL) and boxes. Add them later if
money allows.

## Why these parts

### Waveshare ESP32-S3-WROOM-1 board (full size)

- **Meshtastic doesn't support the ESP32-S2 at all.** It runs on ESP32,
  ESP32-S3 and some other chips, so the S3 is required.
- Full-size board: up to 36 GPIO, breadboard-friendly pin rows, easier to wire
  with jumper cables than the tiny S3 Mini.
- 512 KB SRAM + **8 MB PSRAM** (extra RAM, useful for storing messages).
- Two cores and Bluetooth LE, like the S3 Mini.
- **Caveat:** 4 MB flash. A Meshtastic build needs its flash size set to 4 MB;
  our own firmware is far smaller and has no problem.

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

### SMA port and antenna

- The E22 has a tiny **IPEX (u.FL)** socket. The AHCG.101 cable clicks onto
  it and ends in an **SMA-K** (female, threaded, with a nut) connector you can
  mount through a hole in the box wall. Any standard **SMA-J** (male) antenna
  screws on from outside.
- Watch out for **RP-SMA**: it looks the same but the pin is swapped, so it
  won't connect properly to SMA.
- The 5 dBi antenna (20 cm whip) is a good general-purpose choice. 5 dBi
  counts toward the legal power limit, so the firmware sets TX power with
  that gain included (see `hardware.md`).
- The cable loses about 0.5 dB, which is small because it's short.

### OLED, battery, charger, switch

Same reasons as before: the OLED shows signal strength during range tests,
the Aspilsan cell is made in Türkiye, and the protected TP4056 stops the cell
from over-charging or draining too far.

## Soldering plan (with help)

Per node:
- **E22-900M30S:** the module has 22 edge pads; we need about **12** of them
  (see `hardware.md` for the list). This is the hard part; do it with someone
  experienced.
- **Board and OLED headers**, if they arrive unsoldered. These are big 2.54 mm
  through-holes and much easier.

Practice on a cheap part first if possible. Check every joint with a
multimeter before power-up, and attach the antenna **before** the first
power-up.

## Firmware impact

This changes M1. The radio class changes from SX1278 to SX1262 (RadioLib
`SX1262`), the band moves to 868 MHz, there are new pins (BUSY, DIO1, TXEN,
RXEN), and the board is the Waveshare ESP32-S3-WROOM-1. That port is the next firmware step.

## Order 3 (later, M7+): 1 base station + 2 portable units

The three nodes get two roles:
- **Base station (1):** fixed, high up (roof/balcony), big battery + solar,
  disaster sensors. Also the relay in the middle of the mesh.
- **Portable unit (2):** goes in the household emergency bag (*afet çantası*).
  GPS + LoRa + SOS button + buzzer, no solar, no sensors.

Two shops: **Robocombo** (online, free shipping over 2,000 TL) and
**Pil Mağazası, Ostim, Ankara** (cells, pick up in the store: no shipping).
Prices checked on **9 December 2026**, all in stock. Budget: under 4,000 TL.

### Robocombo

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [NEO-6M GPS module (UART)](https://robocombo.com/arduino-uart-gps-neo-6m-gps-modulu) | 1 | 2 | 3 | 354.00 | 1,062.00 |
| [6 V 500 mA (3 W) solar panel, 110×175 mm](https://robocombo.com/6v-500ma-gunes-paneli-solar-panel-110x175mm-3635) | 1 | – | 1 | 339.00 | 339.00 |
| [Solar Li-po charger module, 500 mA](https://robocombo.com/solar-panelden-li-po-pil-sarj-modulu-500ma-2861) | 1 | – | 1 | 77.00 | 77.00 |
| [TP4056 **protected** charger (USB charging + cell protection)](https://robocombo.com/1s-37v-lipo-pil-sarj-modulu) | 1 | 2 | 3 | 9.50 | 28.50 |
| [5 V 1 A step-up (boost) module](https://robocombo.com/5v-1a-usb-cikisi-voltaj-yukseltici-regulator-karti-step-up) | 1 | 2 | 3 | 55.50 | 166.50 |
| [Slide on/off switch (IC-205)](https://robocombo.com/surgulu-onoff-switch-180-ic-205-3357) | 1 | 2 | 3 | 6.50 | 19.50 |
| [Active 5 V buzzer module](https://robocombo.com/buzzer-modulu) | 1 | 2 | 3 | 37.00 | 111.00 |
| [Tact button 6×6×12 mm (long stem, reaches through the box wall)](https://robocombo.com/6x6x12-mm-4-pin-tact-buton-4938) | 2 | 4 | 6 | 4.00 | 24.00 |
| [MPU6050 accelerometer (earthquake shaking, box tipped over)](https://robocombo.com/6-eksen-ivme-ve-gyro-sensoru-mpu6050) | 1 | – | 1 | 117.00 | 117.00 |
| [Water level sensor (flood)](https://robocombo.com/su-seviye-sensoru) | 1 | – | 1 | 18.50 | 18.50 |
| [SHT30 temperature/humidity (heat/fire, shelter conditions)](https://robocombo.com/sht30-yuksek-hassasiyetli-dijital-sicaklik-ve-nem-sensoru-modulu-3566) | 1 | – | 1 | 169.50 | 169.50 |

**Robocombo total: 2,132.50 TL** (free shipping)

Buttons: 1 per node is the SOS / hotspot-wake button; the rest are spares.

### Pil Mağazası (Ostim, Ankara, store pickup)

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [EVE 18650 2550 mAh 3C Li-ion cell](https://pilmagazasi.com/products/eve-18650-26v-255-ah-3-c-sarj-edilebilir-pil) | 4 | 2 + 2 | 8 | 116.00 | 928.00 |
| [18650 single holder, with wires](https://pilmagazasi.com/products/18650-kablolu-pil-yuvasi) | 4 | 2 + 2 | 8 | 15.00 | 120.00 |

**Pil Mağazası total: 1,048.00 TL.** Call before going to check stock.

## Order 3 grand total: 3,180.50 TL

### Batteries and runtime

| Node | Cells (in parallel) | Energy | Runtime at ~0.25 W (hotspot wakes on button) |
|---|---|---|---|
| Base | 4 × 2550 = 10,200 mAh | ~37 Wh | ~6 days without sun; solar tops it up |
| Portable | 2 × 2550 = 5,100 mAh | ~19 Wh | **~3 days (72 hours)**, the period AFAD asks emergency bags to cover |

With the hotspot always on (~0.7 W) these times are about a third as long,
so the firmware needs the wake button.

Parallel cells: **identical new cells, all at the same voltage** before they
are connected. 21700 cells (Pil Mağazası has them) were not chosen: no shop
had a 21700 holder.

### Power wiring (every node)

```
(base only) solar panel ─> solar charger ─┐
                                          ├─> 18650 cells in parallel
USB ──────> TP4056 (protected) B+/B- ─────┘
TP4056 OUT+/OUT- (protected) ─> switch ─┬─> E22 VCC (2.5–5.5 V: straight from the cells)
                                         └─> 5 V boost ─> ESP32 board 5V pin
```

- The TP4056's OUT cuts off before the cells are over-drained. The boost module
  alone would drain them until they are ruined.
- The E22 runs from the cells directly, so the 1 A boost only feeds the ESP32
  board (~0.35 A peak), the buzzer and the GPS.

### Left out on purpose

- **GPS on the base station's position is optional** in use: it doesn't move,
  so one fix at start-up is enough; the firmware then switches GPS off.
- **MQ-2 gas/smoke sensor**: its heater draws ~150 mA all the time (~0.75 W),
  more than a power-saving node uses in total.
- **Flame sensor modules**: only see a flame within about a metre.
- **Spare E22**: decided against (budget).
