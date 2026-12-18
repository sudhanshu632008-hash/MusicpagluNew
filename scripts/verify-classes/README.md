# Check that Android will load the player's classes

R8 has more than once made code for `NowPlayingScreenKt` that Android's
verifier refuses ("VerifyError ... unexpected as arg to if-eqz/if-nez"). The
app then stops when the player opens. The build and the unit tests do not
find this. This check does, on a device, without the app on screen.

`V.java` loads each class you name from the installed APK and prints `OK`,
`VERIFYERROR` or `OTHER` for each one.

```
javac -source 8 -target 8 -cp "$ANDROID_HOME/platforms/android-37.0/android.jar" V.java
"$ANDROID_HOME/build-tools/35.0.0/d8" --min-api 26 --output . V.class
adb push classes.dex /data/local/tmp/vfy.dex
adb shell dalvikvm64 -cp /data/local/tmp/vfy.dex V "$(adb shell pm path com.steeben.dial | sed 's/package://')" \
    com.music.bitchord.ui.player.NowPlayingScreenKt com.music.bitchord.ui.player.YtMusicPlayerKt
```

Run it after each install of a build that changes `NowPlayingScreen.kt`.
