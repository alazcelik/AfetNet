# Design decisions

Record each important choice and the reason. Judges will ask "why?".

| Date | Decision | Why | Alternatives considered |
|---|---|---|---|
| 2026-11 | Use LoRa radio | Long range on little power, works without any network infrastructure | Wi-Fi mesh (short range), 2.4 GHz nRF24/Si24R1 modules (short range, blocked by walls, interfere with Wi-Fi) |
| 2026-11 | Own firmware instead of Meshtastic | Competition entry must be our own system | Meshtastic (ready-made, but not ours) |
| 2026-11 | ESP32-S2 Mini + SX1278, 3 nodes | Cheapest setup with enough pins and memory; 3 nodes needed to show relaying | ESP8266 D1 Mini (fewer pins), classic ESP32 (adds Bluetooth we don't need), Heltec V3 (all-in-one but imported, pricier) |
| 2026-11 | Phone access through a Wi-Fi hotspot + web page | No app install needed in an emergency; S2 has Wi-Fi but no Bluetooth | Bluetooth app (needs install, S2 can't) |
| 2026-12 | RadioLib as the radio driver | Well-tested open-source library for the SX1278; our own work is the protocol and interface on top | Writing raw SPI register code (slow, error-prone) |
