# CLAUDE.md

Context for Claude Code working in this repo. Read this before making changes.

## What this project is

**AfetNet** (*afet* = disaster in Turkish): a small battery-powered box that
lets people send text messages when phone and internet networks are down after
a natural or human-made disaster. Boxes talk to each other over LoRa radio and
relay messages for one another (a mesh), so a message can reach a box that is
out of direct range.

People use it from their phone: the AfetNet Android app connects to the box
over Bluetooth, and any other phone (iPhones) joins the box's Wi-Fi hotspot
and uses the chat page it serves.

This is a student project that will be entered in competitions. It must be the
student's **own system**: own packet format, own relaying logic, own web
interface. Do not swap in Meshtastic, MeshCore, Reticulum or other ready-made
mesh firmware. (The *hardware* is chosen so it could also run Meshtastic, for
comparison tests, but AfetNet's firmware is our own.) Low-level open-source
libraries (e.g. RadioLib for the radio chip) are fine and must be credited in
`README.md`.

## How to help in this repo

- **Teach, don't just hand over code.** The student has to explain every part to
  judges. Work in small steps, explain the reasoning behind each design choice,
  and prefer code the student can read over clever code.
- **Keep the roadmap honest.** Update `docs/roadmap.md` when a milestone is done
  or a decision changes. Record design decisions in `docs/decisions.md` with the
  reason.
- **Reply in English**, short and casual, even if a message comes in Turkish.
  School and competition documents themselves are written in Turkish.
- **Give commands for the right computer.** The student uses Arch Linux and
  Windows. Windows `cmd` has no `~`: use `cd /d %USERPROFILE%\AfetNet2`
  (`AfetNet` there is an old copy).
- **Check competition rules on AI help** before large AI-written changes; some
  competitions restrict it.
- **Budget matters.** Hardware budget is about 5,000 TL for 3 nodes (stretched
  to ~5,300 for the full-size board); the remaining parts come from Robo90 (`docs/bom.md`).
  Prefer good value: spend where it improves range, battery life or
  robustness, save everywhere else.

## Hardware (proof of concept: 3 nodes)

| Part | Notes |
|---|---|
| Waveshare ESP32-S3-WROOM-1 board | Dual core, Wi-Fi + BLE 5.0, USB-C, 4 MB flash + 8 MB PSRAM. Meshtastic-capable (ESP32-S2 is not). |
| EBYTE E22-900M30S (SX1262, 868 MHz, SPI) | PA + LNA, up to 30 dBm: firmware must cap power. Edge pads soldered with help. Needs TXEN/RXEN, BUSY, DIO1. |
| 2 dBi PCB antenna (IPEX) | Plugs into the E22, sticks on the case's fin. Antenna gain counts toward the power limit. An SMA port can come later. |
| OLED (I2C) | 0.96" SSD1306 on portables, Waveshare 1.3" SH1106 on the base station. |
| Power | USB for testing; later parallel 18650s (4 in the base, 2 per portable) + one all-in-one board per node (USB-C charge, 5 V boost, protection) → board 5V pin and E22 VCC. |

Shopping list and prices: `docs/bom.md`. Wiring and pin choices:
`docs/hardware.md`. Pin numbers live in `firmware/src/config.h` only; never hard-code them elsewhere.

Safety rules that matter for the hardware:
- Never power or transmit from the radio without its antenna attached.
- Power the E22 from 5 V / battery, never from the board's 3V3 pin.
- Stay inside the 868 MHz SRD band, its power limit and duty cycle (see
  `docs/hardware.md`). The E22 can exceed the limit; cap TX power in firmware.

## Firmware

- PlatformIO project in `firmware/`, Arduino framework, board
  `esp32-s3-devkitc-1` (4 MB flash setting, `huge_app.csv` partitions) with the
  E22-900M30S (SX1262) at 869.525 MHz, fixed SF9/125 kHz. USB-C is the
  ESP32-S3's native USB, so `ARDUINO_USB_CDC_ON_BOOT=1`. E22 needs
  `tcxoVoltage = 1.8` and `setRfSwitchPins(RXEN, TXEN)` before `begin()`.
- Files: `main.cpp` (radio, OLED, loop), `mesh.h` (envelope, relaying, automatic
  power, 10 % rule), `node.h` (chat, receipts, history, phone commands), `ble.h` (Bluetooth to the app), `web.h` + `page.h` (Wi-Fi page).
- Envs: `node` (0.96" SSD1306) and `base` (1.3" SH1106). Build: `cd firmware && pio run`
- Flash: `pio run -e node -t upload` (if upload fails: hold **BOOT**, tap
  **RESET**, release **BOOT**, then upload again)
- Serial monitor: `pio device monitor`
- Mesh test without hardware: `python3 tests/mesh/test_mesh.py` (needs `g++`).
  Run it after every change to `mesh.h` or `node.h`.
- Libraries: RadioLib, U8g2, NimBLE-Arduino.

## Android app

- `app/`: Kotlin + Jetpack Compose, Gradle (`cd app && ./gradlew assembleDebug`).
  GitHub Actions builds the APK (`.github/workflows/build.yml`).
- Talks the same text lines as the Wi-Fi page (`docs/protocol.md`).

## Project layout

```
CLAUDE.md            this file
README.md            project overview for humans and judges
docs/
  bom.md             what is left to buy: prices, shop, battery wiring
  hardware.md        parts, wiring, pins, radio settings
  protocol.md        packet format, relaying, automatic power
  roadmap.md         milestones and status
  decisions.md       design decisions and why
firmware/            ESP32 code (PlatformIO)
app/                 Android app (Bluetooth to the node)
case/                3D-printable case (OpenSCAD + STL)
tests/mesh/          runs the real mesh code in a pretend radio world
tools/meshtastic/    Meshtastic board file, for range comparisons only
```

## Current status

M1 done. The Android app works on the real nodes. First range test: ~500 m in
the city, from inside a car. The first case is printed and fits. Relaying and
automatic power (M4) are built and pass the simulation, but are not tested on
real nodes yet. Details: `AGENTS.md`, `docs/roadmap.md`.
