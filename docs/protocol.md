# Mesh protocol (draft)

This is a starting design to discuss and change, not a finished spec. Every
choice here should be understood and owned by the team before it's coded.

## Goal

Get a short text message from any box to every other box, even when they are
not in direct radio range, by having boxes repeat (relay) what they hear.

## Approach: managed flooding

1. A box sends a message.
2. Every box that hears it for the **first time** shows it, then re-sends it
   once.
3. A box that hears a message it has **already seen** ignores it. This stops
   messages bouncing around forever.
4. Each message carries a **hop limit**. Every relay lowers it by one; at zero,
   nobody relays it further.
5. Before relaying, a box waits a **random short delay** so neighbours don't all
   transmit at the same moment and collide.

Why flooding first: it needs no routing tables and no knowledge of who is
where, which suits a disaster where boxes are moved around and switched on and
off. Smarter routing can come later if needed.

## Packet format (proposal)

| Field | Size | Meaning |
|---|---|---|
| version | 1 byte | Protocol version, so later changes don't confuse old boxes |
| type | 1 byte | 1 = text, 2 = acknowledgement, 3 = beacon/status, 4 = sensor data |
| hop_limit | 1 byte | Starts at e.g. 3; decremented on each relay |
| sender_id | 4 bytes | Unique box ID (from the chip's factory MAC address) |
| message_id | 2 bytes | Counter per sender; with sender_id it identifies a message |
| payload_len | 1 byte | Length of the payload |
| payload | up to ~200 bytes | Message text (UTF-8, so Turkish characters work) |

The "already seen" check uses the pair (sender_id, message_id). Each box keeps
a small list of recent pairs.

## Open questions to decide

- **Max hops:** 3 is enough for 3 boxes. What about a real deployment?
- **Seen-list size:** how many recent messages to remember, and for how long?
- **Acknowledgements:** should the sender learn that a message arrived? End to
  end, or just "a neighbour heard it"?
- **Encryption:** messages are readable by anyone with a LoRa receiver. Add a
  shared network key (e.g. AES) once the basics work?
- **Message size:** LoRa packets are small. Split long messages, or limit length
  in the chat page?
- **Duty cycle:** with the band's limits, how many messages per minute can the
  network carry? Measure airtime per packet at SF9.
- **Usernames:** how do people name themselves on the chat page?

## What the firmware does now (no relaying yet)

One LoRa packet = one line of UTF-8 text:

| Frame | Meaning |
|---|---|
| `A1\|<src>\|<msgId>\|<room>\|<nick>\|<text>` | chat message. `src` 4-hex node ID, `msgId` 8 random hex, room `*` everyone, `#name` group, `@ABCD` direct message. Nick ≤ 20 bytes, text ≤ 140 bytes, whole frame ≤ 200 |
| `A1W\|<src>\|<nick>` | manual scan: "who is there?" |
| `A1H\|<src>\|<nick>` | scan answer, sent after a random 120–620 ms so answers don't collide |
| `A1K\|<src>\|<msgId>` | delivery confirmation for a direct message, sent 80–160 ms after it arrives |
| `A1R\|<src>\|<msgId>` | read receipt: the person opened the chat. Covers this message and every earlier one, so one packet per chat opening is enough. Sent 100–400 ms after the phone reports it |

Duty cycle: after any packet of airtime t, chat and scan wait 9t (10 %).
Every heard frame updates the node list (ID, name, RSSI, SNR, last seen).

### Phone ↔ node

The Android app (Bluetooth) and the Wi-Fi page use the same text lines.

Phone → node: `STATE`, `SEND|<room>|<text>`, `SCAN`, `NICK|<name>`, `PWR|<dBm>`,
`READ|<msgId>` (the user has seen this DM).

Node → phone: `M|id|nick|txPower|sent|heard|rssi|snr` (status),
`P|id|nick|rssi|snr|secondsAgo` (a heard node), `K|msgId` (DM delivered),
`R|msgId` (DM read, and the ones before it),
`A1|...` (chat message), `OK|...` / `ERR|reason`. `STATE` ends with `OK|STATE`.

Bluetooth: one service (`0a2b71e5-…`), the phone writes lines to RX and gets
lines as notifications on TX; lines end with `\n` and may be split across BLE
packets. Wi-Fi: `GET /state`, `POST /cmd` (body = one command line).
