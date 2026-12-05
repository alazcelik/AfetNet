# AfetNet

*Afet* is Turkish for "disaster": AfetNet is a disaster network.

A low-cost, battery-powered box that keeps people able to send text messages
when phone and internet networks are down after an earthquake, flood or other
disaster.

- Boxes talk to each other over **LoRa** radio (long range, low power).
- Each box **relays** messages it hears, so messages travel beyond the range of a
  single box (a mesh network).
- People connect with any phone through the box's **Wi-Fi hotspot** and a chat
  page. No app or internet needed.

## Status

Proof of concept with 3 nodes. See [docs/roadmap.md](docs/roadmap.md).

## Hardware

Waveshare ESP32-S3 board + EBYTE E22-900M30S (SX1262) LoRa module (868 MHz) per node. Shopping list with
Türkiye prices: [docs/bom.md](docs/bom.md). Wiring and radio settings:
[docs/hardware.md](docs/hardware.md).

## How it works

Messages are flooded through the network with duplicate detection and a hop
limit. Draft design: [docs/protocol.md](docs/protocol.md).

## Building the firmware

Requires [PlatformIO](https://platformio.org/) (VS Code extension or CLI).

```bash
cd firmware
pio run                 # build
pio run -t upload       # flash the board connected over USB
pio device monitor      # watch serial output
```

For the M1 radio test, flash one board as a sender and one as a receiver:

```bash
pio run -e sender -t upload     # board 1
pio run -e receiver -t upload   # board 2, then open the monitor
```

If an upload fails, hold the board's **0** button, tap **RST**, release **0**,
and upload again.

## Credits

- [RadioLib](https://github.com/jgromes/RadioLib) by Jan Gromeš: SX1262 radio
  driver (MIT licence).
- Arduino core for ESP32 by Espressif.
