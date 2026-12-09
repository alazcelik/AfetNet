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

## Summary

| | Shop | What | Total (TL) |
|---|---|---|---|
| ✅ **Bought** (Dec 2026) | Robocombo | 3 ESP32-S3 boards, 3 E22 radios, 3 PCB antennas, capacitors | 4,365.00 |
| 🛒 **To buy now** | Robo90 (Ostim, pickup) | 3 OLEDs | 495.72 |
| 🛒 To buy for range tests (M2) | Robotistan (online) | 3 SMA cables + 3 5 dBi antennas | 353.40 + shipping |
| 🛒 To buy at M7 | Robo90 + Pil Mağazası (Ostim, pickup) | Base station + 2 portables: batteries, charging, solar, GPS, sensors | 2,765.83 + spot-welding |
| | | **Still to buy** | **3,614.95** + shipping + spot-welding |

## ✅ Already bought (Robocombo, December 2026)

| Part | Qty | Each | Total |
|---|---|---|---|
| [Waveshare ESP32-S3-WROOM-1 board (full size)](https://robocombo.com/esp32-s3-wroom-1-gelistirme-karti-240mhz-4332) | 3 | 677.50 | 2,032.50 |
| [EBYTE E22-900M30S (SX1262, 868 MHz, SPI)](https://robocombo.com/ebyte-e22-900m30s-sx1262-lora-module-868mhz-wirele-4783) | 3 | 616.00 | 1,848.00 |
| EBYTE LoRa PCB antenna, 868/915 MHz, 2 dBi, IPEX | 3 | 139.00 | 417.00 |
| 470 µF 16 V electrolytic (shared with tarlAI) | 15 | 4.00 | 60.00 |
| 100 nF ceramic (shared with tarlAI) | 5 | 1.50 | 7.50 |

The PCB antennas plug straight into the E22's IPEX socket: good for M1 desk
tests. The SMA port + 5 dBi antenna (below) come later for range tests and the
finished box.

## 🛒 To buy now: Robo90 (Ostim, pickup)

| Part | Qty | Each | Total |
|---|---|---|---|
| [0.96" OLED 128×64, I2C, white](https://www.robo90.com/128x64-oled-lcd-ekran-096-inch-white) | 3 | 165.24 | 495.72 |

(Robocombo is cheaper at 117 TL, but a 351 TL order there pays 150 TL
shipping; Robo90 is a pickup.)

## 🛒 To buy for range tests (M2): Robotistan (SMA port + antennas)

Robo90 has no 868 MHz antennas, and Robocombo's IPEX → SMA cable is out of
stock, so these come from Robotistan.

| Part | Qty | Each | Total |
|---|---|---|---|
| [Antenna Home AHCG.101 SMA-K → IPX cable, 12 cm](https://www.robotistan.com/antenna-home-ahcg-101-sma-ipx-donusturucu-kablo-12cm) | 3 | 44.02 | 132.06 |
| [Antenna Home AH1G.107A 868/915 MHz 5 dBi SMA-J antenna](https://www.robotistan.com/antenna-home-ah1g-107a-868-915mhz-5dbi-sma-j-anten) | 3 | 73.78 | 221.34 |

**Robotistan total: 353.40 TL** + shipping (under their 1,500 TL free limit).

Not bought: a spare E22-900M30S (decided against) and boxes.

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

## 🛒 To buy at M7: 1 base station + 2 portable units

The three nodes get two roles:
- **Base station (1):** fixed, high up (roof/balcony), one big **LiFePO4**
  cell + solar, disaster sensors, GPS. Also the relay in the middle of the mesh.
- **Portable unit (2):** goes in the household emergency bag (*afet çantası*).
  2× 18650 Li-ion, GPS, SOS button + buzzer. No solar, no sensors.

Two shops next to each other in **Ostim, Ankara**, both picked up in person, so
**no shipping**: **Robo90** (electronics) and **Pil Mağazası** (cells).
Prices checked on **9 December 2026**. Budget: under 4,000 TL.

### Robo90 (Ostim), in stock

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [GY-NEO6MV2 GPS module](https://www.robo90.com/gy-neo6mv2-gps-modulu-ucus-kontrol-sistemi) | 1 | 2 | 3 | 244.80 | 734.40 |
| [TP5000 1A **3.6 V** Type-C charger (LiFePO4, factory-set to 3.6 V)](https://www.robo90.com/tp5000-1a-36v-type-c-modul) | 1 | – | 1 | 85.68 | 85.68 |
| [Mini boost 2.5 V+ in → 5/8/9/12 V out, **set to 5 V with a solder bridge** (base: LiFePO4 → ESP32)](https://www.robo90.com/mini-dc-dc-yukseltici-regulator-37v-to-5v-8v-9v-12v) | 1 | – | 1 | 31.62 | 31.62 |
| [5V Li-ion charger + 5 V boost + protection, all in one](https://www.robo90.com/5v-lityum-pil-sarj-modulu-voltaj-yukseltici) | – | 2 | 2 | 26.32 | 52.64 |
| [SHT31-DIS temperature/humidity (heat/fire, shelter conditions)](https://www.robo90.com/sht31-dis-dijital-sicaklik-ve-nem-sensoru) ¹ | 1 | – | 1 | 183.60 | 183.60 |
| [Water level sensor (flood)](https://www.robo90.com/su-seviyesi-sensoru-water-rain-sensor-arduino-uyumlu) | 1 | – | 1 | 15.91 | 15.91 |
| Active buzzer alarm module (has its own transistor) | 1 | 2 | 3 | 18.36 | 55.08 |
| Tact button 6×6×12 mm, 4 pin | 2 | 4 | 6 | 2.45 | 14.70 |
| [SMTS-102 slim toggle switch (use 2 of its 3 pins as on/off)](https://www.robo90.com/smts-102-toggle-switch-on-on-slim) | 1 | 2 | 3 | 18.36 | 55.08 |

**Robo90 total (in stock): 1,228.71 TL**

¹ Skip this if the SHT31 from the December Robocombo order is for AfetNet
rather than tarlAI (−183.60 TL).

### Robo90, out of stock on 9 December (check again at M7 or ask at the counter)

| Part | Qty | Each | Total | If still missing |
|---|---|---|---|---|
| [Solar panel 6 V 4 W 660 mA, 170×170 mm](https://www.robo90.com/gunes-paneli-6v-4w-660ma-170x170mm) | 1 | 367.20 | 367.20 | Robocombo 6 V 3 W (339 TL) |
| [MPU6050 accelerometer (earthquake shaking, box tipped over)](https://www.robo90.com/mpu6050-6-eksen-ivme-ve-gyro-sensoru-gy-521) | 1 | 183.60 | 183.60 | Robocombo MPU6050 (117 TL) |
| [1N5819 Schottky diode](https://www.robo90.com/1n5819-schottky-diyot-40v-1a-do41) | 2 | 3.06 | 6.12 | Robocombo 1N5819 (2 TL) |

If these are still out of stock, order them from Robocombo online
(458 TL + 150 TL shipping, under its free-shipping limit).

The base's boost must accept the LiFePO4's 2.5–3.65 V. Boosts with a
potentiometer (SX1308, MT3608) were rejected: a screw that gets turned can
destroy the ESP32. The mini boost is set once with a solder bridge instead.

### Pil Mağazası (Ostim, store pickup)

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [Orion IFR32140 3.2 V 15 Ah **LiFePO4** (48 Wh, Ø33×140 mm)](https://pilmagazasi.com/products/orion-ifr32140-3-2v-15ah-2c-30a-lifepo4-sarjli-pil) | 1 | – | 1 | 347.00 | 347.00 |
| [1S 24A LiFePO4 BMS (protection board)](https://pilmagazasi.com/products/1s-24a-lifepo4-bms) | 1 | – | 1 | 115.00 | 115.00 |
| [Europlus EPX18650 FREEDOM 3.6 V 3000 mAh Li-ion](https://pilmagazasi.com/products/europlus-epx-18650-freedom-36v-3000mah-5c) | – | 2 + 2 | 4 | 114.55 | 458.20 |
| [18650 single holder, with wires](https://pilmagazasi.com/products/18650-kablolu-pil-yuvasi) | – | 2 + 2 | 4 | 15.00 | 60.00 |

**Pil Mağazası total: 980.20 TL.** Ask them to **spot-weld nickel tabs with
wire leads** onto the 32140 (it has no holder; never solder directly onto a
cell), and ask the price.

## Order 3 grand total

| | TL |
|---|---|
| Robo90, in stock | 1,228.71 |
| Robo90, waiting for stock (panel, MPU6050, diodes) | 556.92 |
| Pil Mağazası | 980.20 |
| **Total** | **2,765.83** + spot-welding |

### Why these cells

Ranked by price per watt-hour (Pil Mağazası, in stock):

| Cell | Energy | Price | TL/Wh |
|---|---|---|---|
| Orion IFR32140 LiFePO4 15 Ah | 48 Wh | 347.00 | **7.2** |
| Europlus EPX18650 FREEDOM 3000 mAh | 10.8 Wh | 114.55 | **10.6** (best Li-ion) |
| EVE 18650 2550 mAh | 9.2 Wh | 116.00 | 12.6 |
| 21700 Li-ion (Sertec, Europlus) | 14–18 Wh | 290–390 | 20–22 |

- **Base = LiFePO4:** cheapest energy, the safest lithium chemistry (doesn't
  go into thermal runaway like Li-ion), ~3,500 cycles instead of ~500, copes
  better with a hot box in the sun. One cell, so no parallel matching.
- **Portables = Li-ion 18650:** light, standard holders, charged by a cheap
  all-in-one charger/boost board, and a bag doesn't sit in full sun.

| Node | Battery | Energy | Runtime at ~0.25 W (hotspot wakes on button) |
|---|---|---|---|
| Base | 1 × LiFePO4 15 Ah | ~48 Wh | ~8 days without sun; solar tops it up |
| Portable | 2 × 3000 mAh in parallel | ~21.6 Wh | **~3.5 days**, more than AFAD's 72-hour emergency-bag period |

With the hotspot always on (~0.7 W) these times are about a third as long,
so the firmware needs the wake button.

### Charging the LiFePO4 (base station)

LiFePO4 is full at **3.6 V**, Li-ion at 4.2 V. **A TP4056 or a Li-ion charger
would overcharge LiFePO4**, so the base uses a TP5000 that charges to 3.6 V.

1. **Check it is set to 3.6 V before it ever touches the cell.** Robo90's
   Type-C TP5000 comes set to 3.6 V; it only becomes 4.2 V if the pads marked
   **A** are bridged, so **never bridge A**. Check with a multimeter on the
   BAT pins (no cell connected): it must read about **3.6 V, not 4.2 V**.
2. **Inputs:** USB-C from a phone charger, or the 6 V panel through the
   1N5819 diode. In the store, check the board has **IN+/IN− solder pads** for
   the panel wires; if not, take Robo90's other TP5000 (61.20 TL, has pads, but
   comes set to 4.2 V: cut its **F** bridge to get 3.6 V). Use **one source at
   a time**: unplug the panel when charging from USB.
3. **Current:** 1 A by default. For a 15 Ah cell that is gentle (an empty cell
   takes ~15 h on USB; the panel gives ~0.5 A in full sun).
4. **Protection:** the TP5000 has no over-discharge cut-off, so the 1S LiFePO4
   BMS sits between the cell and everything else.
5. **Temperature:** charge only between 0 °C and 45 °C, like Li-ion.

```
Base station
solar panel ─> 1N5819 ─> TP5000 IN (6 V)      (or USB-C into the TP5000)
TP5000 BAT+/BAT- ─> BMS P+/P-
BMS B+/B- ─> LiFePO4 32140 (spot-welded tabs)
BMS P+/P- ─> switch ─┬─> E22 VCC (works from 2.5 V)
                      └─> mini boost (5 V bridge) ─> ESP32 board 5V pin
```

**The mini boost comes set to 12 V.** Before connecting it to anything:
1. Bridge the **5V** solder pads (and make sure no other voltage pad is bridged).
2. Feed it from a cell or a 3–4 V source and measure the output with a
   multimeter: it must read **about 5 V**. 12 V would destroy the ESP32.
3. Only then connect the board.

It gives 5 V / 1 A at 3.7 V input, a bit less at LiFePO4's 3.2 V. That's
enough because it only feeds the ESP32 board (~0.35 A peak); the E22 runs
straight from the cell.

```
Portable unit
USB ─> charger/boost module BAT+/BAT- ─> 2× 18650 in parallel
charger/boost module 5V OUT ─> switch ─┬─> E22 VCC (+ 470 µF)
                                        └─> ESP32 board 5V pin
```

The portable module charges at 1 A, cuts off at 2.9 V (protects the cells)
and gives 5 V / 1 A. Portables therefore keep LoRa TX power moderate (about
20–22 dBm) so ESP32 + E22 stay under 1 A; the base's E22 runs from the cell
and can go higher.

- Parallel 18650s: **identical new cells, at the same voltage** before they
  are connected.
- **Portable cells are swappable** (spring holders; only the base's LiFePO4 is
  spot-welded). Swap rules: switch off first; swap **both** cells together,
  both **fully charged**; same model in both slots; mark **+** on each holder
  (a reversed cell shorts its partner). Charge spares outside the box with the
  spare TP4056 + a holder, or an XTAR MC1 USB-C charger (Pil Mağazası, ~248 TL).
- In the store, check the Europlus cells make contact in the holders (flat-top
  cells don't touch every holder's + contact).
- **Battery % on LiFePO4 is harder:** its voltage stays almost flat (about
  3.2–3.3 V) for most of the charge, then drops fast near empty. The firmware
  will show "full / OK / low" from voltage instead of a precise percentage.
- The node runs while charging, so the charger may hold the cell at 3.6 V
  instead of switching off. LiFePO4 tolerates this much better than Li-ion; it
  ages the cell slightly, acceptable for this project.

### Left out on purpose

- **Base GPS** is used once at start-up (it doesn't move), then switched off.
- **MQ-2 gas/smoke sensor**: its heater draws ~150 mA all the time (~0.75 W),
  more than a power-saving node uses in total.
- **Flame sensor modules**: only see a flame within about a metre.
- **Spare E22**: decided against (budget).
