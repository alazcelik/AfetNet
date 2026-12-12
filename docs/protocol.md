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

## Current two-node test format

Before relaying, radio chat uses one UTF-8 line per packet, for example
`A1|AB12|1234ABCD|@CD34|Ada|Merhaba`. The fields are version, source,
random message ID, destination, nickname and body. Split only the first
five pipes. The source and random ID identify a browser history entry.
Destinations are * for broadcast, @ plus node ID for direct, # plus name
for public groups and ~ for local storage only. Names use at most 20 bytes
each and text uses at most 140. No control characters. Serial test packets
are separate and do not enter browser history.
