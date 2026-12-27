# CLAUDE.md — guide for Claude Code in this repo

**shiroikuma-chizu** — 白い熊's fork of [OsmAnd](https://github.com/osmandapp/OsmAnd) (OSM Automated
Navigation Directions), the offline OpenStreetMap map & navigation app for Android. Renamed to install
**side-by-side** with the official OsmAnd: applicationId `shiroikuma.chizu`, label **白い熊 地図**.

This repo (`ShiroiKuma0/shiroikuma-chizu`) is a fork. We track upstream (`osmandapp/OsmAnd`) on
`master` and layer our customizations on `custom`.

## Sync, commit and release

Sync, commit and release are the global skills **“up”**, **“c”** and **“p”**, with this repository's
sheet `~/.claude/skills/up/repos/shiroikuma-chizu.md` and the rules `~/.claude/skills/up/RULES.md`.
There are no local skills. The build and delivery commands are in the sheet (headings 5 and 6) and
repeated below.

## Fork workflow

### Git remotes & branches
- `origin` → `git@github.com:ShiroiKuma0/shiroikuma-chizu.git` (push here).
- `upstream` → `https://github.com/osmandapp/OsmAnd.git` (fetch only; its push address is `DISABLED`).
- `master` — mirrors `upstream/master`, **fast-forward only**, no fork work.
- `custom` — all our work; rebased onto `master` on each upstream sync.

Upstream does NOT tag releases in this repo; it cuts **release branches** (`r5.x`) and bumps the
version literals on `master` when a release line closes. We base on the tip of `upstream/master` (the
dev line — this is what OsmAnd nightlies ship).

- **Upstream tracking: `git`** — `custom` is rebased onto the tip of upstream's `master`, so the fork
  versionName pins the upstream base:
  `<upstream>+<base date>.<HH-MM>.g<sha>+<BUILD_NUMBER, 3 digits>`.
  See the global **`git-versioning`** skill.

### Our customizations (install identity + build)
| What | Value | Where |
| --- | --- | --- |
| Installed app id | `shiroikuma.chizu` | `OsmAnd/build.gradle` → `productFlavors.androidFull.applicationId` |
| Code namespace | `net.osmand.plus` (**unchanged** from upstream) | `OsmAnd/build-common.gradle` |
| App label | `白い熊 地図` | `productFlavors.androidFull` `resValue "string", "app_name"` |
| FileProvider authority | `${applicationId}.fileprovider` (code derives it from `getPackageName()`) | `OsmAnd/AndroidManifest.xml` |
| Version | `versionName = "<upstream version>+<pin>+NNN"`, `versionCode = FORK_VERSION_CODE` | fork lines at the end of `defaultConfig` in `OsmAnd/build.gradle` |
| Counter and version code | `BUILD_NUMBER`, `FORK_VERSION_CODE` | root `gradle.properties` (both raised by `buildApk` before the build) |
| Signing | gitignored `keystore.properties` → `~/.android-keystores/shiroikuma-chizu.jks` (alias `chizu`) | `signingConfigs.fork` + release buildType in `OsmAnd/build.gradle` |
| Build task | `buildApk` (raise the two keys + assemble + copy to `~/tmp`; fails if the APK exists) | end of `OsmAnd/build.gradle` |
| Icon | black-yellow traced pin (yellow `#FFFF00` edge-trace on black) | `OsmAnd/res/drawable/ic_launcher_chizu_foreground.xml`, `values/chizu_colors.xml`, `mipmap-anydpi-v26/icon.xml`, `mipmap-*/icon.png` |

Upstream's own version literals (`versionCode` / `versionName` in `OsmAnd/build.gradle`
`defaultConfig`) are **upstream's lines** — they update on rebase; never edit them by hand. Our two
fork lines sit AFTER them.

### Versioning & APK naming
- Name: `<upstream version>+<pin>+<NNN>`, e.g. `5.6.0+2026-11-22.20-56.g6b00e99f+012`. The pin is the
  upstream commit `custom` sits on (`git merge-base HEAD upstream/master`): its committer date and
  time in UTC and its 8-character hash. The build computes it; nothing stores it.
- `BUILD_NUMBER` names the last build, zero-padded to three digits. It rises by one with every
  build and **restarts at `000` on every new upstream base commit** (“up” does that).
- `FORK_VERSION_CODE` is the version code of the last build: a plain number, one higher with every
  build, never reset and computed from nothing.
- `buildApk` raises both keys **before** the build; they are committed with the next commit.
- Builds up to `5.6.0+011` have no pin, and builds up to `+017` of 5.4.0 an unpadded counter; never
  rename or retag them.
- APK: `shiroikuma-chizu_<versionName>_arm64-v8a.apk`, copied to `~/tmp/`.
- Our changelog is `CHANGELOG-shiroikuma.md` (top section `## Unreleased` between releases, written
  before the build).

