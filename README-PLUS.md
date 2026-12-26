# Termux:X11 Plus

Termux:X11 Plus is a Plus-oriented fork of [the original Termux:X11 project](https://github.com/termux/termux-x11). It keeps the upstream X-server workflow and adds an Android-side quick-controls experience.

## What Plus adds

The Plus controls are an optional floating edge panel designed for touch use:

- A draggable edge handle that opens and closes the panel.
- Modifier shortcuts for **Ctrl**, **Alt**, **Shift**, and **Super**.
- Navigation keys including Escape, Tab, Backspace, arrows, Enter, Page Up, and Page Down.
- Shortcuts for the on-screen keyboard, mouse buttons, preferences, and closing the Android activity.
- Touch ripple feedback and animated panel transitions.
- A Nord-inspired dark fallback palette, with Android system accent colors used on Android 12 and later when available.

These controls are an Android app enhancement. They do not replace the X server, the Termux command-line companion, or your desktop environment. The controls now use the official Material Components for Android 1.14.0 Material 3 Expressive theme and widgets. The UI remains under active development and still needs a successful CI build and on-device testing.

## Installation

Like the original project, Termux:X11 Plus requires **both** an Android APK and the Termux companion package.

1. Download the Plus APK from a successful run of the [Plus GitHub Actions workflow](https://github.com/Ya7yaOwnGit/termux-x11-plus/actions/workflows/debug_build.yml).
2. Choose the regular APK for a normal installation. Choose the `sharedUid` APK only if your Termux installation is the GitHub-signed build and the signatures match.
3. Install the companion package in Termux using the upstream graphical repository:

   ```sh
   pkg install x11-repo
   pkg install termux-x11-nightly
   ```

4. Install a desktop environment if needed. XFCE is the upstream README's suggested starting point:

   ```sh
   pkg install xfce
   ```

The companion package remains separate from the Plus Android APK. Installing only the APK is not a complete setup.

## Starting a desktop

Follow the upstream [Running Graphical Applications](README.md#running-graphical-applications) instructions. For an XFCE session, the common command is:

```sh
termux-x11 :1 -xstartup "dbus-launch --exit-with-session xfce4-session"
```

If `dbus-launch` does not work in your environment:

```sh
termux-x11 :1 -xstartup "xfce4-session"
```

You can replace `xfce4-session` with the startup command for your chosen desktop environment or application.

## PRoot and containers

When using `proot` or `proot-distro`, follow the upstream [PRoot instructions](README.md#using-with-proot-environment). In particular, start the container with `--shared-tmp`, then set `DISPLAY=:1` inside it.

## Compatibility

- **Android runtime:** Android 7.0 (API 24) or later, matching the project's minimum SDK.
- **Build SDK:** Android SDK 36.1 is used to compile the Material 3 Expressive components. This does not raise the minimum Android version or require Android 16 on the device.
- **Termux companion:** Required, installed separately through the Termux graphical repository.
- **Shared UID:** Requires a compatible GitHub-signed Termux installation. Do not select the shared-UID APK for F-Droid or Google Play Termux.
- **Android 10:** Supported by the app's minimum SDK. Android 12+ system accent integration is optional; older Android versions use the Nord fallback palette.

## Upstream documentation

The root [README.md](README.md) follows the original Termux:X11 README and remains the reference for:

- installing the Android app and companion package;
- launching graphical applications and multiple displays;
- PRoot and chroot usage;
- logs, notifications, preferences, keyboard behavior, and touch gestures;
- DPI and scaling troubleshooting;
- third-party app integration.

For X-server behavior and troubleshooting, prefer the upstream [Termux:X11 repository](https://github.com/termux/termux-x11).

## License

This fork is distributed under the GNU General Public License v3.0, in keeping with the upstream project. See [LICENSE](LICENSE) for the repository's license text.
