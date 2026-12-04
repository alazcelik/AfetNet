# Android app (later, milestone M8)

Plan: a thin Android wrapper (WebView) around the box's chat page, so judges
see an app while every phone can still use the plain web page.

Notes for when this starts:
- The box serves plain HTTP, which Android blocks in apps by default; allow it
  for the box's address with a network security config.
- Phones warn that the box's Wi-Fi has no internet; users must choose to stay
  connected.
- iOS needs a Mac and a paid developer account; skip it for the proof of
  concept and let iPhones use the browser.
