# Roadmap

Each milestone should work and be understood before starting the next.

| # | Milestone | Done when | Status |
|---|---|---|---|
| M0 | Parts and tools | 3 boards, 3 radios, antennas, wires, soldering kit in hand | In progress; shopping list in `bom.md` |
| M1 | Radio hello test | One node sends "hello N" every few seconds; another prints it with signal strength (RSSI/SNR) | Code written for S2 Mini + SX1278 (433 MHz), untested; needs port to ESP32-S3 + E22-900M30S (868 MHz) |
| M2 | Range test | Note how far M1 works indoors and outdoors with the 5 dBi antenna | — |
| M3 | Packet format | Messages use the header from `protocol.md`; bad/foreign packets are ignored | — |
| M4 | Relaying | Node A reaches node C only through node B (test by moving A and C apart) | — |
| M5 | Web chat | Each box runs a hotspot and a chat page; phone-to-phone messages over LoRa | — |
| M6 | Reliability | Acknowledgements, retries, duplicate handling under load | — |
| M7 | Box build | Base station (4×18650 + solar, sensors) and 2 portable units (2×18650, GPS, SOS button + buzzer); battery level on the page; enclosures. Parts: `bom.md` order 3 | — |
| M8 | Extras | Encryption, sensor data (see below), Android wrapper app | — |
| M9 | Competition prep | Demo script, poster/slides, measured results | — |

## Ideas for later (after the comms work)

Not bought yet; the focus now is M1–M6. Most useful first:

- **Hotspot wake button**: needed for battery life (see `bom.md`, order 3).
- **GPS** in messages and a map of boxes (parts in order 3).
- **SOS**: one press sends an emergency message with GPS position; other boxes beep (parts in order 3).
- **Disaster sensors on the base station**: MPU6050 (shaking), water level (flood), SHT30 (heat) (parts in order 3).
- **SHT31 temperature/humidity sensor** (Robocombo, 185 TL): shelter
  conditions. Shares the OLED's I2C pins. Mount near a vent, away from the
  radio and power module heat.
- **Accelerometer** (MPU6050/ADXL345): "strong shaking detected, box OK" status.
  Not an earthquake early-warning system; don't present it as one.
- **Phone charging** from the box's USB-A port: needs more battery (several
  cells in parallel), or it drains the mesh node.
- **Solar panel** for multi-day running.
