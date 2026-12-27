<div align="center">

<img src="graphics/icon.png" width="120" alt="白い熊 地図 icon" />

# 白い熊 地図

**Offline OpenStreetMap navigation, restyled in black and yellow.**

A fork of [OsmAnd](https://github.com/osmandapp/OsmAnd) with **major additions**: a full black-yellow rebrand, a live-preview theming page for colors, fonts and sizes, one-archive export/import of everything settable (maps included), a headless backup an automation app can trigger and a verified-caller data door that survives a wipe, an always-visible position marker, walks taken in from a sister app and drawn as map pictures, tile-exact base maps rendered on request, shared main storage, themed in-app flashes, nothing reported to osmand.net, an Android Auto that opens straight onto a 3D map in the same colors, Waze-like route choice — every route in a colour of its time, the chosen one in a shimmering gold glow — and automatic, announced reroutes around traffic jams read off Google’s traffic tiles without telling Google who is asking, routes priced at your own driving speed per road type and limit, Japanese voice guidance that reads Czech street names in katakana and plays prompts pre-rendered by 白い熊 音声, the native route search built in, and a Diagnostics page where every log is off until you switch it on.

Installs **side-by-side** with the official OsmAnd (app id `shiroikuma.chizu`).

**📥 Latest release: [`5.6.0+2026-11-22.20-56.g6b00e99f+013`](https://github.com/ShiroiKuma0/shiroikuma-chizu/releases/latest)** — [all releases & APK downloads »](https://github.com/ShiroiKuma0/shiroikuma-chizu/releases)

</div>

---

## 🛰️ Always knows what kind of position it has
A pill names the position at all times — **satellite** (with the count), **car**, **Wi-Fi**,
**network** or an **estimate** — and, while the receiver is still searching, how many satellites it
hears, how strong, and for how long. The marker tells it too: the solid arrow for a satellite fix, a
hollow ring for a network or learned position, a dimmed arrow for an estimate. On the car screen it
sits beside the speed box; on the phone, under the info panel. Tap it for the full numbers.

---

## 🚗 The car's own GPS drives the map
In Android Auto, when the head unit gives its own position — accurate to about a metre and a half —
that is what moves the map, the route and the voice, so the drive no longer depends on the phone's
weak in-car signal. The phone's receiver takes back over within seconds whenever the car stops.

---

## 📡 A Wi-Fi locator that learns, on the phone alone
Indoors and in a weak signal it places you from the Wi-Fi networks around — learned quietly from the
car's GPS and good fixes, and from spots you **teach by hand** with a crosshair. Nothing is ever sent
anywhere: the map of networks lives on the phone and travels only inside your own export. A taught
place is trusted over a satellite fix a few metres off it.

---

## 🗂️ A settings page you fold and reorder
The long settings page became a **folding accordion with a draggable index** — a row of chips jumps
to any section, a long-press drags a chip to reorder the whole page live, every section folds away,
and your arrangement is remembered and carried in the backup. Every heading and every chip carries
an icon in one of seven colors that say what kind of section it is, every row an icon colored by
what the row does, and **App language** leads the page: one pill opens a list of every language in
its own words, the current one alone in a pill.

---

## 🖤💛 Black-yellow everywhere
The dark theme is the default and means it: pure-black backgrounds, cards, app bars and map buttons, with yellow text, icons, accents and dividers. The splash is black with the traced-pin logo — no wordmarks — and the launcher icon is a yellow edge-traced pin on black.

Dialogs get an edge of their own. Upstream paints its panel dark grey over a lighter map, so the dim behind it reads as a boundary; on a black panel over a black map it does not, and a dialog appeared to float with nothing marking where it began or ended. Every alert dialog now takes a yellow-stroked, rounded window background — including the what's-new notes on first launch, whose title and body Material paints straight from the theme and which therefore arrived in stock's near-white until the fork's theme claimed them.

Anything drawn **on** the yellow accent — the trip-recording Start button, every primary dialog button, the navigation Go button, accent-filled FABs — takes a contrasting dark label rather than stock's near-white, which would be unreadable. That contrast is derived, not hard-coded: change the accent to a dark color in the theming page and the labels flip to white on their own, by relative luminance.

---

## 🌈 Every item its own color
More than 200 items of the app — button grounds and frames, chips, fields, bars, menus, map widgets,
charts, the keyboard, messages — each have a color of their own on the theming page, in the section
of the item. OsmAnd's layouts are left as upstream wrote them: the stored colors are laid over
OsmAnd's own color names at run time, the same for the dark and the light theme, so 地図 is black and
yellow whichever theme is on. An item nobody set follows the foundation colors — change the accent
and everything accent-colored moves with it.

---

## 🎨 One theming page for the whole app
A dedicated 白い熊 地図 settings page (also on long-press of the drawer map button — it opens the instant the long-press lands): RGBA slider color pickers with prior-color swatches and live preview for every themed color, external font import via the system file picker with a glyph-rendered font list, weight selection and live sample, plus map button size / roundness / opacity and map text size sliders — all applied at runtime, no rebuild. Styled kxkb-style: bold yellow headings with text-wide underlines, hairline section separators, deep indents.

---

## 📦 Export / Import everything, one archive
The top of the UI page: pick a backup directory once, then export **everything settable in the app** — every stock category (profiles, favorites, tracks, rendering, routing, voices, …), the 白い熊 地図 theming (colors, fonts, sizes, imported font files riding inside the same archive), and optionally the downloaded **maps** with their subcategories, size-counted live in the panel. One file per backup, named `shiroikuma-chizu_<yyyy-MM-dd_HH-mm-ss>.zip`; live byte-counting progress with a working Cancel; import restores the selected categories and offers a one-tap restart. The stock Settings export/import is replaced by this.

---

## 🗄️ Backed up headlessly, and restorable onto a wiped phone
The same export runs **without opening the app**, and there are two doors onto it.

**The broadcast half** lets a sister automation app ([白い熊 自由作業盤](https://github.com/ShiroiKuma0/shiroikuma-jiyusagyoban)) ask this one for its category list — each entry saying whether it **starts ticked**, so the gigabytes of downloadable maps and voice packages come pre-excluded while everything authored comes pre-selected — then have it export itself, writing one ZIP and replying with the path, byte count and human size, and **stop it mid-run**: a cancel unwinds at the next entry boundary and deletes the half-written archive, leaving the backup directory exactly as it found it. While it works it broadcasts progress in **real numbers** (`512 MB / 4.2 GB`), never a percentage, and the archive it produces is an ordinary backup that the panel's Import restores.

**The data door** is what makes a clean-phone restore possible. A ContentProvider hands this app's whole state to a caller — and takes it back — through a **file descriptor the caller opens**, so the bytes never become a file this app drops into someone else's backup directory behind their encryption and their checksums, and the permission to write **expires when the descriptor is closed** rather than outliving its purpose. Restore lives *only* here and never on a broadcast: an import overwrites everything, and the broadcast receivers are exported without a permission. The caller is identified from the framework by three things — its **exact package name**, its **uid as the kernel reports it**, and a **pinned signing certificate** — never by a `shiroikuma.` prefix, which is not an identity at all, since any sideloaded app may name itself one.

The switch sits in the Export / Import section and now ships **on**: a phone that has just been wiped has nobody to turn it on, and that is exactly the phone this exists for. The 24-byte token — generated on the device, compared constant-time, kept out of every backup — became **optional**, asked for only when a second switch says so, and a token sent to an app that is not asking for one is ignored rather than refused.

---

## 🚶 Walks from the band, drawn as maps
A sister app ([白い熊 自由作業盤](https://github.com/ShiroiKuma0/shiroikuma-jiyusagyoban)) pulls a recorded walk off a HUAWEI Band 11 Pro and hands over the GPX; 地図 files it as a track and can hand back **two rendered pictures of it** — a thumbnail for the grid and a large map for the detail view — without ever coming to the foreground. The hand-over needs no directory the two apps share: the walk arrives as a content URI, each picture is written into a URI the caller provides, and a request that names none is an ordinary one that files and measures the walk and draws nothing. The route is stroked over the real offline map by the legacy rasterizer, which needs no map on screen, and it is drawn to be **read**: a casing under every line chosen by luminance, so the yellow survives the palest day-style ground; a filled dot at the start and its inverse at the finish, so direction is clear at 480 pixels; a zoom fitted to the walk with air around it; and each size rendered at its own zoom rather than one image shrunk, because map labels turn to mush when they are downscaled. The reply says plainly whether real streets were underneath, so a walk in a region you have not downloaded is labelled as a missing map rather than looking like a failed render, and it carries 地図's **own** measurements of the route — distance, span, moving time, climb, speeds — as a second opinion beside the band's. One more action opens any walk on the map, framed.

A companion action renders the **area** instead of the walk: hand it a block of standard Web Mercator tiles — `z/x/y` and a size, never a bounding box — and it returns exactly that block as a PNG, with nothing drawn on it and nothing filed here. Because the request is in tiles, both apps derive the same extent from the same published definition and neither has to remember a framing the other chose, so the sister app can cache one cutout per neighbourhood and stroke every walk that fits inside it itself. A hundred walks around the same few streets then cost one map instead of a hundred near-identical pictures, and 地図's own list of tracks stays for the walks 白い熊 actually chose to keep in it.

---

## 📸 A screenshot of the map leads back to the spot
When [白い熊 自由作業盤](https://github.com/ShiroiKuma0/shiroikuma-jiyusagyoban) takes a screenshot, it asks the app in front what it shows. 地図 answers with a `geo:` link — the point whose menu is open, with its name, or else the middle of the visible map, at the zoom on the screen — and the picture keeps that link. It answers only while a map is actually on the screen, to the same verified caller as the backup door, and tells neither where you are nor where you are going. Opening the link shows the same view again: unlike stock OsmAnd, which reads the zoom of a `geo:` link and then ignores it, 地図 opens the place at the zoom the link names.

---

## 📍 A position marker you can actually see
The location and navigation markers always use the crisp 2D icons — never the OpenGL 3D models that can silently fail and leave you with no marker while driving — and they are drawn yellow with a **black** border instead of stock's white.

---

## 🗂 Main storage in a shared directory — and a backup that knows it
Declares All-files access (as stock builds do), so the main storage can point at any shared directory — including one used by the official OsmAnd, sharing the downloaded maps between both installs.

A directory like that is **not this app's data**. It lives in a tree that already travels between machines by its own means, and 地図 merely points into it — so a backup carries the **pointers**, not four gigabytes of maps and cached tiles the target phone already has. Every file-backed category is dropped when the directory in use lies outside the app's own directories, and what travels is the settings, the favourites and `selected_gpx`, the pointer saying which tracks are drawn. Put main storage back inside the app and the files are the app's own again, nothing else preserves them, and the full archive returns. The test asks where the resources are **now**, not what the setting says — those two disagree exactly when a missing permission has already pushed the app onto a fallback directory.

The directory itself travels too, which no OsmAnd backup has ever managed: it lives in raw preference keys the stock exporter does not walk, so a restored phone used to come up on whatever it picked on its first run, with every restored pointer resolving to nothing. It now rides in the archive's own sidecar, independent of any tickbox. And because that directory needs a permission no backup can carry — All-files access is an app-op, not a runtime permission — the map screen asks for it on start whenever the configured directory is out of reach, rather than falling back in silence and looking healthy.

What cannot travel is never offered: the categories whose files live in the shared directory are absent from the automation list and greyed in the Export / Import panel, under a line saying where they actually are.

And what *does* travel, travels whole. OsmAnd's own exporter omits preferences without saying so — a built-in profile's name, icon and colour among them — so the archive carries every key of the global and per-profile preference files verbatim, applied after the stock import and merged rather than replacing. A restore also **moves the running app** to the directory it just restored, instead of writing the setting and leaving the live process reading the directory it started with: that looked exactly like a map that had lost its data, tracks and favourites still drawn over an empty world.

---

## 🔔 Themed flashes
In-app toasts are no longer the unthemable white system pill: they render as black rounded cards with yellow text and a yellow border, following the theming page's color overrides.

---

## 🚗 Android Auto: straight to the map, in 3D, in the same colors
Plug in and you are on the map. The car session opens directly in **Free ride** — or straight into the running navigation, if a route is already set — instead of stock's menu of destinations that had to be tapped through first. The menu is still underneath, one tap away on the map's list button, and when you open it on purpose it stays open: upstream 5.5's switch back to Free ride after 15 s of driving is off.

The map **stays 3D**. Stock could drop the car map to flat 2D mid-route — after a recalculation, a lost fix, or a renderer re-setup reading the saved flat angle — and leave it there until the 3D button was tapped again. Here, only the 2D/3D button can flatten it; any other return to 2D is tilted back within half a second, and every session starts in 3D.

The car screen is black and yellow as far as the car API reaches. Stock declares no car theme at all, so the host picked its own grey for everything — including the card behind the turn instructions, which OsmAnd was asking the host to colour for it. This fork declares one, and paints the rest itself: black navigation card, yellow glyphs on every action, filled yellow buttons for Stop / Start / Apply / Allow / permission and purchase prompts, yellow row subtitles, yellow ETA and distance, yellow destination pin and map pins. The launcher icon renders full-bleed (no white rim) and car flashes are dark navigation alerts rather than white toast pills.

The colours come from the same theming page as the rest of the app, so recolouring there recolours the car — except for the few the host resolves for itself out of the manifest theme, the ETA numbers among them, which hold the fork's own yellow. What the car API keeps to itself stays host-drawn — row **titles** cannot take a colour span at all, and neither can the list background or header bar. The map keeps the full OpenGL 3D renderer, with a self-healing guard that re-enables it after a crash-loop auto-disable.

It also holds up under a host that is not Android Auto. With [AARE](https://github.com/prototux/AARE) the car surface changes size between the dashboard card and the full-screen map, and the car session outlives the head unit's disconnects: the map renderer is rebuilt at each new size — stock keeps the first, and fills two thirds of the screen — and after a reconnect the session asks the new host for its surface and for the car's position again.

---

## 🚦 Around the jams, Waze-style — without Waze
Plan a car route and 地図 reads Google’s live traffic layer along it — the same red and yellow you see on the traffic overlay — and works out the alternatives itself: one that avoids every red street, one that also avoids long yellow crawls, one that avoids yellow altogether, the plain shortest, and at the bottom the plain fastest that ignores traffic. They are ranked by their time with traffic; every route that really differs is offered, slower ones included, and only near-duplicates are merged. When they all come out the same there is no chooser at all.

All of them are drawn on the map at once, each in the colour of its time: the fastest yellow, the slowest red, the middle blue, the hue running between them — on the line, its card and the top strip alike. None is ever dimmed. The selected one wears a gold glow instead, with a warm light running along it from start to destination and sparkles twinkling on it (speed, brightness, length and sparkles are all settable, or the glow can stay steady). A soft halo lifts the lot off the street grid while the streets themselves turn pale for the preview, and the preview map always faces north. Tap a line on the map — or a card in the pull-up — to pick it; a strip at the top shows its time, distance, arrival and the minutes still spent in traffic, even with the pull-up closed. The preview map turns with two fingers and has a face-north button.

While driving it keeps looking. Every minute, and right after every off-route reroute, the rest of the route is weighed against a fresh fastest route and a fresh route around the jams of that moment. When one of them saves enough, 地図 simply takes it and says so — “Rerouted around traffic, about 6 minutes faster” — because nobody can answer a question while driving. An off-route reroute is always planned afresh, so a tunnel you chose instead of the planned street is found at once rather than steered back onto the old line.

The privacy is the point. Only the tiles along the route are fetched, over https, with a generic browser User-Agent and no Referer — Google learns that some phone looked at some streets, not that it was this one. Routing stays fully offline. The whole thing is off until switched on in the 白い熊 地図 page’s Traffic section.

---

## 🏎️ Routes priced at the speed you actually drive
Stock OsmAnd assumes you drive exactly the limit, so a motorway at 130 and a tunnel at 70 cost what the signs say, and a fast driver’s quickest route is often not the one it picks. Here a page of sliders — one per road type and posted limit, tunnels separately, 55 rows — sets what you really drive: 160 where the sign says 130, 90 in a 70 tunnel, 60 in a 30 street. They go into the router as rules of each car calculation, so both the route choice and the arrival time use them. The car profile’s Travel speed screen moves there too (slowest counted speed, speed on unknown roads, whether the arrival time follows your recent speed), and the start heading is ignored while standing still, so a plan from home comes out the same every time.

To tune the sliders against reality, every drive — navigating or not — is written to a road log on the phone: one line per stretch of one road type, limit, tunnel and traffic colour, with its length, time and average and top speed beside what OsmAnd and your own setting assumed.

---

## 🗣️ Japanese voice that can say Czech street names
A Japanese voice spells unknown Latin words letter by letter, so “Jižní spojka” came out as a string of letters. Street names now go to it in katakana — by Czech pronunciation rules in Czechia (long vowels, ě, devoicing), by rough general ones elsewhere — with abbreviations such as “nám.” and “tř.” spelled out and road numbers left as they are.

With 白い熊 音声 installed, the prompts are rendered by its Japanese voice ahead of time — the first turns as soon as a route is set, the “route set” announcement while you are still choosing — and played exactly on cue, so Start speaks at once. Stale prompts are dropped, and nothing is said after arrival.

---

## 🩺 Diagnostics, off until you want them
One page in the 白い熊 地図 settings holds every diagnostic, each behind its own switch and all off by default: position and roads (the drive log, off-route checks, the road log for tuning speeds), routing and traffic, voice guidance, map and car screen, app responsiveness. The files live in the app’s own diag directory; the page shows what is stored, keeps it for as many days as you set, exports it to a dated subdirectory of a directory you pick, shares it, or purges it behind a warning that says how many files, how big and which days and hours. While anything records, a notification offers Mark — a numbered marker in the log for “this moment, look here” — and Turn all off.

---

## 🔒 Nothing sent home
OsmAnd 5.5 uploads crash reports — system traces, logcat, a state summary — and screen-by-screen usage events to osmand.net. In this fork both uploads, and the prompts that ask for them, are switched off at one place in the code. Crash logs and the local usage log stay on the phone, where the Help screen can still email a crash log by hand.

---

## Built on OsmAnd
A fork of [OsmAnd](https://github.com/osmandapp/OsmAnd) (app id `shiroikuma.chizu`, so it coexists with the official build). OsmAnd is the definitive offline OpenStreetMap map & navigation app — full credit to the OsmAnd team for the platform this fork builds on. The code remains under GPL-3.0.

## Building
```bash
git clone git@github.com:ShiroiKuma0/shiroikuma-chizu.git
git clone --depth 1 https://github.com/osmandapp/OsmAnd-resources.git resources  # sibling checkout
git clone https://github.com/osmandapp/OsmAnd-core-legacy.git core-legacy       # sibling checkout, native route search
cd shiroikuma-chizu
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=$HOME/android-sdk ./gradlew buildApk
```
Builds the signed `androidFullOpenglArm64Release` variant (full feature set, 3D OpenGL core, arm64) and copies `shiroikuma-chizu_<version>_arm64-v8a.apk` to `~/tmp/`. Signing expects a gitignored `keystore.properties` (see `keystore.properties.example`). The native route search (`libosmand.so`) is built from `core-legacy` with the NDK named by `chizu.ndk.dir` in the gitignored `local.properties`; without it every route runs in the slower Java search. The build downloads the mini world basemap and the prebuilt OpenGL core from `builder.osmand.net` at build time.
