# Bill of materials (BOM)

**Budget: 5,000 TL for 3 nodes. Shop: Robocombo only.**

Prices are read from Robocombo's own product pages on **4 December 2026**,
KDV (VAT) included. Prices change, so check the cart total before paying.

Robocombo shipping: **free over 2,000 TL**, otherwise 150 TL. Each of the two
orders below is over 2,000 TL, so both ship free.

Not included because we already have them: wires, resistors, headers,
solder, tools, USB cables, power banks.

## Order 1: now, for M1–M6 (radio, range, mesh, web chat)

| Part | Qty | Each | Total |
|---|---|---|---|
| [ESP32-S3 Mini (ESP32-S3FH4R2)](https://www.robocombo.com/esp32-s3-mini-gelistirme-karti-esp32-s3fh4r2-4331) | 3 | 445.50 | 1,336.50 |
| [Ra-01 SX1278 433 MHz LoRa module](https://www.robocombo.com/1-km-menzilli-ra-01-lora-modulu-sx1278-433-m) (3 + 1 spare) | 4 | 246.00 | 984.00 |
| [0.96" OLED, I2C, SSD1306](https://www.robocombo.com/0.96-inch-128x64-i2c-oled-ekran-ssd1306-beyaz-2897) | 3 | 117.00 | 351.00 |
| Antenna: 17.3 cm straight wire (DIY, see below) | 4 | — | 0.00 |

**Order 1 total: 2,671.50 TL** (free shipping)

## Order 2: later, for M7 (battery box)

Order this once a node works and we've **measured** its real current draw,
so we know the battery and solar panel are the right size.

| Part | Qty | Each | Total |
|---|---|---|---|
| [Aspilsan INR18650-A28 2800 mAh cell](https://robocombo.com/aspilsan-inr18650-a28-3-7v-2800mah-li-ion-pil-4709) | 3 | 184.50 | 553.50 |
| [18650 single holder, with wires](https://www.robocombo.com/18650-tip-pil-yuvasi) | 3 | 18.50 | 55.50 |
| [TP4056 charger, **protected** (korumalı), micro USB](https://www.robocombo.com/1s-37v-lipo-pil-sarj-modulu) | 3 | 9.50 | 28.50 |
| [Slide on/off switch 180° (IC-205)](https://robocombo.com/surgulu-onoff-switch-180-ic-205-3357) | 3 | 6.50 | 19.50 |
| [Sealed (contalı) ABS box 115 × 65 × 56 mm (SE-035)](https://robocombo.com/115x65x56mm-contali-koyu-gri-kutu-se-035) | 3 | 218.50 | 655.50 |
| [Solar panel 6 V 500 mA (3 W), 110 × 175 mm](https://www.robocombo.com/6v-500ma-gunes-paneli-solar-panel-110x175mm-3635) | 3 | 338.00 | 1,014.00 |

**Order 2 total: 2,326.50 TL** (free shipping)

## Total: 4,998.00 TL

That's right at the budget, so there's no margin. If prices rise, cut in this
order:
1. Solar 6 V 150 mA panel (221.00) instead of 500 mA: −351 TL. It charges
   much more slowly.
2. [ESP32-S2 Mini](https://www.robocombo.com/esp32-s2-mini-v1.0-wifi-gelistirme-karti-3867)
   (184.50) instead of S3: −783 TL. The original plan, and it still works.
3. No spare radio: −246 TL.

## Why the ESP32-S3 instead of the S2

| | ESP32-S2 Mini | **ESP32-S3 Mini** | ESP32-C3 |
|---|---|---|---|
| Price | 184.50 | **445.50** | 199.50 |
| CPU cores | 1 | **2** | 1 |
| RAM | 320 KB + 2 MB PSRAM | **512 KB + 2 MB PSRAM** | 400 KB |
| Bluetooth | none | **BLE 5.0** | BLE 5.0 |
| Native USB | yes | yes | yes |

- **Two cores.** On the S2, Wi-Fi, the web server and our LoRa code all share
  one core. On the S3, Wi-Fi and the web server can run on one core while our
  radio and relaying code runs on the other. Radio timing gets more reliable
  when many phones are connected.
- **More RAM.** It holds more messages and more phone connections at once.
- **Bluetooth LE.** It keeps the option of a phone app over Bluetooth later.
  The S2 can't do that at all.
- It's the same chip family and the same Arduino/PlatformIO tools, so our code
  barely changes; only the pin numbers do.

Is the S2 enough? Yes, for 3 nodes and a demo. The S3 is a real upgrade, not
a must-have. If the budget gets tight, it's the second thing to cut.

## Why the Ra-01, and its antenna

Robocombo has no Ra-02 and no IPEX → SMA cable in stock, so the radio is the
**Ra-01**. It's the same SX1278 chip, sold without an antenna. The other SX1278
module at Robocombo (292 TL, "5 KM", spring antenna included) is less clearly
documented, and the Ra-01 is the better-known part.

**The antenna is a straight wire, 17.3 cm long.** That's a *quarter-wave*
antenna:

    wavelength = speed of light / frequency = 300,000,000 / 433,775,000 ≈ 69.1 cm
    quarter wave = 69.1 / 4 ≈ 17.3 cm

A straight wire of exactly this length resonates at our frequency. It works
noticeably better than the small spring antennas, and it costs nothing.
Solder it to the Ra-01's ANT pad, run it out of the box through a small hole
(seal it with hot glue), and keep it **straight and vertical**. Every node
must have its antenna fitted before power-up.

## Why the other parts

- **OLED display:** shows the signal strength (RSSI) during range tests, so no
  laptop is needed while walking around. Later it shows battery level and
  status for the demo.
- **Spare radio:** one mistake (power without an antenna, or 5 V) can kill a
  radio. A spare keeps the demo alive.
- **Aspilsan cell:** Aspilsan is a Turkish manufacturer (Kayseri), a nice
  point for judges, and the cell is cheaper than LG for similar quality.
- **Sealed ABS box:** keeps rain and dust out, and plastic lets the S3's
  on-board Wi-Fi antenna work. A metal box would block Wi-Fi.
- **3 W solar panel:** after a disaster, mains power can be out for days. In
  good sun the panel can put back roughly what a node uses in a day, so the
  node can keep running without anyone recharging it. We'll measure this in
  M7. The panel is bigger than the box, so mount it on top or beside it and
  bring the cable in through a sealed hole.

## Power wiring (M7, to be verified)

Solar panel (or USB) → protected TP4056 → 18650 cell → switch → ESP32-S3 Mini
**5V** pin. The board's own regulator makes the 3.3 V for the board, radio
and display.

Before building, check:
1. The TP4056 accepts at most **8 V**. Measure the panel's voltage in full sun
   with nothing connected (open-circuit voltage) before wiring it in.
2. From the board's schematic: whether plugging USB into the board while the
   battery is connected pushes 5 V back into the cell. **Until we know,
   switch the battery off before plugging in USB.**

## Firmware impact

The M1 code was written for the S2 Mini (`lolin_s2_mini`). With the S3 Mini,
`platformio.ini` needs a different board and `firmware/src/config.h` needs
new pin numbers. That's a small, separate step before M1.
