# SpotifyOverlay

> [!WARNING]
> **This project is 100% vibe coded**
>
> Every line of code, documentation, and implementation was created collaboratively with AI. While the mod has been tested and works as intended, expect occasional bugs or rough edges. If you encounter an issue, please open one! Pull requests are welcome as well.

A Fabric mod for **Minecraft 26.1.2** that displays your currently playing Spotify track directly in-game.

The overlay automatically displays:

- 🎵 Song title
- 👤 Artist
- 💿 Album artwork
- ▶️ Playback progress
- 🔊 Spotify volume (optional HUD)

No Spotify API key, OAuth setup, or Spotify developer account is required.

---

# How it works

SpotifyOverlay communicates with your operating system rather than Spotify itself.

### Windows

On Windows, the mod launches a small helper application (`SpotifyOverlayHelper.exe`) which reads playback information from **Windows System Media Transport Controls (SMTC)**—the same media session used by Windows' built-in media controls.

The helper sends playback information back to the mod, allowing the HUD to update in real time without using Spotify's web API.

### Linux

On Linux, SpotifyOverlay communicates with Spotify through the standard **MPRIS** interface using the `playerctl` utility.

The mod periodically queries Spotify for:

- Current track
- Artist
- Album
- Playback position
- Playback state
- Album artwork
- Volume

No helper executable is required on Linux.

---

# Linux Requirements

SpotifyOverlay requires **playerctl** to be installed.

Install it using your distribution's package manager:

### Arch Linux

```bash
sudo pacman -S playerctl
```

### Debian / Ubuntu

```bash
sudo apt install playerctl
```

### Fedora

```bash
sudo dnf install playerctl
```

After installing `playerctl`, restart Minecraft.

---

# Features

- ✅ Spotify now-playing HUD
- ✅ Album artwork
- ✅ Smooth progress bar interpolation
- ✅ Fade in/out animations
- ✅ Playback controls (Play/Pause, Previous, Next, Restart)
- ✅ Volume controls
- ✅ Windows support (SMTC)
- ✅ Linux support (MPRIS via playerctl)

---

# Planned Features

- Nothing yet!

---

# Requirements

- Minecraft **26.1.2**
- Fabric Loader **0.19.3** or newer
- Fabric API
- fabric-language-kotlin

---

# License

See [LICENSE](LICENSE).
