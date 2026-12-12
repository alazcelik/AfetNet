# AfetNet

*Afet* is Turkish for "disaster": AfetNet is a disaster network.

A low-cost, battery-powered box that keeps people able to send text messages
when phone and internet networks are down after an earthquake, flood or other
disaster.

- Boxes talk to each other over **LoRa** radio (long range, low power).
- Planned mesh support will let each box relay messages it hears, so messages travel beyond the range of a
  single box (a mesh network).
- People connect with any phone through the box's **Wi-Fi hotspot** and a chat
  page. No app or internet needed.

## Status

Two-node chat prototype, awaiting hardware verification. See [docs/roadmap.md](docs/roadmap.md).

## Hardware

Waveshare ESP32-S3 board + EBYTE E22-900M30S (SX1262) LoRa module (868 MHz) per node. Shopping list with
Türkiye prices: [docs/bom.md](docs/bom.md). Wiring and radio settings:
[docs/hardware.md](docs/hardware.md).

## How it works

Planned for three nodes, messages will be flooded through the network with duplicate detection and a hop
limit. Draft design: [docs/protocol.md](docs/protocol.md).

## Building the firmware

Requires [PlatformIO](https://platformio.org/) (VS Code extension or CLI).

```bash
cd firmware
pio run                 # build
pio run -t upload       # flash the board connected over USB
pio device monitor      # watch serial output
```

### Two-node chat test

Attach both antennas before powering the radios. Upload the same `node`
firmware to each board separately. The web page is built in.

1. Join **AfetNet-XXXX** on a phone and the other hotspot on a computer.
   XXXX is the OLED node ID. Choose to stay connected without internet.
2. Open **http://192.168.4.1/** on each device and enter a nickname.
3. Send a short Mesh message. Check the other device after a few seconds.
   Use **+ Node** with the other four-character ID for its shared inbox.
   **+ Group** creates a public named channel. Incoming conversations appear
   automatically. **Local** stays on one board. Test it with two browsers on
   the same hotspot.
4. Reload to check browser history. Restart a board and use a fresh browser
   to verify flash storage. Each board keeps the last 16 messages across all
   rooms. Browsers merge these into up to 200 per node on reconnect.
   A RAM label means flash storage failed. Older missing messages cannot be
   recovered from peers.

Use test data only. Anyone nearby can join, impersonate nicknames and read
history. Radio traffic is plaintext. A directed message filters by destination
node, with no secrecy or delivery confirmation. No relays or automatic retries.
Keep messages under 141 UTF-8 bytes. Wait for the radio cooldown before
sending again. The serial monitor still sends independent range-test text.

If an upload fails, hold the board's **0** button, tap **RST**, release **0**,
and upload again.

## Credits

- [RadioLib](https://github.com/jgromes/RadioLib) by Jan Gromeš: SX1262 radio
  driver (MIT licence).
- Arduino core for ESP32 by Espressif.
