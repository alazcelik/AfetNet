# Roadmap

Each milestone should work and be understood before starting the next.

| # | Milestone | Done when | Status |
|---|---|---|---|
| M0 | Parts and tools | 3 boards, 3 radios, antennas, wires, soldering kit in hand | Core parts bought; the rest bought now in one go (`bom.md`) |
| M1 | Radio hello test | One node sends "hello N" every few seconds; another prints it with signal strength (RSSI/SNR) | ✅ Done 2026-12: node 2 received node 1 on the desk (~1 m), RSSI −31 to −37 dBm, SNR ~11 dB, 147 ms on air (SF9/125 kHz, chip 0 dBm) |
| M2 | Range test | Note how far messages get indoors and outdoors, with RSSI/SNR at each point | First test 2026-12-16: **~500 m** in Ayrancı, Ankara (dense, hilly, street level), chip 22 dBm (~1 W, over the legal limit), TBS Crossfire antenna on the sender, 2 dBi PCB antenna on the receiver; one node on a 5th-floor balcony, the other **inside a car** (metal body: roughly 6–15 dB loss). Still to do: repeat with the mobile node outside the car, legal power (lock 14 dBm on both nodes in the app), one node raised high, RSSI/SNR at the edge. Then the same route with Meshtastic on the same boards (`tools/meshtastic/`) as a benchmark |
| M3 | Packet format | Messages use the header from `protocol.md`; bad/foreign packets are ignored | Built 2026-12-28: envelope + frame, version check, bad packets ignored (`protocol.md`). Checked in simulation, not on real nodes yet |
| M4 | Relaying | Node A reaches node C only through node B (test by moving A and C apart) | Built 2026-12-28: relaying (max 3) and automatic power. Checked in simulation (`tests/mesh/`). **Not done until three real nodes show it**; the third node still has to be built |
| M5 | Phone chat | Phones chat through their node: Android app over Bluetooth, other phones through the node's Wi-Fi page | Built 2026-12-14 (Android app + Wi-Fi page, node scan, DM delivery and read ticks). Android app works on the real nodes; iPhone page still to test |
| M6 | Reliability | Acknowledgements, retries, duplicate handling under load | Partly built with M4: DM ACK + one second try, duplicates ignored, 10 % rule. Still to measure on real nodes: delivery rate and delay |
| M7 | Box build | Base station (4×18650 in parallel, sensors) and 2 portable units (2×18650, GPS, SOS button + buzzer); battery level on the page; enclosures. Parts: `bom.md`, orders 1–3 | — |
| M8 | Extras | Encryption, sensor data (see below) | Android app done early, in M5 |
| M9 | Competition prep | Demo script, poster/slides, measured results | — |

## Ideas for later (after the comms work)

Not bought yet; the focus now is M1–M6. Most useful first:

- **Hotspot wake button**: needed for battery life (see `bom.md`).
- **GPS** in messages and a map of boxes (parts in `bom.md`).
- **SOS**: one press sends an emergency message with GPS position; other boxes beep (parts in `bom.md`).
- **Disaster sensors on the base station**: MPU6050 (shaking), water level (flood), SHT31 (heat) (parts in `bom.md`).
- **SHT31 temperature/humidity sensor** (Robocombo, 185 TL): shelter
  conditions. Shares the OLED's I2C pins. Mount near a vent, away from the
  radio and power module heat.
- **Accelerometer** (MPU6050/ADXL345): "strong shaking detected, box OK" status.
  Not an earthquake early-warning system; don't present it as one.
- **Phone charging** from the box's USB-A port: needs more battery (several
  cells in parallel), or it drains the mesh node.
- **Solar panel** for multi-day running.
