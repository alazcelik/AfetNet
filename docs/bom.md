# Bill of materials (BOM): what is left to buy

**One shop: [Robo90](https://www.robo90.com) · 3,051.37 TL · free shipping**
(orders over 1,500 TL), or pick it up in their Ostim store in Ankara.

Checked on **29 December 2026** by filling a cart with these exact quantities:
everything was in stock. Prices include KDV (VAT) and can change.

Only parts we still need are listed. The boards, radios, antennas, screens and
capacitors for all three nodes are bought (see [hardware.md](hardware.md)); so
are the Pi 4 and Wi-Fi dongle for the shared base station box.

| Part | Base | 2 portables | Qty | Each (TL) | Total (TL) |
|---|---|---|---|---|---|
| [TenPower INR18650-32HE cell, 3200 mAh](https://www.robo90.com/tenpower-inr18650-32he-37v-3200-mah-li-ion-sarjli-pil-10a) | 4 | 2 + 2 | 8 | 216.30 | 1,730.40 |
| [Power-bank board FM5324: USB-C 2 A charging + 5 V 2 A out + protection](https://www.robo90.com/5v-2a-powerbank-devresi-fm5324) | 1 | 1 + 1 | 3 | 61.80 | 185.40 |
| [4-cell 18650 holder, 8 pins](https://www.robo90.com/4lu-18650-pil-yuvasi-8-pin-pcb-tip) | 1 | – | 1 | 61.80 | 61.80 |
| [Single 18650 holder with wires](https://www.robo90.com/tekli-18650-pil-yuvasi-kablolu) | – | 2 + 2 | 4 | 18.54 | 74.16 |
| [On/off switch, round, 15 mm hole](https://www.robo90.com/mini-yuvarlak-switch-on-off-16mm-siyah) | 1 | 1 + 1 | 3 | 18.54 | 55.62 |
| [100 kΩ resistors, pack of 10 (battery voltage reading)](https://www.robo90.com/100k-direnc-paketi-1-4-w-10-adet) | 2 | 2 + 2 | 1 pack | 3.09 | 3.09 |
| [GY-NEO6MV2 GPS module](https://www.robo90.com/gy-neo6mv2-gps-modulu-ucus-kontrol-sistemi) | – | 1 + 1 | 2 | 247.20 | 494.40 |
| [MPU6050 accelerometer (earthquake shaking)](https://www.robo90.com/mpu6050-6-eksen-ivme-ve-gyro-sensoru-gy-521) | 1 | – | 1 | 185.40 | 185.40 |
| [SHT31 temperature + humidity ¹](https://www.robo90.com/sht31-dis-dijital-sicaklik-ve-nem-sensoru) | 1 | – | 1 | 185.40 | 185.40 |
| [Water level sensor (flood)](https://www.robo90.com/su-seviyesi-sensoru-water-rain-sensor-arduino-uyumlu) | 1 | – | 1 | 16.07 | 16.07 |
| [Active buzzer, 5 V](https://www.robo90.com/buzzer-aktif-5v) | 1 | 1 + 1 | 3 | 8.75 | 26.26 |
| [BC548 transistor (drives the buzzer)](https://www.robo90.com/bc548-npn-transistor-bjt-to-92) | 1 | 1 + 1 | 3 | 8.65 | 25.96 |
| [Push button 6×6×12 mm (SOS / hotspot wake)](https://www.robo90.com/6x6x12mm-push-tact-buton-4-pin) | 1 | 1 + 1 | 3 | 2.47 | 7.42 |
| **Total** | | | | | **3,051.37** |

¹ Skip it if the SHT31 from the December Robocombo order is for AfetNet and not
tarlAI (−185.40 TL).

**Also needed, if not at home:** 4 M3 × 12 mm countersunk screws per case and
three 1 kΩ resistors (one per buzzer).

### Can it be cheaper?

Pil Mağazası (also in Ostim) sells the
[same cells](https://pilmagazasi.com/products/tenpower-inr18650-32he-3200mah-li-ion-pil)
for 190 TL. That saves 210.40 TL, but only when picking up at both shops. Online,
the two shipping fees (100 + 139 TL) make it more expensive than one Robo90 order.

## Why these parts

- **TenPower 32HE cells:** a real cell maker, rated 10 A, far more than a node
  needs. The EVE 3200 mAh cells planned before are sold out. Robo90 takes no
  returns on cells.
- **FM5324 board:** everything on one board: USB-C charging at 2 A, 5 V 2 A
  output with solder pads, charge LEDs, and protection against over-charge,
  over-discharge, over-current and short circuit. One per node.
- **Bare buzzer + BC548:** an ESP32 pin can't safely drive a 5 V buzzer by
  itself, so a small transistor does the switching. (The buzzer module planned
  before is sold out.)
- **Base without GPS:** its position is entered once by hand.

| Node | Battery | Energy | Hotspot always on (~0.7 W) | Hotspot only when needed (~0.3 W) | Full charge (2 A phone charger) |
|---|---|---|---|---|---|
| Base | 4 × 3200 mAh parallel | ~46 Wh | ~2 days | ~5 days | ~6–7 h |
| Portable | 2 × 3200 mAh parallel | ~23 Wh | ~1 day | ~2.5 days | ~3–4 h |

These are estimates; the real current still has to be measured.

## Wiring (same on every node)

```
cells in parallel ─> board + / -   (battery pads)
USB-C (phone charger) ─> board
board 5V + ─> switch ─┬─> ESP32 board 5V pin
                       └─> E22 VCC (pads 9+10, with the 470 µF + 100 nF)
board 5V - ─> GND of everything

cell + ─> 100 kΩ ─┬─> 100 kΩ ─> GND        (battery voltage ÷ 2)
                  └─> ESP32 ADC pin        (4.2 V full → 2.1 V, safe for the ADC)

5 V ─> buzzer + , buzzer - ─> BC548 collector
ESP32 pin ─> 1 kΩ ─> BC548 base , BC548 emitter ─> GND
```

The switch goes on the **5 V output**, not on the cells: then the box still
charges when it is switched off.

## Before the first power-up

1. **Parallel cells must start at the same voltage.** Measure each one and only
   connect them when they are within 0.05 V (charge the low ones first).
   Otherwise a big current flows from one cell into the other.
2. **4-cell holder:** join all 4 **+** pins and all 4 **−** pins. Check with the
   multimeter (beep mode, no cells in) that **+** and **−** don't touch.
3. **Polarity:** a cell put in backwards can destroy the board. Mark **+** on
   every holder.
4. **These cells have a flat top.** Check that they make contact in the holders.
5. **Test one power-bank board alone first:** does its 5 V come on by itself, and
   does it stay on for an hour with a node running? Power-bank boards can switch
   off when little current is drawn, and some need a button (the **K** pad) to
   start. If it won't stay on, use Robo90's
   [1 A board](https://www.robo90.com/5v-lityum-pil-sarj-modulu-voltaj-yukseltici)
   (26.57 TL, micro USB) for that node.
6. **Swapping portable cells:** switch off, swap **both** together, both full.

## Left out on purpose

- **LiFePO4:** one cell type everywhere is simpler, no spot-welding.
- **Solar panel:** needs its own 5 V regulator. Possible later.
- **MQ-2 gas sensor:** its heater draws ~150 mA all the time.
- **Flame sensors:** only see a flame within about a metre.
- **Spare E22:** budget.

## Background: why this board and radio (already bought)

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
