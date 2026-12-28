# AGENTS.md: handover for Codex (and any coding agent)

Read this first, then `CLAUDE.md` (project rules, still valid for you) and the
files in `docs/`. This file is the state of the project as of December 2026.

## The project in one paragraph
**AfetNet**: battery-powered boxes that let people text each other after a
disaster when phone networks are down. Boxes talk over **LoRa (868 MHz)** and
relay for each other (mesh). Android phones use the AfetNet app over
Bluetooth; other phones use the box's Wi-Fi hotspot and chat page. Student project for
competitions (target: TEKNOFEST, İnsanlık Yararına Teknoloji, Afet Yönetimi).
**Must be the student's own system**: own packet format, own relaying, own web
UI. No Meshtastic/MeshCore/Reticulum firmware. RadioLib is allowed and credited.

## How to work with this student
- They're a high-school-age student, learning. **Explain the why**, small steps,
  readable code over clever code. They must explain everything to judges.
- Casual chat style is fine; be short and concrete. Give shell commands in
  separate code blocks, in the order to run them. They use **Arch Linux** and
  **Windows** (clone in `%USERPROFILE%\AfetNet2`; `AfetNet` there is an old copy).
- Reply in **English**, even to a Turkish message.
- Keep `docs/roadmap.md` and `docs/decisions.md` updated when things change.
- Pin numbers live **only** in `firmware/src/config.h`.
- Never invent hardware facts: check the EBYTE manual / board photos.

## Status
- **M1 done**: two nodes exchanged packets on the desk (RSSI −31…−37 dBm,
  SNR ~11 dB, 147 ms on air at SF9/BW125/CR4-7).
- **Firmware (2026-12-14)**: `main.cpp` + `node.h` + `ble.h` + `web.h` + `page.h`.
  Android app over BLE, Wi-Fi page for iPhones, same text protocol
  (`docs/protocol.md`). Manual node scan, DM delivery ACKs + read receipts, fixed SF9.
- **Relaying + automatic power (2026-12-28)**: `mesh.h`. Managed flooding, max 3
  relays, 64-packet seen list, one DM retry, power −9…14 dBm picked per packet
  (or locked in the app for range tests). Packets now start with `A2`: **all nodes
  need this firmware**, and the app must be 0.3. Passes `python3 tests/mesh/test_mesh.py`
  (real firmware code, pretend radio). **Not tested on real nodes yet.**
- **Android app** in `app/` (Kotlin/Compose); APK built by GitHub Actions.
  **Works on the real nodes** (student, 2026-12-14). Not confirmed separately
  yet: read receipts, notifications, the iPhone page.
- **Range test 1** (2026-12-16): ~500 m in Ayrancı at chip 22 dBm (over the
  legal limit), mobile node inside a car. Repeat outside the car at ≤14 dBm.
- **Case** in `case/`: printed and fits, a little thick; the spare depth is for
  the battery.
- **Nodes built:** 2 of 3. A GND pad ripped off on one node (probably E22
  pad 11). Advice given: use **pad 12**; not confirmed that it's done. One 0.96" OLED broke; the base uses the 1.3" screen instead.
- **Meshtastic benchmark** in `tools/meshtastic/`: built by GitHub Actions, never
  built or flashed locally. Check the Actions run before relying on it.
- **School proposal** (drafted 2026-12-18) promises: relaying with at most
  **3 hops**, range tests at different heights and obstacles, a 3-node mesh test
  (delivery rate, delay), current/battery-life measurements, a Meshtastic
  comparison. Keep the firmware and tests in line with it.
- Next: flash both nodes and check them, build node 3, test A→B→C for real
  (**M4**), and finish the **M2** range test at legal power.

## Build / flash (student's machine)
```
cd ~/AfetNet/firmware && git pull
pio run -e node -t upload && pio device monitor
```
- If upload fails: hold BOOT, tap RESET, release BOOT, upload, then RESET.
- USB-C on this board is the **ESP32-S3 native USB** (port drops on reset;
  `/dev/ttyACM*`). So `-DARDUINO_USB_CDC_ON_BOOT=1` (verified by testing).
