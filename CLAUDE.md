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
mesh firmware. Low-level open-source libraries (e.g. RadioLib for the radio
chip) are fine and must be credited in `README.md`.

## How to help in this repo

- **Teach, don't just hand over code.** The student has to explain every part to
  judges. Work in small steps, explain the reasoning behind each design choice,
  and prefer code the student can read over clever code.
- **Keep the roadmap honest.** Update `docs/roadmap.md` when a milestone is done
  or a decision changes. Record design decisions in `docs/decisions.md` with the
  reason.
- **Check competition rules on AI help** before large AI-written changes; some
  competitions restrict it.
- **Budget matters.** Hardware budget is 5,000 TL for 3 nodes, all bought from
  Robocombo (`docs/bom.md`).
  Prefer good value: spend where it improves range, battery life or
  robustness, save everywhere else.

## Hardware (proof of concept: 3 nodes)

| Part | Notes |
|---|---|
| ESP32-S3 Mini (ESP32-S3FH4R2) | Dual core, Wi-Fi + BLE 5.0, native USB-C. Replaces the S2 Mini; firmware port pending. |
| SX1278 LoRa module (Ra-01, 433 MHz) | Older chip than SX1262; 3.3 V only; 2 mm edge pads need soldering. No antenna included. |
| 17.3 cm quarter-wave wire antenna | Soldered to the Ra-01 ANT pad, straight and vertical, out of the box. |
| 0.96" OLED (SSD1306, I2C) | Status, RSSI in range tests, battery level. |
| Power | USB power bank for testing; later 18650 (Aspilsan 2800 mAh) + protected TP4056 + 3 W solar panel → board 5V pin, no boost board (see `docs/bom.md`). |

Shopping list and prices: `docs/bom.md`. Wiring and pin choices: `docs/hardware.md`. Pin numbers live in
`firmware/src/config.h` only; never hard-code them elsewhere.

Safety rules that matter for the hardware:
- Never power or transmit from an SX1278 without its antenna attached.
- The SX1278 takes 3.3 V only, never 5 V.
- Stay inside the 433 MHz licence-free band and its power limit (see
  `docs/hardware.md`).

## Firmware

- PlatformIO project in `firmware/`, Arduino framework, board `lolin_s2_mini`
  (M1 code). Must be ported to the ESP32-S3 Mini before M1 testing.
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
