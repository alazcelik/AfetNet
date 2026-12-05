# Design decisions

Record each important choice and the reason. Judges will ask "why?".

| Date | Decision | Why | Alternatives considered |
|---|---|---|---|
| 2026-11 | Use LoRa radio | Long range on little power, works without any network infrastructure | Wi-Fi mesh (short range), 2.4 GHz nRF24/Si24R1 modules (short range, blocked by walls, interfere with Wi-Fi) |
| 2026-11 | Own firmware instead of Meshtastic | Competition entry must be our own system | Meshtastic (ready-made, but not ours) |
| 2026-11 | ESP32-S2 Mini + SX1278, 3 nodes | Cheapest setup with enough pins and memory; 3 nodes needed to show relaying | ESP8266 D1 Mini (fewer pins), classic ESP32 (adds Bluetooth we don't need), Heltec V3 (all-in-one but imported, pricier) |
| 2026-11 | Phone access through a Wi-Fi hotspot + web page | No app install needed in an emergency; S2 has Wi-Fi but no Bluetooth | Bluetooth app (needs install, S2 can't) |
| 2026-12 | RadioLib as the radio driver | Well-tested open-source library for the SX1278; our own work is the protocol and interface on top | Writing raw SPI register code (slow, error-prone) |
| 2026-12 | Project name: **AfetNet** | *Afet* means disaster in Turkish; short, says what it is for | "LoRa mesh box" (working title) |
| 2026-12 | Ra-01 (spring-antenna pad) instead of Ra-02 (IPEX socket) | Same SX1278 chip and code; Ra-01 is cheaper and comes with an antenna (264.64 TL at Direnc.net) | Ra-02 + separate antenna (more expensive, better range later); Robocombo Ra-01 without antenna |
| 2026-12 | Power the finished box from 18650 → protected TP4056 → S2 Mini 5V pin, no battery shield (proposed; verify in M7) | Cheaper and wastes less energy than boosting to 5 V just to drop back to 3.3 V; protection board stops over-discharge | 18650 battery shield with 5 V boost output (original plan) |
| 2026-12 | Buy from Türkiye shops only, cheapest listed price | Budget; fast delivery; no import fees or customs delays | AliExpress (cheaper per part, slow, customs risk) |
| 2026-12 | Hardware budget raised to 5,000 TL for 3 nodes; good value over absolute minimum | Better range, battery life and outdoor use make a stronger, more reliable demo | Minimum build at ~1,994 TL (still documented in `bom.md`) |
| 2026-12 | Ra-02 + IPEX→SMA pigtail + 3 dBi external antenna (replaces the Ra-01 choice above) | The antenna is the cheapest way to more range; same SX1278 chip, so no firmware change | Ra-01 spring antenna (weak); Ra-01S/SX1268 (~614 TL, firmware changes, extra TX power not usable at 10 mW) |
| 2026-12 | 0.96" OLED on each node | Range tests without a laptop (shows RSSI); battery and status for the demo | Serial monitor only |
| 2026-12 | 2 × 18650 in parallel + small 6 V solar panel per node (buy at M7, after measuring current draw) | Disaster power cuts last days; solar lets a node keep running without anyone recharging it | 1 cell, USB recharge only |
| 2026-12 | Plastic IP65 junction box (150×110×70) | Weatherproof; plastic lets the S2 Mini's on-board Wi-Fi antenna work | Aluminium box (blocks Wi-Fi); small non-sealed project box |
| 2026-12 | Buy everything from Robocombo | One shop, free shipping over 2,000 TL, prices checked on their pages | Mixing shops (slightly cheaper parts, many shipping fees) |
| 2026-12 | ESP32-S3 Mini (S3FH4R2) instead of ESP32-S2 Mini | Two cores (radio code apart from Wi-Fi/web server), more RAM, BLE keeps a Bluetooth app possible; same tools | S2 Mini (184.50 TL, single core, enough for a demo); ESP32-C3 (cheap, single core) |
| 2026-12 | Ra-01 + 17.3 cm quarter-wave wire antenna (replaces the Ra-02 + 3 dBi plan above) | Robocombo has no Ra-02 or IPEX-SMA cable in stock; a quarter-wave wire is resonant at 433 MHz, beats a spring antenna and costs nothing | Robocombo "5 KM" SX1278 with spring antenna (less documented); EBYTE UART modules (radio hidden behind vendor firmware, mostly 868/900 MHz, 30 dBm versions far over the limit) |
| 2026-12 | One Aspilsan 2800 mAh 18650 + 3 W solar per node (replaces 2 × LG + small panel) | Fits budget at Robocombo; Turkish-made cell; larger panel can roughly cover a day's use in good sun (to measure in M7) | 2 cells per node (over budget with S3); 0.9 W panel (cheaper, slower charging) |
| 2026-12 | Sealed ABS box 115×65×56 (SE-035) | Gasketed against rain and dust; plastic lets Wi-Fi through | IP67 SF-236 (larger, 403.50 TL); unsealed project boxes |
| 2026-12 | Move to the 868 MHz band (replaces 433 MHz) | Higher allowed power in the 869.4–869.65 MHz sub-band (typically 500 mW, 10 % duty; to confirm with BTK); far more modules and antennas; Meshtastic's main European band | Stay on 433 MHz (better penetration per mW, but 10 mW limit and fewer parts) |
| 2026-12 | Hardware must be Meshtastic-capable; firmware stays our own | Lets us compare AfetNet with Meshtastic on the same hardware; originality claim stays intact | Talking Meshtastic's protocol (big job, loses our own packet format); running Meshtastic itself (not our work) |
| 2026-12 | Separate modules, no all-in-one LoRa boards | Student's choice; all-in-one Heltec V3-type boards were out of stock or over budget in Türkiye | Heltec V3 equivalent (Direnc.net, 1,836 TL, out of stock); T-Beam (3,800+ TL) |
| 2026-12 | ESP32-S3 Mini is required, not optional | Meshtastic does not support the ESP32-S2; S3 also gives two cores and BLE. 4 MB flash needs a custom flash-size setting for a Meshtastic build | ESP32-S3-WROOM-1 board (675.50 TL, also 4 MB flash) |
| 2026-12 | EBYTE E22-900M30S radio (SX1262) + 2 dBi IPEX antenna (replaces Ra-01) | SX1262 is Meshtastic's best-supported chip and works with RadioLib; LNA improves reception; in stock at Robocombo. Soldering done with help | E220-900M22S (LLCC68, 215 TL; partly supported by Meshtastic); EBYTE "T" UART modules (no soldering, but not Meshtastic-capable); E22-900M22S (not in stock in Türkiye) |
| 2026-12 | One Robocombo order, 4,602 TL; boxes, solar and a spare radio left for later | Free shipping over 2,000 TL; stays under 5,000 TL | Two orders (extra shipping) |
| 2026-12 | Waveshare ESP32-S3-WROOM-1 full-size board instead of S3 Mini; budget stretched to ~5,300 TL | Easier to wire (full pin rows), more GPIO, 8 MB PSRAM | ESP32-S3 Mini (445.50 TL, tiny, fewer pins) |
| 2026-12 | SMA port via IPEX→SMA-K cable + 5 dBi SMA antenna, from Robotistan (replaces the EBYTE FPC antenna) | External antennas can be swapped and upgraded; Robocombo's pigtail is out of stock | Fixed FPC antenna inside the box |
