# Debug settings command

Changes Dial's settings from one adb command, live, with no tapping. For
checking a look on the **test tablet**.

## Which builds have it

Only a build made with `-PdebugSettings`:

```
.\gradlew.bat :app:assembleDevBenchmark -PdebugSettings ...
```

Without that flag (CI, the Release workflow) the code is not compiled in at
all: `BuildConfig.DEBUG_SETTINGS` is false and the class does not exist.

## Commands

The receiver only answers adb's shell user (it needs `android.permission.DUMP`).
Every answer is printed by `am broadcast` as `data="…"` and logged under the
tag `DebugSettings` (`adb logcat -s DebugSettings`).

```
# every key, with its type or its allowed values
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd list

# every key with its value now
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd dump

# one value
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd get --es key player_layout

# change one (through the same setter the Settings screen uses)
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd set --es key player_layout --es value material_you
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd set --es key theme_mode --es value dark
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd set --es key app_style --es value frost
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd set --es key lucky_die_style --es value accent
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd set --es key ambient_background --es value off

# a quick theme, as tapping it in Appearance does (default, apple, google, custom)
adb shell am broadcast -a com.steeben.dial.debug.SETTINGS --es cmd quick --es key google
```

Values: booleans take true/false, on/off or 1/0; enums take their names in
any case (`material_you`, `MATERIAL_YOU`). `set` answers `key: old -> new`,
and says when the setter kept or changed the value, and when the change
moved the quick theme (for example `quick theme google -> custom`). A
value it cannot take, or a key it does not know, answers `error: …` and
changes nothing. `list` and `dump` are long: they read best from
`adb logcat -s DebugSettings`.

Keys are the settings' names in snake case (`player_layout`,
`progress_bar_style`, `play_count_source`, `ambient_follows_artwork`, …).
`list` has them all. Ten names are in both Appearance and the Dial's own
settings: the Dial's copy starts with `d.` (`speed_dial_rows` and
`d.speed_dial_rows`). Not covered: settings set with more than one value
(the glass options per theme), lists (pins, nav order), and the WebDAV
address and password.

Changes show at once; none needs a restart.

## Safety

- Use it on the test tablet only.
- Never change Stephen's phone's settings with it without his OK.
- Put the tablet back as it was afterwards (`quick google` there now).