- Arch: `platformio-core`, `platformio-core-udev`, user in group `uucp`.
- `monitor_filters = send_on_enter`, `monitor_echo = yes` for typing messages.

## Hardware (verified facts)
**Board:** Waveshare ESP32-S3-DEV-KIT-NXRX (ESP32-S3-WROOM-1). PlatformIO board
`esp32-s3-devkitc-1`, `board_upload.flash_size = 4MB` (safe for any variant).
Avoid: IO19/20 (USB), IO35–37 (octal PSRAM), IO38 (RGB LED, used via
`neopixelWrite`), IO0/3/45/46 (strapping), IO43/44.

**Radio:** EBYTE **E22-900M30S** (SX1262, SPI, PA+LNA, up to 30 dBm).
- VCC 2.5–5.5 V (typ 5 V), from the board's **5V pin**. Never 3V3 (TX ~650 mA).
- Logic 3.3 V. **TCXO 1.8 V** → `radio.begin(..., tcxoVoltage = 1.8)`.
- RF switch: `radio.setRfSwitchPins(RXEN, TXEN)` (called before `begin`).
- **TX power:** chip setting + ~8–10 dB PA gain. Picked automatically per packet.
  Legal limit (869.40–869.65 MHz, 500 mW ERP, 5 dBi antenna) ≈ 24 dBm out →
  **never set the chip above ~14 dBm** (`TX_POWER_MAX`). Duty cycle 10 % in that sub-band.
- No LEDs on the module (normal).

**Wiring (all on the board row with the 5V pin):**

| Board | E22 pad | Signal |
|---|---|---|
| 5V | 9 + 10 (bridged) | VCC |
| GND | 11 (or 12, same ground) | GND |
| IO10 | 19 | NSS |
| IO11 | 17 | MOSI |
| IO12 | 18 | SCK |
| IO13 | 16 | MISO |
| IO9 | 15 | NRST |
| IO8 | 14 | BUSY |
| IO18 | 13 | DIO1 |
| IO17 | 7 | TXEN |
| IO16 | 6 | RXEN |
| IO4 / IO5 | – | OLED SDA / SCL (SSD1306 128×64 I2C, 3V3) |

470 µF (stripe/minus on pad 11) + 100 nF across pads 10/11.
E22 pad positions (EBYTE drawing): front, shield up, IPEX bottom-right: top edge
L→R 11,10,9,8,7,6,5,4 | 3,2,1; bottom edge 12–19 | 20,21,22. Back side is the
left-right mirror. Images: `docs/pinning_guide.png`, `docs/e22_back_labeled.png`,
`docs/wiring.png`, `docs/e22_pads_ebyte.png`.

**Radio settings** (`config.h`): 869.525 MHz, BW 125 kHz, SF9, CR 4/7,
sync word 0x12, preamble 8.

## Power plan (parts list in `docs/bom.md`, Ostim pickup: Robo90 + Pil Mağazası)
- **All nodes:** EVE INR18650-33V 3200 mAh cells + one all-in-one board each
  (USB-C 2 A charging + 5 V boost + protection, Pil Mağazası "Powerbank
  Devresi"). Board 5 V → switch → ESP32 5V pin + E22 VCC. Battery voltage via
  100k/100k divider to an ADC pin. Parallel cells must start at equal voltage.
- **Base station (1):** 4 cells in parallel (8-pin 4-cell holder). Sensors:
  MPU6050, water level, SHT31. No GPS (fixed position, entered once).
- **Portables (2):** 2 cells each, swappable single holders, GPS, SOS button, buzzer.
- Rejected: LiFePO4 (dropped 2026-12-14), solar for now, MQ gas sensors (heater power), flame sensors, spare E22, SX1308/MT3608.
- Currently testing on USB power only.

## Ideas for later (see `docs/roadmap.md`)
Hotspot wake button (battery life), GPS in messages + map, SOS button, base
station sensors, battery % on screen/app (100k/100k divider), solar later.

## Repo
GitHub `alazcelik/AfetNet` (old name `alazdacoder/AfetNet` redirects). Push to `main`.
