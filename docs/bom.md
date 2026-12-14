# Bill of materials (BOM)

**Budget: about 5,000 TL for the 3 nodes' core parts (bought) + about
2,500 TL for batteries, chargers, GPS and sensors. Remaining parts: Robo90 +
Pil Mağazası in Ostim, Ankara.**

Requirements behind this list:
- **868 MHz** band.
- **Separate modules**, no all-in-one LoRa boards.
- **Meshtastic-capable hardware.** AfetNet runs our own firmware, but the
  same hardware could also run Meshtastic, for comparison tests.
- The radio module's edge pads **need soldering**, done with help from a
  teacher, school lab or makerspace.

Prices are read from the shops' own product pages on **9 December 2026**,
KDV (VAT) included. Prices change, so check the cart total before paying.
Robocombo ships free over 2,000 TL (otherwise 150 TL). Robotistan ships free
over 1,500 TL. The remaining parts are all picked up in Ostim.

Not included because we already have them: wires, resistors, pin headers,
solder, tools, USB cables, power banks.

## Summary: what is left to buy (all in Ostim, pickup)

Two shops next to each other in **Ostim, Ankara**: no online orders, no
shipping. Prices from the shops' pages on **14 December 2026**.

| | Shop | What | Total (TL) |
|---|---|---|---|
| ✅ **Bought** | Robocombo, Robo90 | 3 ESP32-S3 boards, 3 E22 radios, 3 PCB antennas, capacitors, OLEDs | – |
| 🛒 1 | **Pil Mağazası** | 8× EVE 18650 cells, 3 charge + 5 V boards, 4 single holders | 1,445.00 |
| 🛒 2 | **Robo90** | 4-cell holder, 2 GPS, sensors, buzzers, buttons, switches, resistors | 1,054.48 |
| | | **Still to buy** | **2,499.48** |

## ✅ Already bought (Robocombo, December 2026)

