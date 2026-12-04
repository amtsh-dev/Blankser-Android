# Blankser Android

A small Android WebView browser with the same 8 theme palettes as the desktop
BlankSer app. The APK is built by GitHub Actions so it does not need a local
Android SDK.

## Features

- WebView browser with address bar, back, forward, reload, and Go
- 8 browser-chrome themes: Chrome-like, Firefox-like, Edge-like, Safari-like,
  Arc-like, Brave-like, Zen-like, Midnight
- Theme choice is saved on the device
- The selected theme changes the app chrome, not website content
- Chrome-like user agent, DOM storage, third-party cookies, and media playback

## Download

Grab the latest APK from the
[releases page](https://github.com/amtsh-dev/Blankser-Android/releases/latest)
or from the website: <https://amtsh-dev.github.io/BlankSer/#download>.

## Build

Push to `main` or run the **Build Android APK** workflow manually. The APK is
uploaded as the `Blankser-APK` artifact.

Local build (requires JDK 17 + Android SDK):

```sh
gradle assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`
