# 🐍 Neon Snake

A tiny neon-styled arcade **snake** game for Android, written in plain Java and drawn entirely on a `Canvas` — no game engine, no third-party dependencies, ~700 lines of code.

* Swipe in four directions (or use the on-screen D-pad) to steer
* Eat the glowing orbs to grow; every bite makes the snake faster
* Best score is saved on the device
* Pause button in the top-right corner
* Fully offline, no permissions, no ads, no tracking
* `minSdk 26` (Android 8.0), `targetSdk 34`, Java 17

## 📦 Download

The installable APK is published as a GitHub Release:

🔗 [Releases page](https://github.com/lndtrkn-rgb/neon-snake-android/releases)

Download `app-release.apk` and open it on your phone (Android 8.0+). If your phone warns you, allow
*"Install unknown apps"* for the browser / file manager you used.

No release yet? Build it yourself in under a minute — see [Build it yourself](#-build-it-yourself).

## 🎮 How to play

| Action | Control |
|---|---|
| Move | Swipe anywhere on the screen |
| Move | Tap the arrow pad at the bottom |
| Pause / resume | Tap the ⏸ button in the top-right corner |
| Restart | Tap the screen after *Game over* |

## 📠 Build it yourself

### Option A — one command, no Gradle (only JDK + Android SDK)

```bash
export ANDROID_SDK_ROOT=/path/to/Android/sdk
bash build.sh
# -> build/app-release.apk
```

`build.sh` drives `aapt2`, `javac`, `d8`, `zipalign` and `apksigner` straight from the SDK,
compiles the Java sources and produces a **signed** release APK (~21 KB).

### Option B — Android Studio / Gradle

1. `git clone https://github.com/lndtrkn-rgb/neon-snake-android.git`
2. Open the folder in **Android Studio** (it brings its own Gradle).
3. *Build → Build Bundle(s) / APK(s) → Build APK(s)*.

Gradle setup: `settings.gradle`, `build.gradle`, `app/build.gradle`
(AGP 8.5.2, Gradle 8.7, `compileSdk 34`, `minSdk 26`, Java 17).

## 📦 Publish a release

```bash
bash build.sh                     # -> build/app-release.apk
gh release create "v$(cat VERSION)" build/app-release.apk \
  --title "Neon Snake $(cat VERSION)" \
  --notes "Neon Snake $(cat VERSION) - Android 8.0+"
# or simply
bash publish_release.sh
```

### Fully automatic releases (CI)

`ci/neon-snake-release.yml` is a ready-to-use GitHub Actions workflow: it builds the APK on every
push to `main` and attaches it to the `v1.0.0` release. To enable it:

1. move it to `.github/workflows/neon-snake-release.yml`, and
2. make sure the token that pushes it has the `workflow` scope (GitHub refuses workflow files otherwise).

After that every push refreshes the download link automatically.

## 📁 Project layout

```
app/src/main/java/com/lndtrkn/neonsnake/
├── MainActivity.java   # fullscreen activity, lifecycle -> pause/resume
└── GameView.java       # the whole game: grid, snake, food, HUD, touch input
app/src/main/res/       # strings, colors, theme, adaptive launcher icon
build.sh                # standalone APK build script (no Gradle needed)
publish_release.sh      # one-command GitHub Release creation
ci/                     # GitHub Actions workflow (move it to .github/workflows/)
keystore/               # release signing key (base64) so CI signs with the same key
```

## 🗁 License

MIT — see [LICENSE](LICENSE).

> The keystore used to sign the public release build is committed as
> `keystore/neon.keystore.b64` (base64) so CI can reproduce the same signing key.
> It is **not** a secret — replace it with your own key before publishing to any store.
