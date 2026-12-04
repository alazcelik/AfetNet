# Bill of materials (BOM)

The cheapest parts we found that are sold by shops in Türkiye. All prices are
**KDV dahil** (VAT included), searched in **December 2026**. They come from
search-engine snapshots, so **check the live price and stock on each page
before ordering**, and expect shipping on top (one fee per shop).

## Phase 1: proof of concept (M1–M6)

Enough to build 3 working nodes powered by power banks.

| Part | Qty | Shop | Unit price | Line total | Why this one |
|---|---|---|---|---|---|
| ESP32-S2 Mini V1.0 (Wemos/Lolin) | 3 | [Robocombo](https://www.robocombo.com/esp32-s2-mini-v1.0-wifi-gelistirme-karti-3867) | 174.96 TL | 524.88 TL | Cheapest S2 Mini found; next cheapest was Komponentci (215.45 TL), Direnc.net (232.47 TL) |
| Ra-01 SX1278 433 MHz LoRa module **with spring antenna** | 3 | [Direnc.net](https://www.direnc.net/ra-01-yay-antenli-433mhz-lorawan-modulu) | 264.64 TL | 793.92 TL | Cheapest SX1278 that includes an antenna (see notes) |
| Female-female jumper wires, 40 × 20 cm | 1 pack | [Direnc.net](https://www.direnc.net/40-adet-disi-disi-jumper-kablo-20cm) | 23.89 TL | 23.89 TL | 7 wires per node × 3 nodes = 21; a pack covers all three. Showed out of stock in one snapshot; check |
| USB power bank | 3 | already owned | — | — | Test power |
| USB-C **data** cable | 1 | already owned? | — | — | Some cheap cables are charge-only and can't flash the board |

**Phase 1 total: 1,342.69 TL** (447.56 TL per node), plus shipping.

### Notes on the radio

- **Ra-01 vs Ra-02:** both use the same SX1278 chip, so the firmware and
  RadioLib code don't change. The **Ra-01** has a solder pad for a spring
  antenna. The **Ra-02** has a tiny IPEX (u.FL) socket for a cable to an
  external antenna. The Ra-01 is cheaper and the antenna comes with it, so it
  wins for the proof of concept.
- Direnc.net says the spring antenna may arrive **unsoldered**. If so, solder
  it on **before** powering the module (never transmit without an antenna).
- Robocombo's Ra-01 is cheaper at 237.60 TL, but its listing says **no
  antenna**, and a separate 433 MHz antenna costs more than the difference.
- Ra-01 pads are 2 mm pitch half-holes, not 2.54 mm pins, so jumper wires won't
  plug in. Cut a jumper in half and solder the bare end to the module pad; the
  female end plugs onto the S2 Mini's header pin.

## Phase 2: battery-powered box (M7)

| Part | Qty | Shop | Unit price | Line total | Why this one |
|---|---|---|---|---|---|
| 18650 Li-ion cell, LG M26 2600 mAh (genuine, new) | 3 | via [Akakçe](https://www.akakce.com/pil/en-ucuz-lg-m26-18650-3-7-volt-2600-mah-li-ion-orjinal-lg-fiyati,927985648.html) (lowest listed) | 137.50 TL | 412.50 TL | Cheapest new brand-name cell found. Avoid used ("2.el") or no-name cells claiming huge capacity |
| Single 18650 holder | 3 | [Direnc.net](https://www.direnc.net/18650-lityum-iyon-pil-yuvasi-1-kanal) | 11.64 TL | 34.92 TL | Cheapest found; check whether wires are attached |
| TP4056 Type-C charger, **protected version** (korumalı) | 3 | [Robiz](https://robiz.net/tp4056typec) | 24.00 TL | 72.00 TL | Charges the cell **and** cuts power before the cell is over-drained |
| Mini slide switch, 3-pin SPDT | 3 | [Direnc.net](https://www.direnc.net/3-pin-spdt-mini-on-off-switch-180) | 3.70 TL | 11.10 TL | On/off switch |
| Plastic project box 100 × 60 × 25 mm | 3 | [Robiz](https://robiz.net/projectbox1006025) | 40.32 TL | 120.96 TL | Fits board + radio + 18650; screws not always included |

**Phase 2 total: 651.48 TL** (217.16 TL per node).

**Grand total for 3 finished boxes: 1,994.17 TL** (about 665 TL per box),
plus shipping.

### Why there is no "battery shield" any more

The earlier plan used an 18650 battery shield with a 5 V output. That works,
but it's more expensive and wastes energy: it boosts 3.7 V up to 5 V, and the
S2 Mini then drops it straight back down to 3.3 V.

Cheaper plan: **18650 → protected TP4056 → switch → S2 Mini 5V (VBUS) pin.**
The S2 Mini's own regulator turns the cell's 3.5–4.2 V into the 3.3 V the
board and radio need. Once the cell drops below about 3.4 V there's no longer
enough headroom and the board may reset. That only happens near empty, and the
TP4056's protection cuts power completely before the cell gets damaged.

**Before building this (M7), we must check two things:**
1. The S2 Mini's regulator chip and its maximum current, from the board's
   schematic.
2. Whether plugging USB into the S2 Mini while the battery is connected would
   push 5 V back into the cell. **Until we know, switch the battery off
   before plugging in USB.**

Rough battery life: Wi-Fi hotspot running all the time draws on the order of
100 mA, so a 2600 mAh cell should last roughly a day. That's an estimate;
we'll measure it in M7.

## Not priced (tools, buy only if you don't have them)

- Soldering iron, solder, side cutters
- Multimeter (very useful for checking 3.3 V and battery voltage)

## Optional upgrades (later)

- Better 433 MHz antenna for range tests: a 3 dBi SMA antenna is about 67–110
  TL, but it needs a module with an antenna connector (Ra-02), not the Ra-01.
- A spare radio or board in case one gets damaged while soldering.
- Two 100 kΩ resistors per node to read battery voltage on the chat page (M7).
