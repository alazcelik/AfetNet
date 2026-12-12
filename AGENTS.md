# AGENTS.md: handover for Codex (and any coding agent)

Read this first, then `CLAUDE.md` (project rules, still valid for you) and the
files in `docs/`. This file is the state of the project as of December 2026.

## The project in one paragraph
**AfetNet**: battery-powered boxes that let people text each other after a
disaster when phone networks are down. Boxes talk over **LoRa (868 MHz)** and
relay for each other (mesh). Phones connect to a box's Wi-Fi hotspot and use a
chat web page served by the box (no app install). Student project for
competitions (target: TEKNOFEST, İnsanlık Yararına Teknoloji, Afet Yönetimi).
**Must be the student's own system**: own packet format, own relaying, own web
UI. No Meshtastic/MeshCore/Reticulum firmware. RadioLib is allowed and credited.

## How to work with this student
- They're a high-school-age student, learning. **Explain the why**, small steps,
  readable code over clever code. They must explain everything to judges.
- Casual chat style is fine; be short and concrete. Give shell commands in
  separate code blocks, in the order to run them. They use **Arch Linux**.
- Keep `docs/roadmap.md` and `docs/decisions.md` updated when things change.
- Pin numbers live **only** in `firmware/src/config.h`.
- Never invent hardware facts: check the EBYTE manual / board photos.

## Status
- **M1 done**: two nodes exchanged packets on the desk (RSSI −31…−37 dBm,
  SNR ~11 dB, 147 ms on air at SF9/BW125/CR4-7).
- **Current firmware** (`firmware/src/main.cpp`, env `node`): every node listens
  all the time and sends whatever the user types in the serial monitor
  (`<nodeID>: text`). OLED shows node ID, sent/heard counts, last message,
  RSSI/SNR. RGB LED: blue = sent, green = heard, red blink = radio error.
  **Compiles; the typed-message + OLED version is not yet confirmed on hardware.**
- Nodes built: **2 of 3** (third set not wired yet). OLEDs being added now.
- Next milestones: **M2** range test (OLED shows RSSI while walking) → **M3**
  relaying (own mesh: message IDs, dedup cache, TTL/hop limit, random rebroadcast
  delay) → web chat over Wi-Fi hotspot → box build (M7).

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
- **TX power:** chip setting + ~8–10 dB PA gain. Currently chip 0 dBm.
  Legal limit (869.40–869.65 MHz, 500 mW ERP, 5 dBi antenna) ≈ 24 dBm out →
  **never set the chip above ~14 dBm**. Duty cycle 10 % in that sub-band.
- No LEDs on the module (normal).

**Wiring (all on the board row with the 5V pin):**

| Board | E22 pad | Signal |
|---|---|---|
| 5V | 9 + 10 (bridged) | VCC |
| GND | 11 | GND |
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
- **Base station (1):** Orion IFR32140 LiFePO4 15 Ah (spot-welded tabs) + 1S
  LiFePO4 BMS (keep it: over-discharge/short protection) + TP5000 charger set
  to **3.6 V** (never a TP4056 on LiFePO4) + 6 V solar panel via 1N5819 + fixed
  5 V mini boost (solder-bridge set, **no potentiometer boosts**) for the ESP32;
  E22 straight from the cell. Sensors: MPU6050, water level, SHT31, GPS.
- **Portables (2):** 2× Europlus 18650 in parallel, swappable in holders, all-in-one
  charger+5 V boost board, GPS, SOS button, buzzer.
- Rejected: MQ gas sensors (heater power), flame sensors, spare E22, SX1308/MT3608.
- Currently testing on USB power only.

## Ideas for later (see `docs/roadmap.md`)
Hotspot wake button (battery life), GPS in messages + map, SOS button, base
station sensors, battery % on screen/web page (LiFePO4 voltage is flat → show
full/OK/low), solar.

## Repo
GitHub `alazcelik/AfetNet` (old name `alazdacoder/AfetNet` redirects). Push to `main`.
