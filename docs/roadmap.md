# Roadmap

Each milestone should work and be understood before starting the next.

| # | Milestone | Done when | Status |
|---|---|---|---|
| M0 | Parts and tools | 3 boards, 3 radios, antennas, wires, soldering kit in hand | In progress; shopping list in `bom.md` |
| M1 | Radio hello test | One node sends "hello N" every few seconds; another prints it with signal strength (RSSI/SNR) | Code written for S2 Mini + SX1278 (433 MHz), untested; needs port to S3 Mini + E22-900M30S (868 MHz) |
| M2 | Range test | Note how far M1 works indoors and outdoors with the stock antenna | — |
| M3 | Packet format | Messages use the header from `protocol.md`; bad/foreign packets are ignored | — |
| M4 | Relaying | Node A reaches node C only through node B (test by moving A and C apart) | — |
| M5 | Web chat | Each box runs a hotspot and a chat page; phone-to-phone messages over LoRa | — |
| M6 | Reliability | Acknowledgements, retries, duplicate handling under load | — |
| M7 | Box build | 18650 power, battery level on the page, enclosure | — |
| M8 | Extras | Encryption, sensor data, Android wrapper app | — |
| M9 | Competition prep | Demo script, poster/slides, measured results | — |
