# KaraokeVault: getting it onto your phone (no Android Studio needed)
1. Create a free account at github.com, then a new **private** repository.
2. Unzip this project on a computer. In GitHub Desktop (desktop.github.com), clone the empty
   repository, copy everything INSIDE the KaraokeVault folder into it (including the hidden
   `.github` folder), then Commit and Push. Dragging files into the website can miss `.github`.
3. Open the repository's **Actions** tab and wait for "Build APK" to show a green tick.
4. Open that run and download **KaraokeVault-apk** under Artifacts. Unzip it.
5. Copy `app-debug.apk` to your phone, tap it, and allow "Install unknown apps" when asked.
6. Open KaraokeVault, tap "Load 247-song starter library". Then try Share > KaraokeVault in YouTube
   (it may be under "More").

**Updating:** each cloud build is signed with a new debug key, so Android won't install it over the
old one. Export your library first, uninstall, install, then import.

**Build failed?** Open the red step, copy the lines starting with `e:` or `What went wrong`, and send them to Claude.