| Part | Qty | Each | Total |
|---|---|---|---|
| [Waveshare ESP32-S3-WROOM-1 board (full size)](https://robocombo.com/esp32-s3-wroom-1-gelistirme-karti-240mhz-4332) | 3 | 677.50 | 2,032.50 |
| [EBYTE E22-900M30S (SX1262, 868 MHz, SPI)](https://robocombo.com/ebyte-e22-900m30s-sx1262-lora-module-868mhz-wirele-4783) | 3 | 616.00 | 1,848.00 |
| EBYTE LoRa PCB antenna, 868/915 MHz, 2 dBi, IPEX | 3 | 139.00 | 417.00 |
| 470 µF 16 V electrolytic (shared with tarlAI) | 15 | 4.00 | 60.00 |
| 100 nF ceramic (shared with tarlAI) | 5 | 1.50 | 7.50 |

The PCB antennas plug straight into the E22's IPEX socket: good for M1 desk
tests. No SMA antennas are bought for now.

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

### SMA port and antenna (later, not bought now)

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

### OLED, battery, charger

The OLED shows signal strength during range tests. Batteries and chargers:
see "Power and sensors" below (all 18650 Li-ion, one all-in-one charge + 5 V
board per node).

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

## 🛒 Power and sensors (Ostim pickup): 1 base station + 2 portable units

The three nodes get two roles:
- **Base station (1):** fixed, high up (roof/balcony), **4× 18650 in
  parallel**, disaster sensors. Also the relay in the middle of the mesh.
- **Portable unit (2):** goes in the household emergency bag (*afet
  çantası*). 2× 18650 (swappable), GPS, SOS button + buzzer.

Every node uses the **same 18650 cell** and the **same all-in-one board**
(USB-C charging + 5 V boost + protection), so spares fit every box.

### Order 1: Pil Mağazası (Ostim, pickup)

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [EVE INR18650-33V 3200 mAh Li-ion](https://pilmagazasi.com/products/eve-inr-18650-33v-3200mah-li-ion-sarjli-pil) | 4 | 2 + 2 | 8 | 145.00 | 1,160.00 |
| [Powerbank board: USB-C 2 A charging + 5 V boost + protection](https://pilmagazasi.com/products/powerbank-devresi-2a-type-c-girisli) | 1 | 1 + 1 | 3 | 75.00 | 225.00 |
| [18650 single holder, with wires](https://pilmagazasi.com/products/18650-kablolu-pil-yuvasi) | – | 2 + 2 | 4 | 15.00 | 60.00 |

**Pil Mağazası total: 1,445.00 TL**

### Order 2: Robo90 (Ostim, pickup)

| Part | Base | Portables | Qty | Each | Total |
|---|---|---|---|---|---|
| [4× 18650 holder, **8 pin** PCB type (every cell has its own 2 pins)](https://www.robo90.com/4lu-18650-pil-yuvasi-8-pin-pcb-tip) | 1 | – | 1 | 61.20 | 61.20 |
| [GY-NEO6MV2 GPS module](https://www.robo90.com/gy-neo6mv2-gps-modulu-ucus-kontrol-sistemi) | – | 1 + 1 | 2 | 244.80 | 489.60 |
| [MPU6050 accelerometer (earthquake shaking, box tipped over)](https://www.robo90.com/mpu6050-6-eksen-ivme-ve-gyro-sensoru-gy-521) | 1 | – | 1 | 183.60 | 183.60 |
| [SHT31-DIS temperature/humidity (heat/fire, shelter conditions)](https://www.robo90.com/sht31-dis-dijital-sicaklik-ve-nem-sensoru) ¹ | 1 | – | 1 | 183.60 | 183.60 |
| [Water level sensor (flood)](https://www.robo90.com/su-seviyesi-sensoru-water-rain-sensor-arduino-uyumlu) | 1 | – | 1 | 15.91 | 15.91 |
| [Active buzzer alarm module](https://www.robo90.com/aktif-buzzer-alarm-modulu) | 1 | 1 + 1 | 3 | 18.36 | 55.08 |
| [Tact button 6×6×12 mm (SOS / hotspot wake)](https://www.robo90.com/6x6x12mm-push-tact-buton-4-pin) | 1 | 1 + 1 | 3 | 2.45 | 7.35 |
| [SMTS-102 slim toggle switch (on/off; use 2 of its 3 pins)](https://www.robo90.com/smts-102-toggle-switch-on-on-slim) | 1 | 1 + 1 | 3 | 18.36 | 55.08 |
| [100 kΩ resistors, pack of 10 (battery voltage reading, 2 per node)](https://www.robo90.com/100k-direnc-paketi-1-4-w-10-adet) | 2 | 2 + 2 | 1 pack | 3.06 | 3.06 |

**Robo90 total: 1,054.48 TL**

¹ Skip it if the SHT31 from the December Robocombo order is for AfetNet
rather than tarlAI (−183.60 TL).

The base station has **no GPS**: it never moves, so its position is entered
once by hand. A third GPS can be added later (244.80 TL).

### Why these cells and this board

- **EVE INR18650-33V, 3200 mAh:** the cheapest capacity per mAh among cells
  from a big, known maker at Pil Mağazası (45 TL per 1000 mAh). EVE is one of
  the world's large cell factories; the 33V is rated 10 A, far more than a node
  needs. Cheaper-per-mAh no-name cells were skipped: fake ratings are common.
- **Powerbank board (2 A USB-C):** charging and the 5 V boost on one board,
  with over-charge, over-discharge, over-current and short-circuit protection,
  and support for cells in parallel. 2 A charging matters for the base's
  12.8 Ah pack (the 1 A boards would need ~13 h).

| Node | Battery | Energy | Hotspot always on (~0.7 W) | Hotspot only when needed (~0.3 W) | Full charge (2 A phone charger) |
|---|---|---|---|---|---|
| Base | 4 × 3200 mAh parallel | ~46 Wh | ~2 days | ~5 days | ~6–7 h |
| Portable | 2 × 3200 mAh parallel | ~23 Wh | ~1 day | ~2.5 days | ~3–4 h |

### Wiring (same on every node)

```
cells in parallel ─> board B+ / B-
USB-C (phone charger) ─> board input
board 5 V out ─> switch ─┬─> ESP32 board 5V pin
                          └─> E22 VCC (pads 9+10, with the 470 µF + 100 nF)
cell + ─> 100 kΩ ─┬─> 100 kΩ ─> GND        (battery voltage ÷ 2)
                  └─> ESP32 ADC pin        (4.2 V full → 2.1 V, safe for the ADC)
```

Put the switch on the **5 V output**, not on the cells: then the box still
charges when it is switched off.

### Before the first power-up

1. **Parallel cells must start at the same voltage.** Use cells of the same
   model, measure each with a multimeter, and only connect them when they are
   within 0.05 V of each other (charge the low ones first). Otherwise a big
   current flows from one cell into the other.
2. **The 4-cell holder:** wire all 4 **+** pins together and all 4 **−** pins
   together. Check with the multimeter (beep mode, no cells in) that **+** and
   **−** are not connected to each other.
3. **Polarity:** the board has **no reverse-polarity protection**. A cell put
   in backwards, or B+/B− swapped, destroys it. Mark **+** on every holder.
4. **Test the board's auto-off:** power-bank boards switch their 5 V off when
   the load is very small (they think the phone is full). A node with Wi-Fi on
   should draw enough, but run one node for an hour on battery and check it
   never switches off. If it does, use Robo90's
   [5V Lityum Pil Şarj Modülü](https://www.robo90.com/5v-lityum-pil-sarj-modulu-voltaj-yukseltici)
   (26.32 TL, 1 A, no auto-off) for that node.
5. **Swapping portable cells:** switch off, swap **both** cells together, both
   fully charged, same model.

### Left out on purpose

- **LiFePO4** (replaced 2026-12-14): one cell type everywhere is simpler and
  cheaper overall, no spot-welding, no special 3.6 V charger.
- **Solar panel:** a 6 V panel would need its own 5 V regulator in front of
  the board's USB-C input. Possible later; the base's 4 cells last days anyway.
- **MQ-2 gas/smoke sensor:** its heater draws ~150 mA all the time.
- **Flame sensor modules:** only see a flame within about a metre.
- **Spare E22:** decided against (budget).
