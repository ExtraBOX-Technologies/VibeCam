# VibeCam

![VibeCam: It's a vibe.](branding/vibecam-social-preview.png)

**It's a vibe.** A polished, open-source camera app for Android, built on GrapheneOS Camera.

<img src="screenshots/zoom-dial.png" alt="VibeCam with the zoom dial open at 1.2x over the camera preview" width="300">

VibeCam keeps the privacy-first foundation of the GrapheneOS camera and adds the feel of a flagship phone camera, starting with an iPhone-style zoom dial that adapts to your phone's lenses.

- **Zoom dial:** swipe or long-press the lens shortcuts to open a dial, with a stop where each lens takes over.
- **Adapts to your phone:** reads the lenses your camera reports instead of assuming a model, and tells you when that data does not add up.
- **Send nearby:** one tap sends your latest photo or video to a nearby device over [LocalSend](https://localsend.org), through [Vibe Photos](https://github.com/ExtraBOX-Technologies/VibePhotos). VibeCam offers to install it if it's missing.
- **No network access:** the app does not request the internet permission, so there are no ads, no tracking and nothing leaves your phone unless you share it with another app.
- **Your choice:** the dial is a setting. Turn it off in More Settings to get the original zoom slider back.

VibeCam has only been tested on a Pixel 10 Pro running GrapheneOS (a "Ghost Phone"). Efforts have been made to have it adapt to any Android phone, but your mileage may vary on other devices. Support for phones that expose each rear lens as a separate camera is experimental and untested on real hardware.

## Why VibeCam exists

VibeCam is the first of a planned set of "Vibe" apps: public proofs of concept, built largely with AI assistance, for features I want to see in GrapheneOS.

GrapheneOS is a vital project and I want to see it grow. Its apps are improving, but some everyday things, like zooming while taking photos and videos, still felt painful to me. VibeCam is where I try fixes for those in the open and get them tested by real people. Each feature is intended to be proposed to [GrapheneOS Camera](https://github.com/GrapheneOS/Camera) as a pull request; whether it is accepted is up to the GrapheneOS project. If a feature is taken upstream, that is the best outcome, even if it makes VibeCam unnecessary.

Please report problems with VibeCam's features here, not to GrapheneOS. If you value their work, consider [supporting GrapheneOS](https://grapheneos.org/donate).

## Install

Install VibeCam with [Obtainium](https://wiki.obtainium.imranr.dev/): tap Add App, paste `https://github.com/ExtraBOX-Technologies/VibeCam`, then install. Obtainium keeps the app up to date from this repository's [releases](https://github.com/ExtraBOX-Technologies/VibeCam/releases), and VibeCam installs next to the stock camera rather than replacing it.

Releases are signed with this certificate (SHA-256), which you can check with [AppVerifier](https://github.com/soupslurpr/AppVerifier):

```
2F:B4:E0:8B:6F:46:83:2F:10:B5:3A:2E:33:A7:C9:DE:E8:F6:AC:FB:F8:96:25:9E:55:95:34:44:9B:4C:8C:02
```

## Keep Android open

Your ownership of your own device is under threat. Google is actively working to remove your right to install the apps you choose, so you may be blocked from side-loading at some point, that is, from installing apps like this one outside their app store.

VibeCam only exists because Android still lets you install software that did not come from Google. To learn what is changing and what you can do about it, visit [keepandroidopen.org](https://keepandroidopen.org/).

## Build from source

You need JDK 17 and the Android SDK. Then:

```bash
./gradlew :app:assembleDebug
```

The debug build installs as `tech.extrabox.vibecam.dev`, beside any other camera app.

## Credits and licence

VibeCam is an independent fork of [GrapheneOS Camera](https://github.com/GrapheneOS/Camera) and is not affiliated with or endorsed by the GrapheneOS project. All credit for the camera underneath goes to its authors.

The source code is under the MIT licence in `LICENSE`. The VibeCam name and icon are not covered by it; see `branding/README.md`.
