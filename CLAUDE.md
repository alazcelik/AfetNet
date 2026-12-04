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
- **Budget matters.** Hardware budget is under 5,000 TL for 3 nodes, bought in
  one Robocombo order (`docs/bom.md`).
  Prefer good value: spend where it improves range, battery life or
  robustness, save everywhere else.

## Hardware (proof of concept: 3 nodes)

| Part | Notes |
|---|---|
| ESP32-S3 Mini (ESP32-S3FH4R2) | Dual core, Wi-Fi + BLE 5.0, native USB-C, 4 MB flash. Meshtastic-capable (ESP32-S2 is not). |
| EBYTE E22-900M30S (SX1262, 868 MHz, SPI) | PA + LNA, up to 30 dBm: firmware must cap power. Edge pads soldered with help. Needs TXEN/RXEN, BUSY, DIO1. |
| EBYTE TX915-FPC 2 dBi antenna | IPEX plug-in. |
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

- PlatformIO project in `firmware/`, Arduino framework. M1 code is still for
  `lolin_s2_mini` + SX1278 at 433 MHz; it must be ported to ESP32-S3 Mini +
  SX1262 (E22-900M30S) at 868 MHz before M1 testing.
- Build environments: `sender` and `receiver` (M1 test roles, set by build
  flags in `platformio.ini`). Build both: `cd firmware && pio run`
- Flash: `pio run -e sender -t upload` (if upload fails: hold the board's **0**
  button, tap **RST**, release **0**, then upload again)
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
