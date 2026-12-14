# AfetNet Android app

Native Android app (Kotlin + Jetpack Compose) that connects to an AfetNet node
over **Bluetooth**. The phone keeps its normal Wi-Fi and mobile data; the node
does the LoRa radio part. iPhones (and any phone without the app) use the
node's Wi-Fi page instead, see the main README.

![screens](../docs/app_screens.png)

## Install

Download the APK from GitHub: **Actions** tab → latest "Build" run →
**Artifacts** → `AfetNet-apk`. Unzip, copy `app-debug.apk` to the phone and
open it (allow "install unknown apps" when Android asks). Android 8.0 or newer.

## Use

1. Switch the node on. Open the app and allow Bluetooth (and notifications).
2. Tap the status line under the title ("Not connected · tap to connect") and
   pick **AfetNet-XXXX** (XXXX is on the node's screen). The app reconnects to
   that node by itself next time.
3. **Chats**: Mesh Chat reaches every node in range; **+** makes a `#group` or
   a direct message to a node ID. **Nodes**: Scan asks nearby nodes to answer
   and shows signal quality. **Settings**: transmit power, dark/light mode.
   **Profile**: your name and radio statistics.

One tick = your node sent it. Two blue ticks (direct messages only) = the
other node confirmed it arrived.

## How it works (files in `app/src/main/java/com/afetnet/app/`)

| File | Job |
|---|---|
| `NodeLink.kt` | Bluetooth: find nodes, connect, send and receive text lines |
| `Node.kt` | Turns the node's lines (`M|`, `P|`, `K|`, `A1|`) into what the screens show |
| `LinkService.kt`, `Notify.kt` | Stay connected in the background, message notifications |
| `MainActivity.kt` | Asks for permissions, starts the screens |
| `ui/` | The screens (Compose): chats, chat, nodes, settings, profile |

The Bluetooth protocol is the same text the Wi-Fi page uses: see
`firmware/src/node.h` and `docs/protocol.md`.

## Build it yourself

GitHub builds it on every push (`.github/workflows/build.yml`). Locally you need
JDK 17+ and the Android SDK (Android Studio installs both), then:

```bash
cd app
./gradlew assembleDebug
```

The APK appears in `app/build/outputs/apk/debug/`.
