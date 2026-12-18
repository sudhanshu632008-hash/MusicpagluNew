# Jellyfin (beta)

Dial can play the music library of a Jellyfin server. This support is in beta.
If something does not work, please report it at
https://github.com/shteeeb/Dial/issues and attach the Jellyfin log
(Settings › Account & integrations › Jellyfin › Copy Jellyfin log).

## Sign in

1. Open Settings › Account & integrations › Jellyfin.
2. Type the server address. These forms are correct:
   - `192.168.1.20:8096` or `nas` (Dial tries https first, then http on port 8096)
   - `http://192.168.1.20:8096`
   - `https://music.example.com/jellyfin` (a base path is kept)
3. Type your username and password, then tap Sign in.
   Or tap Use Quick Connect. Dial shows a code. On a device that is signed in
   to Jellyfin, open your profile, then Quick Connect, and type the code.
   If Quick Connect is off on the server, Dial tells you.

Dial keeps one Jellyfin account. To change the account, sign out and sign in again.

## Servers without https

Many home servers use plain http. When the address has no https, Dial shows
the warning "This server address is not encrypted" one time, before it sends
anything to the server. On this connection your password, the token and your
music go over the network as plain text. Continue only on a network that you trust.

Dial keeps https for all its other connections. Only the Jellyfin server that
you said yes to can use http. (In the code: `JellyfinHttp`, and the
`jellyfin-http.invalid` entry in `network_security_config.xml`.)

## What is kept, and where

- The server address, the user, the token and the libraries you picked are
  kept only on this device, in the encrypted credential store. They are not in
  Android backups, the Export file or Cloud Sync.
- Dial never keeps your password.
- The library list is kept in the app's files (`files/jellyfin/library.json`)
  so that the Library opens fast. Dial reads it again after 30 minutes.
- Sign out ends the session on the server and removes all of the above.
  Your YouTube Music matches stay.
- If the server stops accepting the token, Dial shows "Signed out. Sign in again."

## What works

- Library › the "…" menu › Jellyfin: songs, albums, artists and playlists
  (read-only), the same pages as Plex.
- Music libraries: select which music libraries Dial reads. The default is all.
- Playback. Dial asks the server for the file as it is when the phone can play
  its format. With the "Low" streaming quality, the server converts it to MP3
  at 64 kbps.
- Covers, also on the lock screen and in the notification.
- When Dial counts a play (half of the song, or 4 minutes), Dial marks the
  song as played on the server. Your listening stats count the play one time.
- Match Jellyfin songs to YouTube Music: the same scan as Plex. It gives
  lyrics, likes and radio for matched songs. Songs with no match go to a list,
  where you can select the match yourself.

## Not supported

Downloads, cast, Listen Together, radio from Jellyfin, more than one account,
and the desktop app.

## For developers

- Code: `app/src/main/java/com/music/bitchord/data/jellyfin/`,
  `playback/JellyfinDataSource.kt`, `ui/screens/JellyfinSection.kt`.
- Song id `jellyfin:<serverId>:<itemId>`, play address `jellyfin://<serverId>/<itemId>`,
  cover `jellyfinart://<serverId>/<itemId>[/<tag>]`. None of them has the
  server address or the token.
- The token goes in the `Authorization: MediaBrowser … Token="…"` header.
- Tests: `app/src/test/java/com/music/bitchord/jellyfin/`. `FakeJellyfinServer`
  is a small fake server. To use it with a device:

  ```
  $env:DIAL_FAKE_JELLYFIN_PORT = "8096"
  .\gradlew.bat :app:testDevDebugUnitTest --tests "com.music.bitchord.jellyfin.FakeJellyfinServerHold" --rerun
  adb reverse tcp:8096 tcp:8096
  ```

  Then sign in to `http://127.0.0.1:8096` with user `dial`, password `test`.