### Build variant & external prerequisites
- We build **`androidFullOpenglArm64Release`** (full feature set incl. the 3D OpenGL core, arm64).
  `buildApk` wraps it.
- **Sibling checkout required:** `~/git/resources` = a clone of
  [osmandapp/OsmAnd-resources](https://github.com/osmandapp/OsmAnd-resources) (the gradle tasks
  reference it as `../../resources` for voice, fonts, styles, POI data, 3D models). It's a shallow
  clone; refresh it on each upstream sync: `git -C ~/git/resources pull`.
- **Sibling checkout required for the native route search:** `~/git/core-legacy` = a clone of
  [osmandapp/OsmAnd-core-legacy](https://github.com/osmandapp/OsmAnd-core-legacy) (referenced as
  `../../core-legacy`), plus `chizu.ndk.dir=<sdk>/ndk/27.3.13750724` in the gitignored
  `local.properties`. `buildOsmAndCore` then builds `libosmand.so` (arm64 only for `buildApk`; first
  build ~6 min, then incremental). Without them the task prints “ANDROID_NDK is not set”, succeeds,
  and the APK silently lacks the library: every route runs in the Java search (5–8 s per route on the phone), as all
  builds up to 5.5.0+025 did. Check with `unzip -l <apk> | grep libosmand.so`.
- The build **downloads at build time** (network needed): the mini world basemap + stars DB from
  `builder.osmand.net`, and the prebuilt OpenGL core AAR
  (`net.osmand:OsmAndCore_android*:master-snapshot`) from the `builder.osmand.net` ivy repo.

### Build commands
```bash
# Our build: raise the counter and the version code, signed release → ~/tmp (use this)
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/home/shiroikuma/android-sdk ./gradlew buildApk --console=plain < /dev/null
# Release APK only (no copy, no new number)
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=/home/shiroikuma/android-sdk ./gradlew assembleAndroidFullOpenglArm64Release
```

### Toolchain
- JDK **21** at `/usr/lib/jvm/java-21-openjdk-amd64` (host default `java` is JDK 11; always set
  `JAVA_HOME`). Android SDK at `~/android-sdk` (`sdk.dir` in gitignored `local.properties`).
- SDK levels, build-tools, AGP and Kotlin are upstream's and move with it: read them from
  `versions.gradle` and the root `build.gradle`.

## Repo layout (upstream OsmAnd)
- `OsmAnd/` — the Android app module (Java + some Kotlin/Compose; `src/net/osmand/plus/...`).
- `OsmAnd-java/` — the platform-independent core library; `OsmAnd-shared/` — KMP shared code;
  `OsmAnd-api/` — the AIDL API; `OsmAnd-telegram/` — the Telegram tracker app (not ours);
  `plugins/` — Nautical/SRTM/Skimaps plugin APK modules.
- Product flavors: `version` dimension (`androidFull` = ours, `nightlyFree`, `gplayFree`, `gplayFull`,
  `huawei`) × `coreversion` (`opengl` = ours, `opengldebug`, `legacy`) × `abi` (`arm64` = ours,
  `armv7`, `armonly`, `x86`, `fat`).

## Hard rules
- **After ANY functional change, build and deliver via the global `/after-build` skill** — no asking.
  `/after-build` runs `/adb-check` UNSANDBOXED, then `/adb-push` to `/sdcard/tmp/` if a phone is
  connected, else `/scp` to `skhw:~/tmp/`. Never `adb install` / `adb uninstall` — 白い熊 installs
  manually from `/sdcard/tmp/`.
- **Always run `adb` with `dangerouslyDisableSandbox: true`** (the sandbox blocks adb's server socket).
- **Never commit or push unprompted** — only on “/c” or “/p”, or when 白い熊 says so in words.
- **Every build bumps `+NNN`** — never reuse a build number, never overwrite an older APK in `~/tmp`.
- `keystore.properties`, `*.jks`, `local.properties` are gitignored — never commit them.
- A new upstream state is taken in with “/up”: a table of what upstream brings and a wait for
  “proceed” BEFORE the rebase, then the rebase of `custom`, `BUILD_NUMBER` to `000`, and a build.
- Recalibrating the routing to the driving is the procedure in `docs/recalibrate-driving.md`
  (tools in `tools/chizu/`), not a skill.
- Keep our changes a **small, legible layer** on top of upstream — prefer new files / minimal edits;
  never rename the `net.osmand.plus` namespace.

## Commit convention — no Claude attribution
Do **not** add any `Co-Authored-By: Claude …` trailer, nor a "🤖 Generated with Claude Code" /
Anthropic-attribution line, to commit messages or PR bodies in this repo. End the message at the last
line of the body. This overrides the harness default. (Global rule: `~/.claude/CLAUDE.md`.)
