# CLAUDE.md

Context for Claude Code working in this repo. Read this before making changes.

## What this project is

**AfetNet** (*afet* = disaster in Turkish): a small battery-powered box that
lets people send text messages when phone and internet networks are down after
a natural or human-made disaster. Boxes talk to each other over LoRa radio and
relay messages for one another (a mesh), so a message can reach a box that is
out of direct range.

People use it from their phone with no app install: each box runs its own Wi-Fi
hotspot and serves a chat web page. An optional Android app can wrap that same
page later.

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
- **Check competition rules on AI help** before large AI-written changes; some
  competitions restrict it.
- **Budget matters.** Hardware budget is about 5,000 TL for 3 nodes (stretched
  to ~5,300 for the full-size board); Robocombo + Robotistan (`docs/bom.md`).
  Prefer good value: spend where it improves range, battery life or
  robustness, save everywhere else.

## Hardware (proof of concept: 3 nodes)

| Part | Notes |
|---|---|
| Waveshare ESP32-S3-WROOM-1 board | Dual core, Wi-Fi + BLE 5.0, USB-C, 4 MB flash + 8 MB PSRAM. Meshtastic-capable (ESP32-S2 is not). |
| EBYTE E22-900M30S (SX1262, 868 MHz, SPI) | PA + LNA, up to 30 dBm: firmware must cap power. Edge pads soldered with help. Needs TXEN/RXEN, BUSY, DIO1. |
| SMA-K → IPX cable + 868 MHz 5 dBi SMA antenna | SMA port on the box for external antennas. Antenna gain counts toward the power limit. |
| 0.96" OLED (SSD1306, I2C) | Status, RSSI in range tests, battery level. |
| Power | USB power bank for testing; later 18650 (Aspilsan 2800 mAh) + protected TP4056 → board 5V pin and E22 VCC, no boost board. |

Shopping list and prices: `docs/bom.md`. Wiring and pin choices:
`docs/hardware.md`. Pin numbers live in `firmware/src/config.h` only; never hard-code them elsewhere.

Safety rules that matter for the hardware:
- Never power or transmit from the radio without its antenna attached.
- Power the E22 from 5 V / battery, never from the board's 3V3 pin.
- Stay inside the 868 MHz SRD band, its power limit and duty cycle (see
  `docs/hardware.md`). The E22 can exceed the limit; cap TX power in firmware.

## Firmware

- PlatformIO project in `firmware/`, Arduino framework, board
  `esp32-s3-devkitc-1` (4 MB flash setting) with the E22-900M30S (SX1262) at
  869.525 MHz. USB goes through a CH343 chip (UART0), so
  `ARDUINO_USB_CDC_ON_BOOT=0`. E22 needs `tcxoVoltage = 1.8` and
  `setRfSwitchPins(RXEN, TXEN)`.
- Build environments: `sender` and `receiver` (M1 test roles, set by build
  flags in `platformio.ini`). Build both: `cd firmware && pio run`
- Flash: `pio run -e sender -t upload` (if upload fails: hold **BOOT**, tap
  **RESET**, release **BOOT**, then upload again)
- Serial monitor: `pio device monitor`
- Radio driver: RadioLib (`jgromes/RadioLib`).

## Project layout

```
CLAUDE.md            this file
README.md            project overview for humans and judges
docs/
  bom.md             bill of materials with Türkiye prices and stores
  hardware.md        parts, wiring, pins, radio settings
  protocol.md        packet format and mesh relaying design (draft)
  roadmap.md         milestones and status
  decisions.md       design decisions and why
firmware/            ESP32 code (PlatformIO)
app/                 optional Android wrapper app (later)
```

## Current status

Hardware ordered/being ordered; nothing built yet. Next milestone is
**M1: radio hello test** (`docs/roadmap.md`).
