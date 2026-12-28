# AfetNet

*Afet* is Turkish for "disaster": AfetNet is a disaster network.

A low-cost, battery-powered box that keeps people able to send text messages
when phone and internet networks are down after an earthquake, flood or other
disaster.

- Boxes talk to each other over **LoRa** radio (long range, low power).
- Each box **relays** messages it hears (up to 3 times), so messages travel
  beyond the range of a single box (a mesh network).
- Boxes pick their **transmit power** themselves: quiet when close, louder when
  far, never over the legal limit. How it works: [docs/protocol.md](docs/protocol.md).
- **Android**: the AfetNet app connects to the box over **Bluetooth**
  (Telegram-style chat, notifications). See [app/README.md](app/README.md).
- **iPhone / any phone**: join the box's **Wi-Fi hotspot**; a chat page opens.
  No app or internet needed.

![app screens](docs/app_screens.png)

## Status

Two nodes talk over LoRa and people chat through them with the Android app. A
first range test reached about 500 m in a dense part of the city. Relaying
and automatic power are built and pass a simulation (`tests/mesh/`), but are not
tested on three real nodes yet. See [docs/roadmap.md](docs/roadmap.md).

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

Both environments: `node` (0.96" OLED) and `base` (1.3" OLED), e.g.
`pio run -e node -t upload`.

### Chat test with two nodes

Attach both antennas before powering the radios. Upload the same firmware to
each board.

- **Android:** install the app ([app/README.md](app/README.md)), tap the status
  line, pick **AfetNet-XXXX** (XXXX = ID on the OLED).
- **iPhone / laptop:** join the Wi-Fi **AfetNet-XXXX**, stay connected without
  internet; the page opens by itself, or go to **http://192.168.4.1/**.
- The serial monitor still works: type a line to send it to Mesh Chat.

Use test data only: messages are not encrypted and the hotspot is open. Each
node keeps its last 24 messages across restarts. Wait for the radio cooldown
(10 % duty cycle) between messages.

If an upload fails, hold **BOOT**, tap **RESET**, release **BOOT**, and upload again.

## Credits

- [RadioLib](https://github.com/jgromes/RadioLib) by Jan Gromeš: SX1262 radio
  driver (MIT licence).
- [NimBLE-Arduino](https://github.com/h2zero/NimBLE-Arduino) by h2zero:
  Bluetooth LE stack (Apache 2.0).
- [U8g2](https://github.com/olikraus/u8g2) by olikraus: OLED driver (BSD).
- Arduino core for ESP32 by Espressif.
- Android app: Jetpack Compose and AndroidX by Google (Apache 2.0).
