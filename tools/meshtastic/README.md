# Meshtastic on the AfetNet hardware (comparison only)

This is **not** part of AfetNet. AfetNet's own firmware is in `firmware/`.
This folder lets us flash [Meshtastic](https://meshtastic.org) onto the same
boards so we can compare range on the same route ("AfetNet reached X m,
Meshtastic reached Y m"). Meshtastic is credited as the benchmark.

`afetnet_s3_e22/` is a Meshtastic board file with the same wiring as
`firmware/src/config.h`, so nothing needs rewiring.

| Build | Screen |
|---|---|
| `afetnet-node` | 0.96" SSD1306 |
| `afetnet-base` | 1.3" Waveshare SH1106 (reset on IO6) |

## Get the images

GitHub builds them: **Actions → Meshtastic comparison build → latest run →
Artifacts → `meshtastic-afetnet`**. Unzip it to get
`meshtastic-afetnet-node.factory.bin` and `meshtastic-afetnet-base.factory.bin`.

## Flash Meshtastic (Windows)

```
pip install esptool
python -m esptool --chip esp32s3 --port COM18 erase_flash
python -m esptool --chip esp32s3 --port COM18 write_flash 0x0 meshtastic-afetnet-node.factory.bin
```

Use your node's COM port. If it won't connect: hold BOOT, tap RESET, release
BOOT, then run the command again. Press RESET when it's done.

Erasing wipes AfetNet's saved name and chat history on that node.

## Set it up

1. Install the Meshtastic app and connect over Bluetooth (PIN is on the screen,
   default 123456).
2. **Region: EU_868.** Meshtastic does not transmit until a region is set.
3. **Same settings on both nodes**, or they can't hear each other.

For a fair comparison with AfetNet:

| Setting | AfetNet | Meshtastic |
|---|---|---|
| Frequency | 869.525 MHz | 869.525 MHz (EU_868 default) |
| Radio settings | SF9, 125 kHz | **MediumSlow** (SF10, 250 kHz): same sensitivity, ~-129 dBm |
| Power | chip 14 dBm | TX power **23 dBm** (Meshtastic counts the E22's ~9 dB amplifier) |

Also test Meshtastic's default **LongFast** (SF11, 250 kHz), since that's what
people actually use.

## Back to AfetNet

```
pio run -e node -t erase
pio run -e node -t upload
```

Use `-e base` for the base station.
