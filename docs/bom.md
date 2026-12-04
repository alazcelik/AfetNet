# Bill of materials (BOM)

**Budget: 5,000 TL for 3 nodes.** The goal isn't the absolute cheapest parts.
It's good value: spend where it makes AfetNet work better (range, battery life,
holding up outdoors) and save where it doesn't.

Not included because we already have them: jumper wires, hookup wire,
resistors, headers, solder, tools, USB cables, power banks.

All prices are **KDV dahil** (VAT included), from shops in Türkiye, searched in
**December 2026**. They come from search-engine snapshots, so **check the live
price, stock and exact connector type on each page before ordering**, and add
shipping (one fee per shop).

## Buy now: for M1–M6 (radio, range, mesh, web chat)

| Part | Qty | Shop | Each | Total |
|---|---|---|---|---|
| ESP32-S2 Mini V1.0 | 3 | [Robocombo](https://www.robocombo.com/esp32-s2-mini-v1.0-wifi-gelistirme-karti-3867) | 174.96 | 524.88 |
| Ra-02 SX1278 433 MHz LoRa module (IPEX antenna socket) | 3 | [TLS Robotik](https://www.tlsrobotik.com/urun/lora-ra-02-sx1278-433mhz-yayilma-spektrumlu-kablosuz-alici-verici-modulu/) | 321.52 | 964.56 |
| IPEX (u.FL) → SMA female pigtail cable | 3 | [Motorobit](https://www.motorobit.com/female-sma-ufl-ipx-ipex-antenna-cable) | 66.66 | 199.98 |
| 433 MHz 3 dBi SMA antenna | 3 | [Kartal Otomasyon](https://www.kartalotomasyon.com.tr/urun/433mhz-rf-3dbi-sma-anten) | 66.70 | 200.10 |
| 0.96" OLED display, I2C, SSD1306 | 3 | [Robocombo](https://www.robocombo.com/0.96-inch-128x64-i2c-oled-ekran-ssd1306-beyaz-2897) | 110.35 | 331.05 |
| **Spare** ESP32-S2 Mini | 1 | [Robocombo](https://www.robocombo.com/esp32-s2-mini-v1.0-wifi-gelistirme-karti-3867) | 174.96 | 174.96 |
| **Spare** Ra-02 | 1 | [TLS Robotik](https://www.tlsrobotik.com/urun/lora-ra-02-sx1278-433mhz-yayilma-spektrumlu-kablosuz-alici-verici-modulu/) | 321.52 | 321.52 |

**Subtotal: 2,717.05 TL**

## Buy later: for M7 (battery box)

Wait until M5 works and we've **measured** how much current a node really
draws. Then we know whether this battery and solar setup is right before
spending money on it.

| Part | Qty | Shop | Each | Total |
|---|---|---|---|---|
| 18650 cell, LG M26 2600 mAh (genuine, new) | 6 (2 per node) | via [Akakçe](https://www.akakce.com/pil/en-ucuz-lg-m26-18650-3-7-volt-2600-mah-li-ion-orjinal-lg-fiyati,927985648.html) | 137.50 | 825.00 |
| Single 18650 holder (two per node, wired in parallel) | 6 | [Direnc.net](https://www.direnc.net/18650-lityum-iyon-pil-yuvasi-1-kanal) | 11.64 | 69.84 |
| TP4056 Type-C charger, **protected** (korumalı) | 3 | [Robiz](https://robiz.net/tp4056typec) | 24.00 | 72.00 |
| Mini slide switch, 3-pin | 3 | [Direnc.net](https://www.direnc.net/3-pin-spdt-mini-on-off-switch-180) | 3.70 | 11.10 |
| Çetinkaya ÇP 1051 plastic junction box 150 × 110 × 70 mm, IP65 | 3 | [Ariproses](https://www.ariproses.com/urun/cetinkaya-pano-cp-1051-150x110x70-siva-ustu-tipali-opak-abs-buat) | 141.86 | 425.58 |
| Solar panel 6 V 230 mA (~1.4 W) | 3 | [Robotistan](https://www.robotistan.com/sun-panel-6v-230ma-illuminated) | 242.94 | 728.82 |

**Subtotal: 2,132.34 TL**

## Total

| | TL |
|---|---|
| Buy now (M1–M6) | 2,717.05 |
| Buy later (M7) | 2,132.34 |
| **Total** | **4,849.39** |
| Left for shipping | ~150 |

That's tight for shipping across about 9 shops. Ways to make room:
- **Combine shops.** Check whether Robocombo or Direnc.net sell the small items
  (holders, switch, TP4056, pigtail). Paying a few TL more per part is worth
  it if it saves a whole shipping fee.
- **Solar is the first thing to cut** if money runs short (−728.82 TL). The
  boxes work fine without it; they just need recharging over USB.
- Drop to one cell per node (−412.50 TL), which halves battery life.

## Why each upgrade (compared with the minimum list)

**Ra-02 + external 3 dBi antenna instead of the Ra-01 spring antenna.** The
antenna is the cheapest way to get more range. A spring antenna is small and
inefficient. A proper antenna radiates better and also *hears* better, so it
helps both directions. The Ra-02 is the same SX1278 chip as the Ra-01, so
**the firmware doesn't change**. It just has a socket for an external antenna.
The pigtail cable lets the antenna screw onto the outside of the box. Check
connector types: the pigtail should be **SMA female** (a hole in the middle)
and the antenna **SMA male** (a pin). "RP-SMA" parts look the same but don't
work together.

**Why not a newer SX1268 (Ra-01S) radio?** It costs about 614 TL each, nearly
double, and needs firmware changes (different chip, extra BUSY pin). Its main
advantages are more transmit power, which we can't use because of the 10 mW
limit, and lower receive current. The antenna upgrade buys more range per lira.

**OLED display.** It's useful long before the box is finished. In the M2 range
test you can walk around with a node and read the signal strength (RSSI) on
its screen, no laptop needed. Later it shows battery level, the hotspot name
and message count, which is good for a demo. It uses the I2C pins already
reserved in `hardware.md` (GPIO 33/35).

**Spare board and radio.** Radios get damaged by one mistake (powering without
an antenna, or touching 5 V). A spare keeps a competition demo alive.

**Two 18650 cells in parallel (5,200 mAh).** About double the battery life of
one cell. Rough estimate: around two days with the Wi-Fi hotspot always on;
we'll measure the real number in M7. Rules for parallel cells: **same model,
bought together, and charged to the same voltage before connecting them**,
otherwise one cell rushes current into the other.

**Plastic IP65 box, not metal.** The S2 Mini's Wi-Fi antenna is on the board,
inside the box. A metal (aluminium) box would block Wi-Fi completely. 150 ×
110 × 70 mm fits two cells, the boards and the charger. The lid is opaque, so
cut a small window for the OLED. Sellers disagree on whether this model is
IP65 or IP54, so check the label.

**Solar panel.** After a disaster, mains power may be out for days. A small
panel on top of the box charges the cells during the day, so a node can keep
running without anyone recharging it. That's a strong point for judges.
**Check before buying:** the TP4056 accepts at most 8 V at its input. A "6 V"
panel can show more than 6 V in full sun with nothing connected, so measure
or check the panel's open-circuit voltage (Voc).

## Power wiring (M7, to be verified)

18650 × 2 (parallel) → protected TP4056 → switch → S2 Mini **5V** pin.
The solar panel (or USB-C) plugs into the TP4056 input.

The S2 Mini's own regulator turns 3.5–4.2 V from the cells into 3.3 V for the
board, radio and display, so no 5 V boost board is needed. Before building,
we must check from the S2 Mini schematic:
1. The regulator chip and its maximum current.
2. Whether plugging USB into the S2 Mini while the battery is connected pushes
   5 V back into the cells. **Until we know, switch the battery off before
   plugging in USB.**

## The minimum version (for comparison)

The cheapest working set was **about 1,994 TL for 3 boxes**: S2 Mini + Ra-01
with spring antenna, one 18650, TP4056, small 100 × 60 × 25 mm box, no
display, no spares, no solar. It's useful to tell judges both numbers: "a
minimum node costs about 665 TL, our full outdoor solar node about 1,450 TL."
