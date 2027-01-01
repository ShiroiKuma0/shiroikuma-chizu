# Changelog — 白い熊 地図

Everything built on top of stock OsmAnd (`upstream/master`). Up to 5.6.0+011 the version is
`<upstream version>+<fork build>`; from the build after it on it carries the upstream commit the fork
sits on: `<upstream version>+<date>.<HH-MM>.g<sha>+<fork build>` (committer time in UTC).

## Unreleased

### 白い熊 地図

- **Access to all files is asked for at the start**: every start by hand checks it, and where it is missing a
  dialog offers “Grant”, which opens Android’s page for the app, and “Not now”. It asks again at the next start.
- **Every pill of the share dialog has an editor**: hold it, then “Edit…”. Its name, its icon (the app's own,
  one of 25 glyphs, the icon of any installed app, or a picture), a color for the glyph and, if wanted, for
  the frame and the text; “Reset” takes everything back. Renaming moves nothing in the order.
- **The color picker** has the fixed swatches beside the colors used last, the hex value can be typed, and in
  the editor of a share pill the pill itself stands above and follows every movement.
- **Chats of 白い熊 GNU Jami as direct targets** of the share dialog, with their pictures. A protected contact
  is shown in the editor before anything of it is kept. A link goes as a link to an app that takes text.
- **A mail with a fixed receiver** opens the share dialog with the direct targets too, when it carries a file or
  a text. The target gets the files, or else the text, never the address. A file goes with its own type, not
  with the type of the mail.
- What scrolls sideways in the filters and the tabs ends at its own edge.
- **Our own file dialog** for every save, every opened file and every chosen directory outside the app, in
  place of Android's picker, where the app may see all files (elsewhere Android's picker stays). Columns,
  rows or tiles, four orders, hidden files, pinned directories, a storage bar, new directories, renaming
  while saving. Its search looks for names, tags or a regular expression and narrows by kind, code, year
  and tag with the app's filter look. Pictures and videos to attach open on the camera's directory as tiles.
  The data directory and the media directory are chosen there too. New section “File dialog” on the UI
  page: the access, the tag list file, and a colour for every item.
- **The language picker is short and has flags.** 日本語 and English stand on top as two pills that do
  not scroll; under them one framed box holds “System default” and the languages that are at least four
  fifths translated, each with its flag, its country and its tag. The list is measured against
  upstream's strings: 38 languages instead of every one the app ships. The system's own per-app language
  screen shows the same list. A language chosen earlier that is no longer listed stays in force.
- **The whole app is in Japanese.** The 1,018 strings and 765 names of places that upstream's Japanese
  lacked are translated (`values-ja/chizu_upstream_strings.xml`, `chizu_upstream_phrases.xml`).
- **The 白い熊 UI page can be searched.** A field above the chip index finds sections, rows, descriptions
  and languages; a tap on a hit unfolds the section, goes to the row and lets it flash.
- **About this app** on the UI page, under the chip index: package, versions, upstream commit, build,
  installation times, author, origin and licence, and the way to the source code.
- **Our own share dialog** in place of the system's sheet, wherever the app shares something: every app
  as a pill, in an order kept by dragging, apps can be hidden, and direct targets inside other apps can
  be added. E-mail to a fixed address and “open in” still go to the system.
- **The house tab bar** on every screen with tabs, also where the tabs were icons only: those carry their
  names now.
- **Every switch is the outlined pill with a dot, every plain button an outlined pill**, in upstream's
  layouts too.
- **Menus** use the whole height of the screen before they scroll; action rows without an icon have one,
  and icons in menus, lists of actions and bottom sheets are coloured by what the row does.
  A row that leads to a screen or a dialog carries a ›, also where its title does not end in “…”.
- **Hints of held icons** are drawn in the app's colours instead of the system's grey box.
- **Each item of our own surfaces has its own colour** on the UI page: new sections “This page”,
  “Dialogs” and “Tabs”, and new roles for buttons, menus, switches, sliders, the pills on the map, the
  Wi-Fi drawing, the route strip and the recalculation arc.
- Times, units and the headings of “My driving speeds” follow the app's language.
- **One filter look on the four searches** — places, tracks, favourites and the star map. A field with the
  number found, under it a row that shows what is on, each with a ✕ (or, while nothing is on, the pinned
  filters), and a round button that unfolds all the filters under it. Everything acts at once. Chips and
  lines are reordered by holding and dragging, a chip dragged up into the row is pinned there, and a chip
  held and let go explains itself.
  - *Search:* the kinds of place found, open now and 24/7, cuisine, dish and what a place offers, each with
    the number of places around that have it. It replaces OsmAnd's filter page and its “Apply”. The chosen
    kinds stay when another filter changes.
  - *Tracks:* a bar shows the directories by their share, each a tap away, with the recording that is
    running. Length, date, speed, activity, city, sensors and the rest open in place. The filters can be
    saved as a smart directory, and a smart directory's filters are edited here too.
  - *Favourites:* the groups in their own colours as the bar — a choice that did not exist before.
  - *Star map:* the kinds of object as the bar, what is visible now or tonight, one's own favourites,
    paths and directions. The rows of the first page open this one list with that filter on.
  - Colours, sizes and lines are set in the new section “Filters” of the 白い熊 UI page.
- **Fixed: a directory chosen as a track filter took in others that begin alike** (“Rec” also showed “Recent”).
- **Fixed: every constellation in the star map's search rose and set at the same time.** The place in the
  sky was lost when the list was made; each now has its own times.

### Upstream OsmAnd

## 5.6.0+2026-11-22.20-56.g6b00e99f+013 — 2026-12-27

Built on **OsmAnd 5.6.0** (`master` at `6b00e99fc1`), as 5.6.0+011. Covers the builds +012 and +013;
+012 only proved the new version form and was not released by itself.

### 白い熊 地図

- **A screenshot of the map carries a link back to the spot.** New automation method `screen_state`
  (provider `shiroikuma.chizu.automation`, the same caller check as the others): asked by 自由作業盤 at
  the moment of its screenshot swipe, 地図 answers with `geo:<lat>,<lon>?z=<zoom>` — the point whose
  menu is open, with its name as the title, or else the middle of the visible map. It answers only
  while a map is on the screen; under settings, a list, a dialog or the menu the answer is an error,
  which means “no link”. It reports neither the present position nor the route nor the search history.
- **A `geo:` link opens at the zoom it names.** Stock OsmAnd reads the `z` of
  `geo:<lat>,<lon>?z=<zoom>` and then opens the place at the map's last zoom, and up to two steps
  further out when the app is already open elsewhere on the map. Now the place is shown at the
  link's zoom; a link without a zoom behaves as before.
- **The version names its upstream base.** The name is now
  `5.6.0+2026-11-22.20-56.g6b00e99f+NNN`: OsmAnd's version, the commit of OsmAnd's `master` the fork
  is built on (its committer date and time in UTC, and its hash), and the build counter. OsmAnd's
  own version stands still for months on `master`, so until now the name did not say how current
  the fork is. The counter restarts at `+000` whenever the base moves.
- **The version code is a plain number of our own**, one higher with every build (56500012 for the
  first build in this form), no longer computed from OsmAnd's code and the counter.
- A build that would overwrite an existing APK fails instead.
- This file was `CHANGELOG.md` until now.

### Upstream OsmAnd

- Nothing new: the base is still `6b00e99fc1`.

## 5.6.0+011 — 2026-12-04

Built on **OsmAnd 5.6.0** (`master` at `6b00e99fc1`), as 5.6.0+006. Covers the builds +007 to +011,
none of which was released by itself; +010 was never delivered.

### The car screen under a host that resizes and reconnects

Found with [AARE](https://github.com/prototux/AARE) as the Car App Library host in place of the
Android Auto phone app. Android Auto itself never resizes a car surface in mid-session and ends the
car session at every disconnect, so none of these paths ran before.

- **The car map fills a surface that changed its size.** When the host hands over a surface of
  another width, height or density — AARE does, between its dashboard card and the full-screen map —
  the off-screen map renderer is rebuilt at the new size. Stock OsmAnd keeps the first size, and the
  full-screen map filled only the left ~62 % of the width, the rest light grey
  ([osmandapp/OsmAnd#27260](https://github.com/osmandapp/OsmAnd/issues/27260)). The new renderer
  takes the old one's state over, so position, zoom, tilt and layers stay, and the car session is not
  restarted. Works in both directions.
- **The map comes back after a head unit reconnect.** A car session with no surface asks the host
  for one every 10 s for as long as it lasts. Before, it asked six times in the session's whole
  life; a session that outlived several connections had spent them while nothing was connected, and
  the next connection showed the host's buttons over an empty map until 地図 was force-stopped.
- **The car's own position is taken up again after a reconnect.** At every session start and
  whenever a surface arrives, 地図 asks the car for its position again unless the car is giving one.
  The asking goes to the host connected at that moment: the car app library (1.7.0) keeps the first
  host's hardware connection for the whole session, so a new host on a surviving session was never
  asked and the map followed the phone's receiver. Seen working on one reconnect of a surviving
  session; not yet tested over several, nor in a car.
- **A replayed fix is not a position.** The fix a new listener starts with is not taken when it is
  the one the former listener ended with, more than 5 s ago.
- **Drive log** (Android Auto diagnostics): “car surface resized: renderer … → …, rebuilding it”,
  “car gps: the car gives no position, asking it again”, and the no-surface line thinned to the
  first six askings and then one a minute.

## 5.6.0+006 — 2026-11-24

Built on **OsmAnd 5.6.0** (`master` at `6b00e99fc1`), as 5.6.0+001. Covers the builds +002 to +006,
none of which was released by itself.

### 白い熊 地図 UI page

- **App language** is the first section and the first chip of the index. Its one pill, “Language: …”,
  opens the list of every language OsmAnd ships; the value is OsmAnd's own “Display language”, so both
  pickers agree and the choice travels in the backup. A choice restarts 地図 at once (below Android 13;
  from 13 on it asks first, as OsmAnd's own picker does).
- **The language list**: plain rows with a selection ring, the language in its own words with its
  country (or script) beneath in dim gold, and the tag in dim-gold monospace in a right-hand column of
  its own, also for right-to-left languages. Only the current language sits in a pill. “System
  default” leads the list, and the list opens scrolled to the current language.
- **“Map pills in Japanese”** moved from “Text & fonts” to App language.
- **Section icons.** Every section heading and its chip carry the same icon in the same color, one of
  seven by what the section is: yellow the base, green controls, light blue words, heavy blue the
  frame, orange what reaches out, red warnings, rose a brief flash. In the default order no two
  neighbours share a color; an order you dragged is kept, with App language put in front once.
- **Row icons.** Every row has an icon at the start of its label, colored by what the row does
  (connects green, writes or speaks blue, shares orange, locks rose, deletes red, the rest the
  accent), 1.25 × the label's text and never under 18 dp, centred on the label's first line. An
  action pill has its icon inside; the explanation beneath lines up with the label's text.
- **Pills that delete are red** — “Purge diagnostic data”, “Forget everything learned”.
- **The line between sections** is the darker accent, not the full one.
- **New settable colors** under Foundation: the switch that is off, six row and menu icon colors, and
  the seven section colors.
- **Folded sections build their rows when first opened**, so the page opens fast with 26 sections.
- **“Reset all colors”** in Maintenance; “Top bar” is now “Bars”.

### Colors — every item its own, nothing pinned

- **209 item color roles**, each a swatch row in the section of its item, in twelve new sections:
  Text and icons, Buttons, Switches / chips / fields, Lists and cards, Menus and sheets, Map widgets,
  Navigation, Charts, Keyboard and coordinates, Messages, Newer screens, Plugins and purchases — and
  in Bars. The picker's reset returns one role to its rule.
- **OsmAnd's layouts are not edited for color.** A run-time resources loader lays the stored colors
  over 361 of OsmAnd's color names (Android 11 and newer; below it the values of `colors.xml` show,
  and colors taken through `ColorUtilities` still follow the roles).
- **One role feeds the dark and the light name alike**: 地図 is black and yellow whichever theme a
  profile or the system picks.
- **Defaults are the two primaries by kind**: grounds black, text, icons and lines yellow or dim gold,
  pressed and selected grounds a dark mix of the two, all derived from the foundation colors. Colors
  that carry meaning — errors, warnings, success, speed-limit signs, OsmAnd's brand orange — keep
  upstream's value and are settable too. Every ground stays dark: no accent-filled button under
  yellow text.
- **Secondary and tertiary text** are the opaque dim gold `#C8C800` instead of yellow at 70 % and 50 %.
- **60 color literals in 30 of OsmAnd's layouts and shape files** — the segmented switch, the storage
  bar, older panels and dividers, chart labels, the star map — moved to color resources fed by roles.
- **The fork's own menu panel and swatch shapes** name role colors instead of literals.
- **Left as they are**: see-through blacks (shadows, scrims, gradients over the map and pictures),
  colors that are data (tracks, the palette, profiles, markers, astronomy, transport, region fills,
  the “Get” button's green), and the two colors of the car screen, which the Android Auto host reads
  from the package.
- **A color you set** reaches screens as they are opened next; the map screen takes some only after a
  restart.
- The role table, its labels in both languages and the literal moves are generated by
  `tools/chizu/gen_roles.py`.

### Japanese

- **All of the fork's strings have their Japanese**: 227 were missing — the whole UI page, Export /
  Import, traffic, driving speeds, diagnostics, route names, the car screen — and all 209 role labels
  are generated with theirs. The key sets of `values` and `values-ja` are equal.

### Diagnostics

- **Touch and page timings** (the UI switch) records each step of the drawer button's long press and
  the page it opens, counted from the touch: `showInstance` begins, view created, transaction
  executed, first draw pass, first frame handed to the system — and “drawer touch ended, action …,
  held … ms” for every touch on the button.

## 5.6.0+001 — 2026-11-22

First build on **OsmAnd 5.6.0** (`master` at `6b00e99fc1`, 295 upstream commits after the 5.5.0 base
`55e2985b11`). The fork's build counter restarts at 001.

### Black-yellow theme

- **A selection shows what is selected.** OsmAnd marks the chosen part of a selector with a faint
  tint of the accent inside a half-transparent frame, next to parts drawn in the outline colour. In
  this palette the outline is the accent itself, so the chosen part — "Meters" beside "Feet" on the
  contour-line download sheet — was the dimmest of its row and read as the one not chosen. One rule
  now holds for every selection control, the rule a main pill follows: the chosen part has a 3 dp
  frame in the full colour and a bold label, every other part a 1.25 dp frame and a label at 55 % of
  the colour (`#8C8C00` for the yellow accent, and following a changed accent). Nothing is filled.
  - **Segmented selectors** — some 30 screens: the download sheet, map mode, speedometer and widget
    settings, line style, split interval, Plan a route, profiles, hazmat, live updates. A segment
    that carries a colour of its own keeps it when not chosen.
  - **The older radio rows** — a track's statistics tabs and the trip recording sheet. The parts not
    chosen had no frame at all; they have the thin one now. The strip's own full-colour outline and
    the dividers between the tabs are gone, since each part carries its frame.
  - **The two-choice button** under a switch row — Configure map → Details.
  - **The GPS filter screens** of a track: the chosen screen's label is bold, the other dimmed.
  - **Group tiles** in the point editor and in the Plan a route save sheet: 2 dp against 1 dp in one
    and the same yellow did not tell the chosen group.
  - **Chips are outlined.** A chosen chip was a slab of the accent with its label knocked out of it,
    the last filled yellow element left. It keeps the black background and takes the accent as a
    thick frame, a bold label and the colour of its icon.

### Upstream 5.6.0

Everything OsmAnd added between the two bases comes with it, among it:

- **Terrain shadows**, a new visualisation with adjustable 3D relief shading, and Live / Date /
  Manual sun-position modes; the Sun entry and 3D Relief are rearranged in Configure map.
- **Track speed colours and legend** scale from 0 to the larger of the profile speed and the track's
  maximum; direction arrows sit on the dashes without OpenGL.
- **Search**: results ranked from the city centre for any POI category, the house whose first number
  matches preferred, the real radius shown when nothing is found, a cancelled search stops reading
  the name index.
- **POI details**: the opening-hours check date in its own row, Christmas opening hours.
- **Media**: a Rename dialog with inline errors, Attach to favorite, Mapillary author, licence and
  photo page.
- **Android Auto**: History shows POI, address and coordinate items; the car tilt is restored
  correctly; a track's line stays while its menu is open.
- **Navigation**: no empty voice command on a silent route recalculation.
- **Fixes** for track sort modes rewritten at every start, GPX selection lost when a file is
  replaced, nested KML favorites, an overlay or underlay pointing at a missing map source, and
  several crashes on restoring a screen after process death.

### Where upstream met the fork

- **App language.** Upstream fixed the language flipping to the phone's on a configuration change in
  its own way, on the lines the fork's fix of 5.5.0+106 changed. Both are kept: the fork's rebuild of
  the localized resources runs first, upstream's update of the application resources after it.
- **Android Auto History and search** follow upstream's new logic and keep the fork's yellow glyphs
  and coloured text.
- **Voice** on a recalculated route follows upstream's logic and keeps the drive-log line.
- **Android Auto session** calls upstream's shared lifecycle helper, which replaced the private one.

### Packaging

- `versionName` 5.6.0+001, `versionCode` 56500001 — above every 5.5.0 build, so it installs as an
  update. arm64-v8a, signed, with the native routing library.

## 5.5.0+107 — 2026-11-22

Built on the same upstream base as 5.5.0+106 (OsmAnd 5.5.0, `master` at `55e2985b11`).

### Black-yellow theme

- **Every stock dialog has pill buttons.** Only the fork's own dialogs had them; OsmAnd's own alert
  dialogs — "Overlay map", "Map source" and some 150 others — still showed bare-text OK / CANCEL.
  The buttons of every dialog are now outlined pills: the confirming one with a 3 dp frame and bold
  text, the others 1.25 dp, and red when the confirming label is Delete, Delete all, Remove or
  Uninstall. Done in one place, the themes' view inflater, so dialogs added upstream later are
  covered too.
- **An action in a choice list looks like an action.** A row whose label ends in "…" — "Add more…"
  under the list of overlay maps — was drawn as one more radio choice. It is now a full-width pill
  with a › and no selection mark, its label on the same edge as the choices above it.
- **Dialog choice lists are in the text colour**, not Material's white.
- **OsmAnd's own button is an outlined pill.** The button used on bottom sheets and cards was a
  filled yellow slab as the primary action and bare text as the tertiary one. Now the primary is the
  3 dp bold pill, every other kind the 1.25 dp one, a harmful kind lends its red to frame and label,
  and a disabled one is drawn at 38 %. Never filled.

## 5.5.0+106 — 2026-11-21

Built on the same upstream base as 5.5.0+105 (OsmAnd 5.5.0, `master` at `55e2985b11`).

### Language

- **The app's language no longer flips to the phone's.** With 地図 set to a language other than the
  phone's, any configuration change — folding, rotating, day/night, the car connecting — wrote the
  phone's language into the resources the application hands out, and they came back only on a
  density change: strings taken through the application (the position pill among them) read "車" on
  one drive and "CAR" on the next. The localized resources are now rebuilt in the app's own language
  on every configuration change and never overwritten with the system's.
- **"Map pills in Japanese"** — a switch in the UI settings (Text & fonts → Map pills), off by
  default. When on, the pills drawn over the map — the position pill on the phone and on the car
  screen — are worded in Japanese whatever language 地図 and the phone use. It takes effect at once
  and travels with export/import.

## 5.5.0+105 — 2026-11-19

Built on the same upstream base as 5.5.0+075 (OsmAnd 5.5.0, `master` at `55e2985b11`). Builds
+076 – +104 were test builds on the phone and are all included here.

### Position and location sources

- **The car's own GPS is the position in Android Auto.** When the head unit supplies a location
  (Car App `CarHardwareLocation`, ~1 Hz, ~1.5 m), it drives the map, the route and the voice; the
  phone's own receiver takes over within seconds when the car stops giving one.
- **A position-kind pill** names what the position is at all times — satellite (with the count), car,
  Wi-Fi, network or an estimate — and, while the receiver has no fix, how many satellites it hears,
  how strong, and for how long. It sits by the speed box on the car screen (switchable from the
  phone) and under the right info panel on the phone. A tap shows the full numbers; a long-press
  opens a menu (teach a position, what the locator knows, forget, coverage, settings). The marker is
  a hollow ring for a network or Wi-Fi position, the dimmed arrow for an estimate.
- **A satellite fix is judged by the satellites actually used** and a real altitude, not by any
  position that merely carries a speed; made-up "all at one point of the sky" status reports are left
  out of the count.
- **A Wi-Fi locator built and kept on the phone alone.** It learns where the networks around are —
  from the car's GPS and good satellite fixes — and from places taught by hand with a crosshair, and
  places the phone among them when there is no other position. Networks that move are ignored, a
  coverage overlay shows what it knows, and a taught place holds against a satellite fix beside it
  when not driving. Everything is kept in the app's own preferences and travels with export/import.
- **The last position is kept across app starts** and shown as a grey ring until a current one comes.

### Driving, reroute and estimates

- **The reroute loop is fixed** (drives of 2026-11-16): the off-route test measures to the route's
  line, "wrong direction" needs three fixes, a new route starts on the road the car is matched to,
  and the pause after a reroute works again.
- **Traffic swaps need a real gain** — at least 3 minutes and 10 % of the time left, seen on two
  checks 30 s apart, five minutes between swaps, never onto the route already driven.
- **The position carries on when the receiver goes silent** — along the route, along the believed
  road, or past a tunnel the route knew of — at the median of the last few speeds.
- **The old route line stays** while off the route until a new one is set; old turn directions are
  not shown or spoken off the route ("recalculating" on the car screen instead); lanes and the turn
  after next are hidden.
- **One-way roads and roundabouts are matched only the way they run** at speed; a car with no road
  within reach is put on the best road nearby rather than drawn in a field.
- **Finishing a fix and keeping the orbits fresh:** the receiver is held on briefly after 地図 leaves
  the screen if a fix is within reach, and an optional 90-minute refresh wakes it where the signal is
  good; the last satellite fix's age is shown.
- Speed table v3, fitted to the drives.

### The settings page and menus

- **The UI settings page is a folding accordion with a draggable jump index.** A grid of small chips,
  one per section, sits on top: a tap jumps to and unfolds a section, a long-press drags a chip —
  reordering the chips live under the finger — and the sections reorder to match on drop. Every
  section folds (folded by default), the fold state and the order are kept across restarts and
  carried in the export, the thin section dividers stay, and a "Reset section order" action lives in
  Maintenance.
- **Every popup menu is the black-yellow menu:** each action row an outlined pill as wide as the menu
  with its icon, a › when it opens something, red for a destructive row, the outlined switch for a
  checkable one, a clear divider, a yellow border, and no scrolling while the screen has room.
- **The route-planning screen shows the routes flat and north-up** without the POI overlay, as the
  car's preview does; a tap on a route selects it.

### Fixes

- Settings → "白い熊 地図 UI" no longer crashes in the release build (the page's class keeps its name
  under code shrinking).
- Japanese texts for all the new parts.

## 5.5.0+075 — 2026-11-14

Rebased onto upstream OsmAnd 5.5.0, `master` at `55e2985b11` (2026-11-09), from `9f7ddb7c95`.
Builds +035 – +074 were test builds on the phone and are all included here.

### Position on the road

- **One gate for every fix** — accuracy, speed and jump — replaces the weak-fix and gap estimation.
  A fix may not be faster than the last by more than a car accelerates, the jump allowance comes
  from the last accepted speed, a turn needing too much sideways acceleration is a stray, and a
  good fix after a weak run is a correction judged only against the last good fix.
- **Always on a road.** Off the route a road matcher picks the road among all roads around, with
  its own map reader on its own thread, and holds the believed road by dead reckoning — also when
  driving without navigation.
- **Heading from movement.** At speed the arrow takes the road’s direction turned to agree with the
  receiver’s bearing; below it the heading holds and only lasting movement the other way turns it
  round. A weak fix never turns the arrow round; with a fix of 10 m or better the receiver is
  trusted from a lower speed.
- **Late fixes.** A backlog of late location fixes is reduced to its newest one, and a late fix of
  a moving car is moved ahead by speed × delay.
- **Weak GPS:** fixes up to 100 m move the position along the route; the off-route limit grows with
  the fix’s error (1.5 × accuracy, at most 150 m) and needs three fixes in a row; tunnel chains up
  to 10 km with a 3-fix exit; no traffic checks from estimated or stale positions.

### Android Auto

- **Location keeps coming when the car shows something else.** The location service stays in the
  foreground, typed “location”, for as long as the car session lives, so the fixes no longer stop
  when the camera or another car app hides the map.
- **The car map survives a stop.** A stopped but alive session keeps its map, renderer, azimuth,
  zoom, tilt and tracking, and the car profile with it; the phone’s profile returns only when the
  car is off. No failed first frame when the car surface comes back.
- **Car screen load.** The off-screen car renderer is held to 10 fps on its own GL thread, and the
  copy to the car screen to the same rate: drive CPU about 200 % → 135 %, thermal severe →
  light/moderate. A car surface that refuses every draw closes the session so Android Auto reopens
  it with a fresh one.
- **Route preview on the car:** flat and north-up while open, fitted by measuring on the car screen,
  centred, shifted right just enough when routes would run under the panel card; phone map fits are
  skipped while the map is on the car screen.
- **3D tilt of the car screen:** a slider on the UI page (default 20°, 10 – 89°), applied as the
  minimum elevation angle; auto-zoom no longer lowers the camera below it.
- **Smaller things:** during a recalculation the next-turn box keeps the last instruction with a
  turning arrow instead of the full-box spinner; Start keeps the yellow pill with upstream’s card
  countdown; arrival and cancel go straight back to the Free ride map.

### Routing, traffic and tiles

- **My speeds table v2**, fitted to the drives of 2026-10-30 – 11-05; a turn cost setting (10 s,
  measured) in the router and the card times; traffic light 20 s confirmed by measurement.
- **Route cards named by measured time:** Fastest, Shortest, and the others by what sets them apart.
- **Traffic check** reads main roads at zoom 13 (1 tile for 16) and smaller streets at 15.
- **View tiles:** a 15-minute re-download floor, a decoded-tile cache, bitmaps freed after the copy.
- **Routing engine:** a growth-based native memory guard with retry, route search thread names and
  priorities, and voice prefetch of the next turn only.

### Overlay

- The on-map transparency slider is locked (long press unlocks it for 10 s); a warning shows on the
  car screen and the phone when the overlay is under 15 %; the opacity is restored on Go.
- Layers re-attach after a full map refresh.

### Look

- Dialog and UI-page buttons are black-yellow outlined pills.

### Diagnostics

- A minute line with CPU by thread, memory, battery, charging source, thermal state, tiles and car
  frames; a raw GNSS log with satellite status, also while only the car screen is in use, and the
  engine’s extras for weak fixes; watchdog, surface lifecycle and frame-source logging for the car.

## 5.5.0+034 — 2026-11-03

Base unchanged (OsmAnd 5.5.0, `master` at `9f7ddb7c95`). Fork-side only; builds +024 – +033 were
test builds on the phone and are all included here.

### Route chooser

- **Every route that differs is offered, slower ones included.** Only a route sharing more than
  85 % of its roads both ways with a faster one is merged into it; the plain fastest no longer
  hides traffic variants that came out slower.
- **Colours by time.** Each route takes the colour of its time with traffic: the fastest yellow,
  the slowest red, the midpoint of the time range blue, the hue running through green and cyan
  below it and violet above. Line, card swatch and top strip agree; colours are recalculated as
  each route arrives.
- **Nothing dimmed; the selected route glows gold.** The other routes keep their full colours. The
  selected one keeps its own colour and black casing inside a bright gold ring and a soft wide gold
  glow, drawn above the other routes; its card has a gold frame.
- **Shimmer.** A warm light band runs along the gold glow from start to destination and four-pointed
  sparkles twinkle on it, cut away from the route line itself, only on the planning screen (the car
  keeps the steady glow). UI → Traffic → Selected route at planning: Shimmer on/off, band loop
  (default 3 s), band brightness (100 %), band length (12 % of the route), sparkles (100 %),
  sparkle size (100 %).
- **The planning map is always north-up** — on entering planning and through location and compass
  updates while it is open.
- **Ranking in the drive log:** one line per planning listing each route’s distance, time and jam
  time, and which route a merged one shares how much of its roads with.

### Voice (白い熊 音声)

- **Prompts pre-rendered by 白い熊 音声** (render contract 1.0+016) and played on cue; stale
  prompts are dropped and nothing is said after arrival.
- **The “route set” prompt is ready at Start.** It is rendered with the first turns as soon as a
  route is set on the planning screen, and again for each route you pick; Start plays it at once.
- **音声 is woken at recalculation start**, so the first prompt no longer falls back to TTS while
  the engine answers late.

### Diagnostics

- **A Diagnostics section** in the UI page: every diagnostic behind its own switch, all off by
  default, in subsections — Position and roads (location, off-route checks, road log), Routing and
  traffic, Voice guidance, Map and car screen, App responsiveness.
- **Own directory.** Files go to the app’s `files/diag` directory; the old logs in “`/sdcard/tmp`”
  are moved in on first start.
- **Recorded data:** a stored summary, keep for N days (0–60, 0 keeps all), export to a
  `yyyy-MM-dd_HH-mm-ss_chizu-diag` subdirectory of a directory picked each time (first offered at
  “`/sdcard/tmp`”), share, and purge behind a warning listing counts, sizes and the day and time
  spans per kind.
- **Recording notification** with Mark (a numbered marker in the drive log) and Turn all off.
- **Drive log:** fix age measured by the uptime clock, with the clock offset alongside.

### Routing

- **Native route search built in.** `libosmand.so` is built from the `core-legacy` sibling checkout
  with the NDK named in `local.properties` and bundled (arm64): about 2 s per route on the phone
  instead of 5–8 s in the Java search.
- **Traffic-light time** is a setting in My driving speeds.

### Fixes & behaviour

- **Android Auto:** an empty street-name panel no longer leaves a black box.
- **Hamburger long press** opens the UI page after 200 ms, in the same frame.
- **Katakana:** more English words read in katakana.

## 5.5.0+023 — 2026-10-31

Base unchanged (OsmAnd 5.5.0, `master` at `9f7ddb7c95`). The app is the same as 5.5.0+022; this
release carries the corrected README.

### Documentation

- **README says “directory”, not “folder”** throughout, the shared main storage section included.

## 5.5.0+022 — 2026-10-31

Base unchanged (OsmAnd 5.5.0, `master` at `9f7ddb7c95`). Fork-side only; builds +008 – +021 were
test builds on the phone and are all included here.

### 渋滞回避 — reroutes while driving

- **Automatic traffic reroute.** Every minute (the default interval is now 1 min), and
  right after every off-route reroute, the rest of the route is graded by the traffic of now and set
  against two fresh routes from the current position: the plain fastest with no bans, and one around
  the jams there are now. When the faster one saves at least the minimum saving, 地図 switches to it
  without asking and announces it with the time saved (Japanese, Czech, English; TTS voices). The
  reroute offer card is gone.
- **Bans follow the traffic of now.** The roads an off-route reroute avoids are always the jams of
  the latest check — never the stale jams from when the route was planned.
- **Car reroutes are planned afresh.** Stock steered a reroute back onto the old route 10 km
  further on and kept the rest, so a faster road taken instead (a tunnel) was never found.
- **Traffic candidates never block navigation.** A real reroute is not kept waiting behind traffic
  calculations, and they no longer spin the car’s loading circle or pause voice guidance.

### Route chooser

- **Every route ranked by its time with traffic** — the plain fastest and the shortest included —
  the fastest first and preselected. A traffic variant slower than the plain route is left out;
  near-duplicates merge into the faster one.
- **Clearer labels:** “Fastest”, “Around jams”, “Around jams and long slow traffic”, “Around all
  slow traffic”, “Shortest distance”. The traffic part reads “traffic 0 min”, “traffic +3 min” or
  “traffic +7 min, 2 jams”; the top strip adds “times include current traffic”.
- **Stable plans from a standstill.** A phone standing still still reports a heading, and a route
  starting against it paid for a U-turn, so plans from home varied. The heading now counts only
  above 7 km/h.

### My driving speeds

- **55 sliders** in 白い熊 UI → My driving speeds, one per road type and posted limit, with tunnels
  separate (motorway, trunk, primary, secondary, tertiary, unclassified, residential, living and
  service roads, ramps), in 5 km/h steps; 0 keeps OsmAnd’s own speed; a long press resets a row to
  its preset. Limits without a row of their own are interpolated between the type’s rows.
- **Used by the router itself:** injected as speed rules ahead of the profile’s own in each car
  calculation, so both route choice and the arrival time follow them. Such calculations use the
  full search (the precomputed network knows only stock speeds).
- **The Travel speed screen moves here for the car.** While own speeds are on, its rows are greyed
  out and lead to this section, which gains: slowest counted speed (default 5 km/h; stock’s 50 lifted
  every slower road to 50), speed on roads of unknown type (default 50 km/h; stock 140), and
  “Arrival time follows my recent speed” with its span (default off, so the arrival time keeps the
  traffic). The ceiling is always your fastest row.

### Voice

- **Japanese voice reads street names in katakana** — by Czech rules inside Czechia (long vowels,
  ě, devoicing, doubled letters), roughly elsewhere; “nám.”, “tř.”, “nábř.” spelled out; road
  numbers and short all-caps words kept.
- **Audio focus always given back.** Music stayed ducked after some prompts until a restart; focus
  now follows the audio that is actually playing (also for engines that render the whole utterance
  first), and a prompt that came out empty takes no focus at all.
- **No pauses inside Japanese prompts** from spaces next to Japanese text.

### Android Auto

- **3D kept on reroutes:** a route preview left in the stack no longer reframes the rerouted route
  north-up and flat.
- **Tunnels:** cell/Wi-Fi fixes hundreds of metres off are dropped on the car path too, and the
  tunnel simulation faces along the tunnel.

### Logs for tuning (on the phone, in `/sdcard/tmp`)

- **Drive log** `chizu-drive_<day>.log`: calculations with engine and timings, predictions against
  arrivals, traffic checks and bans by road name, off-route checks, car screen events.
- **Road log** `chizu-roads_<day>.tsv`: every drive, navigating or not, split into stretches of
  one road type, limit, tunnel, bridge, name and traffic colour, with length, time, average and top
  speed, and the speed OsmAnd and your own setting assumed.
- **Phone view dump** while Android Auto runs, to find the black box at the bottom of the phone.

### Fixes

- **Hamburger long press** (opens 白い熊 UI) fires 300 ms after the touch, measured from the touch
  itself; touches reached the button up to half a second late, so it took about 2 s.
- **Vehicle parameters show what was entered:** height, weight, width, length, the preset chips and
  the fuel tank show up to four decimals instead of rounding to one.

## 5.5.0+007 — 2026-10-30

Rebased onto upstream OsmAnd 5.5.0, `master` at `9f7ddb7c95` (2026-10-30), from `998211b87d` —
527 upstream commits. Fork-side behaviour is unchanged; the fork layer was carried over intact.

### Reconciled with upstream

- **Release signing and R8.** Upstream now builds its Huawei release without R8. Our release
  buildType keeps signing with the fork keystore when `keystore.properties` exists and takes
  upstream’s Huawei switch; our `androidFull` build stays minified exactly as before.
- **Black-yellow toast card.** Upstream replaced the overlay window context of toasts with the map
  activity’s own context (the application context when no map is open). The fork’s themed toast
  card now builds on that context, so it follows upstream’s fix for rejected toast windows.

### New from upstream in this base

- **Navigation:** route recalculation prompts are announced less often during a deviation and reset
  once the route is followed again; a recalculated route’s direction is also checked 100 m ahead;
  routing data keeps updating while off the route; the start heading is passed to BRouter.
- **Android Auto:** launcher suggestions from navigation history; Map mode is saved on selection.
  The fork’s “open straight into Free ride” start is kept.
- **Map:** smoother panning, no zoom jumps after pinch-to-zoom with the magnifier, track arrows drawn
  once per colour, the track menu keeps tracks and chart points in the visible part of the map.
- **Search:** the spatial search moved to OsmAnd-shared, matches POI categories in the map language
  and the local languages, and shows only addresses on the address tab; phone numbers are formatted.
- **POI and widgets:** POI filters hide values with no places nearby; additional values read
  “Name: value”; Glide ratio widgets gain a Mode setting and Average vertical speed; widget settings
  dialogs survive rotation; speed charts show zero speed.
- **My Places, media, elevation:** rotating direction arrows in track lists, multi-select in the
  Tracks quick action, an “Original” POI icon for new favourites, EXIF time fixes, much faster
  elevation from Terrain maps, and native routing memory budgets for 1–2 GB devices.

## 5.5.0+006 — 2026-10-29

Base unchanged (OsmAnd 5.5.0, `master` at `998211b87d`). Fork-side only.

### 渋滞回避 — route choice around traffic jams

Stock routing ignores traffic, so a route went straight through streets the Google traffic overlay
showed red. 地図 now reads that traffic itself and routes around it, offline.

- **Traffic sampling.** A car route is sampled every 15 m (20 m kept clear of each junction) on
  Google’s `m,traffic` tiles at z15, styled to show nothing but the traffic lines. Each pixel is
  classed in HSV as green, yellow, red or dark red; the search looks right of the line first,
  where two-way traffic is drawn. A segment is graded by majority of at least three samples.
  Tiles are cached for 2 min, so the candidates share them.
- **Route candidates at planning:** avoid red; avoid red and long yellow (runs over 300 m); avoid
  red and all yellow — each ranked by traffic-adjusted time (yellow 25 km/h, red 10 km/h, dark
  red 5 km/h), with one refinement pass for jams a detour runs into itself. Then the plain
  shortest route (no bans), then the plain fastest at the bottom, labelled as ignoring traffic.
  Routes sharing more than 85% of their length are merged; with fewer than two left there is no
  chooser. The first 400 m and last 200 m are never banned.
- **The router takes bans per calculation.** Jammed road ids are injected as impassable into each
  calculation’s own router copy, never the shared configuration; the chosen route’s bans persist
  for off-route recalculations and clear when the route ends. The shortest candidate runs with
  `short_way` and without HH routing.
- **Chooser:** a card per route in the pull-up (colour swatch, label, time, distance, ETA, time in
  traffic), with “Checking traffic…” while the candidates calculate; the current route stays
  usable and Go works at once.
- **Map drawing:** every candidate is drawn at once — the selected one in its colour with a black
  casing, the others thinner and translucent in their own colours, all on a soft dark halo. The
  map frames all of them. Tapping within 24 dp of a line selects that route.
- **Calm preview map:** the road style switches to Pale while a route is previewed and goes back on
  Go, cancel or leaving the map — or on the next start, after a crash mid-preview.
- **Stats strip:** a shaded strip under the status bar shows the selected route’s time, distance,
  arrival time and time in traffic, visible with the pull-up minimised.
- **Rotation in preview:** two-finger rotation works in route preview even in north-up mode, and
  the compass button appears there to turn the map back north.
- **Reroute offers while driving:** every few minutes the next 40 km are re-sampled; a new red jam
  is costed against a detour and, if it saves enough, offered as “Avoid jam on <street>: −N
  min?”. No answer within 20 s counts as no, and a declined jam is not offered again for 10 min.
- **Settings:** a new Traffic section on the 白い熊 地図 page — on/off (off by default), route
  chooser on/off, re-check interval, minimum saving, long-yellow threshold. Exported with the rest
  of the fork’s settings.

### Google tile requests no longer identify the phone

Map tiles were fetched with the app’s full version string as User-Agent — unique worldwide, so it
linked every Google tile request across IP changes — and the traffic overlay URL was plain http.
Requests to Google hosts are now upgraded to https and sent with a generic mobile-browser
User-Agent, no Referer and no HTTP cache. Other tile sources keep the identifying User-Agent their
usage policies ask for.

## 5.5.0+002 — 2026-10-13

Base unchanged (OsmAnd 5.5.0, `master` at `998211b87d`). Fork-side only.

### Map downloads work again: an ASCII User-Agent

Maps & Resources → Updates → **Update all** started every map and downloaded nothing. Each item
ended in `I/O error: File was not fully read`. The storage folder and All-files access were fine,
and so was the network.

- **The cause:** every request sent the app's display name as its HTTP User-Agent —
  `白い熊 地図 5.5.0+001` — and `download.osmand.net` answers a non-ASCII User-Agent with
  **HTTP 400**. `DownloadFileHelper` retries a non-200 response without logging it, then reports
  only that the file was not fully read. Reproduced against the live server: the same request with
  an ASCII User-Agent is redirected to a mirror and gets `206 Partial Content`.
- **The fix:** a new `Version.getUserAgent` returns `shiroikuma-chizu <version>`. All seven
  User-Agent call sites use it: map downloads, the shared `AndroidNetworkUtils` requests, OSM
  editing, OSM notes, online routing and Nominatim search. The name shown in the app and the
  `osmandver` URL parameter are unchanged.

## 5.5.0+001 — 2026-10-13

**Rebased onto OsmAnd 5.5.0** (`master` at `998211b87d`, from `7c597b19bd` — 1,826 upstream
commits). All 47 fork commits carried over; the build counter restarts at `+001`.

### What 5.5.0 brings from upstream

- **Spatial search** finished and on by default: street, city and POI combinations, “did you mean”
  for typos, per-language abbreviation rules; address lookup unified into one service.
- **Routing**: boat routing along fairways and open water; better alternative routes and shortcut
  corrections in fast routing; a native memory budget that stops a calculation before it runs out.
- **Navigation**: lane guidance where `turn:lanes=none`, directions for intermediate points,
  follow-track fixes; a travel-speed screen whose ETA can follow the measured average speed;
  Google Assistant / Gemini actions (`geo.action:`).
- **Plugins**: OsmAnd AI Connector, Panoramax street-level imagery, a Media tab in My Places, a BLE
  power-meter sensor, AIS on Material 3 with NMEA as a location source.
- **Map**: dashed and dotted track lines, folder default styles, per-track show/hide quick action;
  coordinate-grid formats; uphill contour labels; 3D buildings out of the SRTM plugin.
- **Android Auto**: a car-only day/night map mode, the separate car map magnifier back, leak fixes.
- **Storage**: a “Visible external storage” option; a folder that cannot be written is refused with
  the reason, and a failed move is no longer reported as success.
- **Platform**: compile/target SDK 36, AGP 8.10.1, Gradle 8.11.1; much of the core mirrored to
  Kotlin Multiplatform; Material 3 dropdowns and date picker; ~500 translation updates.

### Android Auto opens straight onto the map

- **The session opens in Free ride**, not on the destinations menu. The menu is pushed underneath,
  so the map's list button still brings it back. With a route already calculated, the session goes
  straight to navigation instead of offering “Continue navigation”.
- **The menu stays up when asked for.** 5.5.0 added a switch from the menu to Free ride after 15 s
  above 5 km/h (#25783), re-armed every time the menu resumes. Since the session already starts in
  Free ride, reaching the menu means it was wanted; the switch is not armed.

### The car map stays 3D

The car map could drop to flat 2D mid-route — after a recalculation, a lost fix, or the offscreen
renderer being set up again from the per-profile saved angle — and stay flat until the 3D button
was tapped. `SurfaceRenderer` now treats 2D as something only the 2D/3D button may choose: any
other arrival at the flat angle is tilted back to the zoom's 3D angle after 0.4 s, and the renderer
set-up checks the angle it starts from, so every session begins in 3D.

### Nothing goes to osmand.net on its own

5.5.0 uploads crash reports (ANR and native traces, logcat, a heap and state summary) to
`osmand.net/api/crash-report` and logs `screen_open` usage events for `submit_analytics`. A single
switch, `ChizuTelemetry.DISABLED`, turns off:

- the crash-report upload, and the “send the crash report” sheet after a crash;
- the usage-analytics upload, and the periodic prompt asking to opt in.

Crash logs and the local analytics database stay on the device; Help can still email a crash log by
hand.

### Carried through the rebase

- **Storage folder**: upstream's new write check explains a refused folder in a dialog; the fork's
  All-files-access prompt now runs inside that check, first, when the grant is the reason.
- **Position marker**: still the yellow 2D icon with a black border, keeping upstream's new
  broken-model reset.
- **Flashes**: the black-yellow card now draws on the display context upstream moved toasts to.
- **Car screens**: the black-yellow actions and icons applied to upstream's new header layouts.
- **Walk pictures**: the night-mode override kept on upstream's new night-mode call.

## 5.4.0+042 — 2026-09-10

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

Measured across 白い熊's two phones with both attached: a backup taken on the old one, restored onto
the new one, and the result compared preference by preference against its source.

### Every preference travels, because the stock export drops some without saying so

OsmAnd's settings export omits preferences, and it fails **silently** — one it skips is
indistinguishable from one that was never set. The proven casualty was a built-in profile's **name,
icon and colour**: `ProfileSettingsItem`'s writer skips every id in
`ApplicationModeBean.getAppModeBeanPrefsIds`, because those ride in `items.json`'s `appMode` bean
instead, and for a built-in mode that already exists on the target the bean does not put them back.
The car profile, named *Driving* with its own colour, arrived unnamed.

There was no reason to think that was the last of them. `writeToJson` skips a preference unless
`isSetForMode` finds it in the mode's own file; `isExportAvailableForPref` drops every non-shared
global; both gates are upstream's to move at any sync.

- **`chizu_prefs.json` carries the preferences verbatim** — every key in OsmAnd's global preferences
  file and in each application mode's file, with its type, rather than a curated list of the ones
  that seemed to matter. A few tens of kilobytes against an archive whose whole point is that it is
  small.
- **Applied after the stock import, from the main thread.** `GlobalSettingsItem`'s reader does not
  write where it is called: it posts to the main thread and returns, so the stock import can report
  *finished* with its own writes still queued. Anything written earlier would be overwritten after
  the import claimed to be done. Posting the snapshot to the same thread puts it behind that queue.
- **Merged, never clearing.** Every key in the snapshot is written; keys the target has and the
  source did not are left alone. Nothing may be lost on a transfer, and clearing the files first
  could only ever lose something.
- **Two files are deliberately excluded.** `chizu_exim` is device-local by definition — the backup
  directory's SAF tree URI, which is a per-install grant meaningless elsewhere, and the automation
  token, which has no business travelling. `chizu_ui` already travels as its own sidecar under the
  category 白い熊 ticks for it; carrying it here as well would put it in the archive of a caller who
  deliberately left that category out.

Hand-added raster tile source definitions were never affected and continue to travel in
`map_sources.json` — verified byte-identical on both phones.

### A restore no longer leaves the app reading the folder it came from

The Main storage folder was written to disk and left to take effect at the next app start. A live
process therefore carried on reading the directory it had been started with — where the only map is
`World_basemap_mini.obf` — while tracks and favourites still drew from the restored pointers. The
result looked exactly like a map that had lost its data.

- **`applyStorageJson` now calls `OsmandApplication.setExternalStorageDirectory`**, which is what the
  storage settings screen calls when the folder is changed by hand: it writes the preference,
  refreshes the cached path and resets the resource manager's store directory, so the app stops
  reading the old path at the moment of the restore rather than at the next start.
- **The import ends by checking.** Rather than trusting that nothing disagreed, it asks the app
  where its writes actually go (`getAppPath`) against where they were configured to go, and moves it
  when those differ — re-indexing in the background. This is exactly what
  `ChizuStorage.unreachableStorageFolder` exists to answer, and a restore is the moment for it.
- **It declines to move onto an unreachable folder.** If the configured one is not writable the app
  is on its fallback for a good reason — normally a missing All-files grant, which no backup can
  carry — and forcing it would trade a working fallback for a broken path.

### Dialogs have an edge of their own

On this palette a dialog had no boundary. Upstream paints the panel dark grey over a lighter map, so
the dim alone reads as an edge; ours is black on black, and the Map source list appeared to float
with nothing marking where the dialog began or ended.

- **Every alert dialog takes a yellow-stroked window background**, rounded to the same radius the
  what's-new card has drawn itself since the fork began — so the dialogs are one shape rather than
  one rounded panel among square ones.
- **Wired into both theme paths, which is what makes it visible at all.** Upstream sets
  `alertDialogTheme` only on the `*.NoAnimation` variants of its two themes, and
  `OsmandApplication.applyTheme` reaches those only when a profile has `do_not_use_animations` on.
  Wiring only where upstream already points would have given the border to every profile except the
  one that asked for it.
- **The border colour is its own name**, not a reused divider, so that recolouring dividers in the
  theming page cannot silently erase the outline of every dialog in the app.

### The release notes in yellow

The what's-new dialog on first launch came up with upstream's near-white title and body on the
fork's black card. Material paints a dialog's title and message straight from the theme, so the
fork's colour overrides — which reach only what goes through `ColorUtilities` — never touched them.
The fork's alert-dialog theme now sets `textColorPrimary` and `textColorSecondary`, and
`WhatsNewDialogFragment` also colours its own title and message beside the buttons it already
coloured. Its AppCompat title id is resolved by name at runtime, since a compile-time reference to
another library's internal id is the kind that breaks on the next dependency bump.

## 5.4.0+039 — 2026-09-08

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### A 地図 backup carries the pointers, not the shared folder

Main storage on 白い熊's phones is `/storage/emulated/0/〇/[60] 地図` — a folder that lives in a tree
already carried between machines by its own means. Its files are not this app's to back up, and
copying them made the archive **4.3 GB across 24,953 entries**, of which 24,856 were cached raster
tiles. Restoring it wrote a second copy of a tree the target phone already had.

- **The export drops file-backed items when the folder in use lies outside this app's own
  directories** — every `.obf`, wiki, srtm and geotiff, the colour palettes, the tile caches and the
  tracks: 69 `FILE` items and 6 `GPX` in that archive. What travels instead is what is genuinely
  ours: settings, profiles, quick actions, favourites, search history, the 地図 UI sidecar, and
  `selected_gpx` — the pointer saying which tracks are drawn. On the far side those pointers find
  the files already sitting in the shared folder.
- **Decided from where the resources are now, not from the configured storage type.** Those two
  disagree in exactly the case that matters: with Main storage set to a shared folder but All-files
  access missing, the type still reads SPECIFIED while the app has already fallen back to a private
  directory and is genuinely working there — where its files *are* the only copy and *do* belong in
  a backup. The test compares the directory actually in use against every private root the platform
  gives the app.

### The Main storage folder itself, which no backup had ever contained

`general_settings.json` carries `media_storage_type` and `media_storage_manual_uri` — but those are
the setting for photo and video **notes**. Main storage lives in `external_storage_dir_V19` and
`external_storage_dir_type_V19`, raw preference keys rather than registered `OsmandPreference`s, so
the stock exporter never walks them.

- **The folder now rides in a `chizu_storage.json` sidecar entry**, restored through
  `setExternalStorageDirectoryV19`. Without it a restored phone came up on whatever
  `initExternalStorageDirectory` chose on its first run — normally `Android/data/…/files` — and
  every restored pointer resolved to nothing: six tracks present, none drawn.
- **It travels regardless of the 地図 UI tickbox.** It is not a UI preference, and a correct restore
  must not depend on remembering to tick something. The export re-zips whenever there is a folder to
  record, not only when the sidecar was asked for.
- **Restored without checking the folder exists**: on a phone that has not been granted All-files
  access the folder is unreadable and would fail an existence test while being perfectly present.

### Fifteen minutes of silence in the middle of every import

`applySidecar` looked for two small entries with a `ZipInputStream`, which has no index and can only
walk an archive from the front, inflating everything it passes.

- **`ZipFile` instead — the central directory, not a full decompression pass.** Measured on the
  phone at **15 minutes 17 seconds of one core at 100 %**, silent, uncancellable, before the stock
  import had begun; the 15-minute import bound only ever covered the stage *after* it, so the
  timeout fired on work that had barely started. It is also the correct reader: a local file header
  may omit the UTF-8 name flag the central directory sets — OsmAnd's own export does exactly that
  for the `favorites-*.gpx` entries — so a stream reader saw those names as mojibake.

### Every exit from the data door answers

Two paths stopped without a word, leaving a caller to burn its ten-minute watchdog and report that
this app had gone quiet.

- **The 60-second reaper** that reclaims a descriptor whose service was never delivered now sends
  `ERROR:the data service was never delivered`. The reply address travels with the descriptor so it
  can answer under the right job id.
- **The early return for an already-drained job id** answers instead of calling `stopSelf` silently.
- **One shared sender** for both, so the reaper's answer cannot drift from a normal one.
- **The progress label reached nobody.** It travelled as `text` where the contract says `result`, so
  every stage line was discarded on arrival — a long import showed an unmoving byte pair and nothing
  else. Sent under both names now.

### Progress that climbs

- **A five-second heartbeat for the whole import**, because a caller treats an app that is both
  silent and burning no CPU as dead — and the stock import is exactly that shape for minutes at a
  stretch, being two AsyncTasks that report nothing.
- **It reports bytes that have landed**, read off the archive's entry table up front and summed from
  the destinations each beat, with the file being written named. Clamped to a high-water mark so it
  can never fall — a falling count is read as a deliberate "second pass" marker — and every failure
  path falls back to the standing figure rather than skipping a beat. A proxy, not a measurement:
  some settings items are preferences and never appear on disk.

### What is offered is what can be delivered

- **`LIST_CATEGORIES` omits a category whose files cannot travel** rather than marking it off. "Off"
  means *not recommended*, which a caller may legitimately override — and ticking Maps then promised
  a backup this app would not perform. A group heading goes when nothing under it survives.
- **`describe()`'s `contains` follows the same test**, so a caller counting the header against an
  export cannot report "all 7" for an archive holding three.
- **The Export / Import panel greys those rows**, unticked and disabled, under a line naming the
  folder they actually live in.
- **An export that would carry nothing says so** instead of writing a sidecar nobody asked for and
  reporting it as *n* categories.

### The permission no backup can carry

- **The map screen asks for All-files access on start** when the configured Main storage folder is
  out of reach, going straight to the system toggle with a toast giving the reason. The grant is an
  app-op, not a runtime permission, so no restore contract can supply it — a freshly restored phone
  came up configured for a folder it could not open and said nothing at all.
- **A clean-phone restore never fails for want of it.** The archive now carries nothing that needs
  storage permission to land.

### Packaging

- **No Google Play Billing components.** The library arrives transitively through upstream's
  purchase code and contributes `ProxyBillingActivity` and `ProxyBillingActivityV2` to the merged
  manifest, which 白い熊 応用管理 lists as trackers — Play-store plumbing in an app that is
  sideloaded, has no Play install to talk to and sells nothing. Removed in the flavour manifest
  rather than by dropping the dependency, so an upstream rebase does not have to be re-reconciled.

## 5.4.0+029 — 2026-09-04

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### 保存復元: the token becomes optional, and a data door that knows its caller

Contract v2. The token was a 48-character secret 白い熊 pasted from this app's settings into the
caller's, and a pasted secret cannot survive a wipe — which is fatal for the case the family now
exists to serve: 応用管理 restoring apps *and their data* onto a clean phone, where nothing has been
configured and nobody has pasted anything. A gate that only works once the phone is already set up
is no gate for setting the phone up.

- **The switch ships on, the token became optional.** `automation_enabled` now defaults **true** and
  a new `automation_require_token` defaults **false**. Both checks live in one
  `ChizuAutomation.refuse()` returning null-to-proceed or the exact `ERROR:` line, and every action
  routes through it — the export receiver, the track receiver, and the cancel branch that used to
  test the token inline. **A token sent to an app that does not require one is ignored, never
  refused**: tokens outlive the setting they were pasted for, and refusing them would turn one
  switch being turned off into half a batch mysteriously failing. `OPEN_TRACK` stays outside the
  gate, as it always was.
- **The three flag writes are `commit()`, not `apply()`.** The gate **fails open** now that the
  default is true: a lost "turn this app off" does not fall back to off, it falls back to **on** —
  and the caller force-stops this app with a `SIGKILL`, which runs no shutdown hook for a queued
  write to finish in. Turning the app off is the one action 白い熊 has to shut a sister app out.
- **New data door: a `ContentProvider` at `<pkg>.automation`**, exported with no permission,
  answering `describe` / `export` / `import` / `cancel`. A broadcast cannot tell you who sent it,
  and the caller supplies the destination — so the door that moves data identifies its caller from
  the framework instead: **exact package name** (never a `shiroikuma.` prefix, which is not an
  identity — any sideloaded app may take one, making a prefix check strictly weaker than the token
  it replaces), **the uid as the kernel reports it** rather than as the caller declares it, and a
  **pinned signing certificate**, since whichever caller package is absent from a device is a name
  anyone can take and a clean phone is precisely where not everything is installed yet. Refusals
  are returned, never thrown across the binder.
- **The payload is a file descriptor the caller opens** — not a path, not a `content://` URI. A
  backup is not a stable directory while it is being assembled, its encryption and its
  `checksums.txt` are built per file the caller knows about, and a file dropped in from outside
  would sit in plaintext inside an encrypted archive and go unverified rather than
  verified-and-failing. A descriptor is also a capability that **expires when it is closed**, which
  is the property the walk contract's URI grants could not give.
- **`import` exists only on the provider.** It never gets a broadcast action: an import overwrites
  this app's data, and the automation receivers are exported without a permission, so an import
  there would let any app on the phone wipe 地図.
- **`ChizuAutomationDataService`** runs both directions as a `dataSync` foreground service. It goes
  foreground **before any early return** — once `startForegroundService` has been called the
  platform requires it whatever the service then decides, so a caller retrying with a stale job id
  would otherwise kill the very app it is backing up — and drains the descriptor handover **in the
  same `finally`**, so a refused start cannot strand a caller's descriptor held open. An import is
  **spooled to a temp file**, never read into memory, because a 地図 archive can carry downloaded
  regions.
- **`flushPreferences()` before an import reports success**, committing `chizu_exim`, the theme
  prefs, `OsmandSettings`' global file **and every `ApplicationMode`'s file**. The caller
  force-stops this app the instant it hears success — it has to, since a live process writes its
  cached preferences back out at orderly shutdown and would silently undo the import — and a
  `SIGKILL` runs no shutdown hook, so anything stock OsmAnd still had queued would die with the
  process.
- **`ChizuProgress`**: the progress sender extracted from the export receiver and parameterised
  rather than copied, so the data door reports in the same §3 shape with the job id as its
  correlation id, instead of a second implementation drifting apart from the first.
- **`<queries>` now names both `shiroikuma.jiyusagyoban` and `shiroikuma.oyokanri`.** It named
  neither — so the reply broadcasts of the walk round trip, proven end to end on `+028` and called
  done, had been resting on the package visibility Android grants **implicitly** after a prior
  interaction. That holds right up until it does not, and it would have presented not as an error
  but as the map request simply going quiet. The dependency on an accident is now gone.
- Three `<meta-data>` entries (`contract` 2, `format` 1, `min_format` 1) let 応用管理 decide whether
  this app can be backed up **without waking it**, which matters because a frozen app cannot be
  asked anything.

**Known limit:** `describe` reports `"requires_launch_first": false`. The data service waits on
`isApplicationInitializing()` before it collects or imports, which is the right construction, but a
restore onto a *never-launched* package has not been measured. If one lands wrong on a fresh
install, that field is the first thing to flip.

## 5.4.0+028 — 2026-09-04

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### 歩行記録: the hand-over in content URIs, so neither app needs a shared folder

自由作業盤 moved its whole workout archive into its own database, so that everything is covered by
the app's own export/import. With it went the directory the two apps met in —
`/sdcard/〇/[666] 私資料/[666][147] tracks`, of which only the 288 KB of raw band data was
irreplaceable; the GPX and the pictures were both derived. Neither side has a path to name any
more, so the contract takes content URIs, granted per request and revoked after.

- **`IMPORT_TRACK` accepts `gpx_uri`**, a `content://` URI read through the ContentResolver, in
  precedence `gpx_uri` → `gpx_data` → `gpx_path`. **`EXPORT_BASEMAP` accepts `out_uri`** in place
  of `out_path`, written with `openOutputStream(uri, "wt")` — write-and-truncate, so a shorter
  picture cannot leave a tail of the one before it.
- **New: `gpx_out_uri`, `thumb_out_uri`, `map_out_uri`** — where the caller wants each artefact
  put, if it wants it at all.
- **URI mode.** Any URI extra puts the request in it, and then nothing reaches shared storage:
  `out_dir` is read and discarded, and an artefact is produced **only** where the caller named a
  URI to put it. Naming no picture is an ordinary request, not an empty one — since 自由作業盤
  caches one tile-block cutout per neighbourhood and strokes every route that crosses it, the
  usual import now files and measures a walk and renders nothing at all.
- **`out_dir`'s default was the trap.** It is not merely a parameter: absent, it falls back to the
  very directory 自由作業盤 retired, and `mkdirs()` would put it back. URI mode never reads it.
- **The path form is untouched**, so neither app had to ship first.

### Read at delivery, because a broadcast's grant does not live long enough

`gpx_uri` is read inside `onReceive`, before the worker thread starts and before the init wait,
while the caller's grant is youngest. It has to be: the receiver goes async and a cold-started 地図
waits up to 180 s for the app to initialize before it looks at anything, which is far past the
broadcast a flag-scoped grant is tied to. For the same reason the caller's own grant must be an
explicit `grantUriPermission` rather than intent flags. A `SecurityException` on the read is
reported as `cannot read gpx_uri: no read grant for this app` rather than surfacing raw, because
that failure otherwise reads as a FileProvider path problem and is not one.

### What a URI costs: the rename into place

`EXPORT_BASEMAP` writes a file beside itself and renames it, so nothing under the real name is ever
half a picture. A URI cannot be renamed. The bitmap is therefore rendered whole in memory and only
then written, but past the moment the stream opens **only the reply says whether the bytes are
complete** — on anything but `OK:` the caller must discard what is at the far end. 自由作業盤
answers for that at its end: `out_uri` points at a temp file of its own, committed to its database
only on `OK:`.

### Replies

The field count is unchanged. A destination comes back under the name of the form it took —
`gpx_path`/`thumb_path`/`map_path`, or `gpx_uri`/`thumb_uri`/`map_uri`, or `out_uri` — and the
family that does not apply is present but **empty**, so a reader never has to tell "not produced"
from "extra not sent". `zoom` and `map_detail` come out of the render, so with no picture asked for
they are empty rather than a `0` that would read as a real zoom. `stored_path` and every
measurement, `active_time_s` included, are untouched.

Both refusal strings are **reworded deliberately**: `no gpx: pass gpx_uri or gpx_data` and
`no out_uri or out_path`. 自由作業盤 matches the previous wording to tell 白い熊 that the installed
地図 predates this contract, so those exact strings had to stop being reachable here.

## 5.4.0+027 — 2026-08-31

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### 歩行記録: the map under a tile block, so a walk needs no picture of its own

`IMPORT_TRACK` renders one picture per walk. Most of 白い熊's walks are the same few streets over
and over, so that is dozens of near-identical 2.5 MB pictures of one neighbourhood — and each also
becomes a permanent entry in this app's list of tracks, put there by an automation rather than
chosen. The new action renders the **area** instead: 自由作業盤 caches the cutout once and strokes
every walk that fits inside it locally, so a hundred walks around one neighbourhood cost one map
and no library entries. `IMPORT_TRACK` is untouched and is still the right call for "show me this
one walk in 地図".

- **`shiroikuma.chizu.action.EXPORT_BASEMAP`**, on the same exported receiver, behind the same
  switch and the same 24-byte token. Takes `zoom`, `tile_x`, `tile_y`, `tiles_w`, `tiles_h`,
  `tile_px`, `out_path` and `night`; writes a PNG of the map under that tile block and nothing
  else. **No track, no marker, no library entry** — the basemap path never touches the tracks
  database or the selection helper, so that holds by construction rather than by care.
- **What it answers.** `OK:<out_path>|<width>|<height>|<map_detail>`, with each value again as its
  own string extra, plus the request echoed back — `zoom`, `tile_x`, `tile_y`, `tiles_w`,
  `tiles_h`, `tile_px` — so a reply identifies its own cutout without having to be matched up
  against the request that produced it.
- **`map_detail` is the point of the reply, not decoration.** `basemap` means only the bundled
  world map was underneath, so the caller can ask again once the region has been downloaded
  instead of caching a pale rectangle for ever and never knowing why every walk looks empty. Same
  `map`/`basemap`/`none` vocabulary, read from the same rendered-state bits, as `IMPORT_TRACK`.

### Why the request is in tiles and never a bounding box

A bounding box would let this app choose a framing, and a framing the caller did not choose is one
it cannot project onto: every walk drawn over the cutout would need a stored transform kept in step
with the pixels. `z/x/y` plus a size fully determines the geography, so both apps compute the same
extent from the same published definition and neither has to remember what the other decided.

- **The grid maps onto the renderer exactly.** OsmAnd's own tile math is already the ordinary
  slippy-map convention, and `RotatedTileBox` measures `2^zoomFloatPart · 256 · mapDensity` pixels
  to the tile — so with `mapDensity = tile_px/256`, no rotation and no float zoom, the block lands
  on the grid: centre from `getLatitudeFromTile(z, tile_y + tiles_h/2)`, size `tiles_w · tile_px`
  by `tiles_h · tile_px`, which is also the bitmap the rasterizer allocates. Nothing is auto-fitted
  and nothing is padded anywhere along that path.
- **`tile_px` rides on the screen density too**, not only the map density. Otherwise labels sized
  for a phone screen are drawn onto a 256-pixel tile and swamp it. Tied to both, it is a clean
  scale knob: ask for 512 and the same geography comes back with everything twice the size.
- **Anything that would move the geography is refused, never quietly corrected** — with the value
  and the range in the error. A cutout whose extent is not the one asked for cannot be drawn on,
  and would sit in the caller's cache for months before anyone noticed. That covers a zoom outside
  1–19, a block that leaves the world at that zoom, a picture over 3072 px a side, and an odd
  `tile_px`: the tile box centres on a whole pixel, so an odd edge would shift the block half a
  pixel off the grid.
- **The ceilings are deliberately looser than the contract asks for** — 8 tiles a side rather than
  6, `tile_px` from 64 to 1024 — so a later version of the sister app needs no build here.

### The picture takes its name only once it is whole

- **Written beside itself and renamed into place**, replacing whatever held the name before. The
  caller guards against a blank cutout by checking the file is over 1 kB, which a half-written PNG
  clears easily — and under the right name it would blank every walk in the area rather than
  failing visibly.
- **One rasterizer path for both actions.** The offscreen render moved out of the track drawing
  into a shared step, so `IMPORT_TRACK` and `EXPORT_BASEMAP` share one lock, one night-mode
  override and one `map_detail` derivation; the track is simply stroked on afterwards.

## 5.4.0+026 — 2026-08-24

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### 歩行記録: `active_time_s`, the one figure the band also measures

The import reply already carried `duration_s` (the span) and `moving_time_s`, and neither stands
against anything: the HUAWEI Band 11 Pro publishes no equivalent of either, so a disagreement
between the two devices was never a finding — only two instruments answering different questions.
Active time is the number the band does report, so it is the one place a mismatch means something.

- **New string extra `active_time_s`**, beside `moving_time_s`. The walk with its gaps taken out:
  the deltas between consecutive points summed, dropping any longer than the gap threshold and
  never bridging a segment boundary.
- **The positional `OK:` line is deliberately unchanged.** The sister app reads the named extra,
  and lengthening that line would break anything still splitting it on six fields.
- **The threshold was measured, not chosen.** The reference walk is one `<trkseg>` of 1763 timed
  points spanning 7669 s, its points a second apart, with exactly three deltas above ten seconds:
  18 s, 1025 s and 4865 s. Every threshold from 20 s to 1024 s therefore returns the same 1779 s,
  and anything at or below 15 s returns 1761 s. **60 s** sits in the middle of a plateau over a
  thousand seconds wide, far from either edge.
- **It agrees with the band, and with the other side of the wire.** 自由作業盤 computes 1779 s
  independently; the band's own figure is 1767 s. Twelve seconds apart — the kind of agreement that
  makes the three-percent distance shortfall believable as a band defect rather than a decoding
  artefact.
- **Why the obvious implementation fails.** The band's GPX has no chunk structure at all: one
  segment holds the whole day-window, pauses included. Summing per-segment spans hands back the
  7669 s span unchanged. The chunks exist only as these gaps.

## 5.4.0+025 — 2026-08-24

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only. Covers the unreleased
`+022`–`+024` builds as well.

### 歩行記録: a walk comes in from 自由作業盤 and goes out as a map

[白い熊 自由作業盤](https://github.com/ShiroiKuma0/shiroikuma-jiyusagyoban) drives 白い熊's HUAWEI
Band 11 Pro without any Huawei software, and decodes a recorded outdoor walk into a GPX. It cannot
draw a map, and should not try. This release is 地図's end of that contract: hand it the walk, it
files it as a track and hands back two rendered pictures of it — all with nothing on screen.

- **`shiroikuma.chizu.action.IMPORT_TRACK`**, behind the same switch and the same 24-byte token as
  the 保存復元 export. The GPX travels inline in `gpx_data` when it is small enough, or by
  `gpx_path` when it is not; either is accepted and the inline copy wins. Optional `name`,
  `track_id`, `folder`, `out_dir`, `thumb_w`/`thumb_h`/`map_w`/`map_h` (or a square `thumb_px`/
  `map_px`), `track_color`, `night`, `show` and `density`. Every numeric extra parses from a string
  or a number, since the sister apps send string extras only.
- **What it writes.** OsmAnd's own re-serialization of the track into `tracks/自由作業盤/<name>.gpx`
  with its row and analysis in the tracks database, selected but hidden so a shared walk never
  silently redraws the map; then the normalized GPX, a large PNG and a thumbnail into a folder both
  apps can read — `/sdcard/〇/[666] 私資料/[666][147] tracks` unless the caller names another.
- **What it answers.** `track_id`, the three paths, `map_detail`, `zoom`, and the numbers OsmAnd
  computes over the track itself: `distance_m`, `duration_s`, `moving_time_s`, `points`,
  `start_time`, `end_time`, `elevation_up`, `elevation_down`, `avg_speed`, `max_speed`. Each value
  travels twice — as its own string extra and packed into `result` behind the `OK:` — so a bridge
  that surfaces only `result` still receives everything.
- **Re-sharing corrects rather than duplicates.** The `track_id` is the path relative to the tracks
  directory; sent back, the same file is rewritten. It is canonicalized first, so a hand-written id
  carrying a leading `tracks/` or a whole stored path reduces to the same track instead of filing a
  second copy at `tracks/tracks/…`.

### The map picture, with no map on screen

- **Rendered by the legacy rasterizer**, which turns the installed `.obf` maps into a bitmap on a
  worker thread. The OpenGL core cannot: it needs a live GL surface, and there is no map view here.
- **Not upstream's `MapBitmapDrawer`.** That one asks `updateRenderedMapNeeded()` first, which
  answers "no" for a tile box it has already drawn — and then never calls back, so a repeated
  request hangs for ever. Every render here is forced, serialized on a lock, and under a timeout, so
  a request always ends in an answer.
- **Two renders, never one downscale**, because vector map labels turn to mush when an image is
  shrunk. Each size is drawn at its own zoom.
- **Legible on any ground.** Every line is stroked twice — a casing beneath the colour, black under
  a bright line and white under a dark one, chosen by Rec. 709 luma. Our yellow is luma 226 and so
  always carries a black casing, which is what keeps it readable on the palest day-style map. The
  ends carry a filled dot and its inverse, so a walk's direction reads in a 480-pixel cell.
- **Framed with air.** The zoom walks down from z17 to the tightest one at which the whole track
  still sits inside a margin, rather than grazing the edge.
- **Honest about what is underneath.** `map_detail` answers `map`, `basemap` or `none`, so a walk in
  a region with no offline map is labelled as a missing download rather than reading as a failed
  render. With no map at all the route is drawn on black, which is cheap and still recognisable.
- **Pinned to the day style.** These pictures are kept for years and shown side by side in a grid;
  one drawn after dusk under the night style would read as a broken cell. `MapRenderRepositories`
  gains a night-mode override, set for the duration of one render and cleared in a `finally` — the
  rasterizer otherwise takes day or night from the live theme with no way to ask.

### Opening a walk in 地図

- **`shiroikuma.chizu.action.OPEN_TRACK`**, a translucent trampoline activity taking `track_id`.
  A broadcast receiver has no window, and since Android 10 an app without one may not start an
  activity — so the older `SHOW_TRACK` could find the walk and never bring the map up. It was
  defeated, not incomplete. Here the calling app hands over the foreground and this activity holds
  it, invisibly, until the track is found, waiting out a cold start if it has to. No token: it does
  nothing a launcher icon cannot, and gating it would break the button silently whenever the token
  drifted.
- **The camera actually moves now.** Both paths write the walk into the last known map location,
  which `MapActivity` restores at the top of every `onResume`. Setting the camera directly does not
  survive that restore, and neither does the pending target: `onPause` blocks the animation thread,
  `onResume` spends the target at `readLocationToShow()` and only re-enables animations a hundred
  lines later, so `startMoving()` returns having done nothing and the cleared target is gone. The
  pending target is still set, for its other effect — reading it unlinks the map from the GPS fix,
  so a live recording cannot drag the view off the walk.
- **`SHOW_TRACK` stays** as the headless path, and now works whichever order the caller uses.

### Internal

- The reply plumbing moves out of `ChizuStateExportReceiver` into a shared `ChizuReplier`,
  unchanged in behaviour: one terminal reply per request, a fresh broadcast with
  `FLAG_INCLUDE_STOPPED_PACKAGES`, the ordered result set but never relied on, and never a binder.
  It now carries named extras alongside `result`.

## 5.4.0+021 — 2026-08-21

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### Android Auto: the crash on every navigation start

`+020` painted the car screen's ETA panel yellow and, in doing so, hit the one validator in the
car API that refuses a custom colour. Starting navigation in the car killed the app — every
time, sixteen fatal crashes in a single drive's crash buffer.

- **What threw.** `TravelEstimate.Builder.setRemainingTimeColor` and `setRemainingDistanceColor`
  validate against `CarColorConstraints.STANDARD_ONLY`: they accept the seven standard car
  colours (`DEFAULT`, `PRIMARY`, `SECONDARY`, `RED`, `GREEN`, `BLUE`, `YELLOW`) and reject a
  custom one outright. `+020` handed them `ChizuCar.accent()`, a custom `#FFFF00`, so building
  the trip threw `IllegalArgumentException: Car color type is not allowed: [type: CUSTOM,
  color: -256, dark: -256]`.
- **Why navigation start, specifically.** Building the trip is the first thing
  `NavigationSession` does in `startCarNavigation`, and it does it again on every
  `newRouteIsCalculated` — so the car session died the instant a route went live.
- **Why the phone kept working.** `TripHelper` only ever runs inside a car session; navigating
  on the phone itself never touched the failing code.
- **The fix.** Both colours now go through a new `ChizuCar.standardAccent()`, which returns
  `CarColor.PRIMARY`. That passes the validator, and the host resolves it from
  `ChizuCarAppTheme`'s `carColorPrimary` — the same `#FFFF00` — so the ETA still reads yellow.
  The one cost is the limitation `PRIMARY`/`SECONDARY` already carried: the host process cannot
  see the theming page's runtime overrides, so those two numbers stay at the manifest value.

`paintEstimate` is shared by the destination, current-step and next-step estimates, so the
single change covers all three.

Nothing else `+020` painted can fail the same way. In `androidx.car.app:app:1.7.0`, the version
the fork builds against, `TravelEstimate.Builder` is the **only** class in the entire library
that references `STANDARD_ONLY` — icon tints, action background colours, `PlaceMarker` colours,
`ForegroundCarColorSpan` and the navigation card background are all `UNCONSTRAINED` and keep
taking the custom accent.

## 5.4.0+020 — 2026-08-16

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### Android Auto: black-yellow everywhere the car API reaches

`+8` gave the car screen yellow glyphs and a themed flash. Everything around them stayed the
host's grey with white text, for a reason nothing had looked at: **OsmAnd declares no
`androidx.car.app.theme` in its manifest.** Without that meta-data the host resolves
`CarColor.PRIMARY` and `CarColor.SECONDARY` from its own defaults — and `NavigationScreen` was
already setting `CarColor.SECONDARY` as the background of the card behind the turn instructions,
so it was literally asking the host to pick whichever grey it liked.

- **The theme is now declared.** `chizu_car_theme.xml` defines `carColorPrimary` /
  `carColorSecondary` (and their `*Dark` variants) as our yellow and black, and the manifest
  names it. Day and night carry the same values on purpose — the fork is black-yellow either way.
- **Everything the app itself paints goes through `ChizuCar`**, which reads `ColorUtilities` and
  therefore follows the 白い熊 地図 theming page. The car host runs in its own process and cannot
  see those runtime overrides, so the manifest style carries the static defaults for
  `PRIMARY`/`SECONDARY` alone.

Themed this release:

- **The navigation card** behind the turn instructions is black instead of host grey.
- **Every action glyph is yellow** — search, compass, 2D/3D, settings, pan, my location, zoom in
  and out, on the landing screen, the navigation screen, history and tracks.
- **Filled yellow buttons**: Stop, Start, Apply, Yes / No, Allow / Cancel, both missing-maps
  buttons, the location-permission button (stock: `CarColor.GREEN`) and the purchase button
  (stock: `CarColor.BLUE`).
- **Monochrome row icons are yellow** — including the two "sort by last modified" icons that were
  still tinted upstream's OsmAnd orange, and the POI and amenity glyphs, which are drawn in the
  app's *default icon colour* and so came out **grey whenever the phone itself was in day mode**,
  regardless of what the car was doing.
- **Every row's second line is yellow** — distances, addresses, opening hours, track descriptions.
- **The ETA panel** — remaining time and remaining distance — plus the **destination pin** and the
  **`Place` markers the host drops on the map** for list rows.
- **Car flashes** carry a yellow glyph, and the Android Auto **notification** gets the accent tint
  and our own name in place of the hard-coded "OsmAnd Android Auto".

Left alone deliberately: icons whose colour carries meaning are **not** flattened to yellow — a
favourite keeps its category colour, a map marker keeps its own — and turn arrows keep
`nav_arrow` `#FADE23` with the imminent green, since that is the same drawable the in-app map
widget renders.

### What the car API does not allow, recorded so it is not retried

- **A row title cannot be coloured.** `Row.setTitle` validates against
  `CarTextConstraints.TEXT_AND_ICON`, which rejects a `ForegroundCarColorSpan` and throws. Only
  `addText` — the second line — permits colour spans, which is why the subtitles are yellow and
  the titles are still the host's white.
- **The surrounding chrome is host-drawn** with no hook: list background, header bar, dividers,
  scrollbar, and the standard `Action.BACK` / `Action.APP_ICON`.
- **Background colours must follow `ActionsConstraints` exactly**, because violating them throws
  at template-build time and takes the whole car session down — the crash loop fixed in `+8`.
  Body actions on `Pane` and `MessageTemplate` accept a background on any action, so
  `ChizuCar.filledAction` just sets one; navigation and map action strips accept one only on the
  single primary action, so `ChizuCar.primaryAction` pairs it with `FLAG_PRIMARY`. The map
  strip's four buttons therefore stay icon-tint-only — that strip has no primary action.

### Map pins landed on the driver (fix)

`MapMarkersScreen` built each row's `Place` metadata from **our own position** rather than the
marker's, so every pin the host drew for the map-markers list sat on top of the driver instead of
on the marker. Harmless while the pins were host-default and easy to miss; not once they are
themed and conspicuous.

## 5.4.0+019 — 2026-08-08

Base unchanged (OsmAnd `master` at `7c597b19bd`). Packaging only — the app is identical to `+18`.

### Build counter zero-padded to three digits

The `versionName` counter was written bare, so the APK filenames it feeds — and the release tags
taken from those filenames — sorted lexicographically instead of in build order: `+10` landed
before `+3`, burying the newest build in the middle of `~/tmp/`, of the phone's file manager, and
of the release list. Three digits fixes the order up to `+999`, which the `versionCode` multiplier
(`base * 10000 + N`) had already capped it at.

- **`versionName` is now `<base>+NNN`** — this release is `5.4.0+019`, and the APK is
  `shiroikuma-chizu_5.4.0+019_arm64-v8a.apk`.
- **`versionCode` keeps the plain integer** (`53990019`): padding is a text convention, and the
  code has to stay numeric and monotonic. `BUILD_NUMBER` in `gradle.properties` stays plain too, so
  the `buildApk` auto-increment is untouched.
- **Nothing already published was renamed.** Builds up to `+017` keep their unpadded tags and
  filenames. Padded names sort before the older unpadded ones for a while; that settles as the old
  builds age out.

## 5.4.0+18 — 2026-08-08

Base unchanged (OsmAnd `master` at `7c597b19bd`). Fork-side only.

### Legible content on the yellow accent (fix)

Stock OsmAnd uses one color — `active_buttons_and_links_text_*`, a near-white `#ebebeb` — for two
different jobs: content on the **app bar**, and content on the **accent fill**. Upstream those
agree, because upstream's app bar is dark grey and its accent is orange; near-white reads on both.
They cannot agree here. Our app bar is `#000000` and needs light content, while our accent is
`#FFFF00` and needs dark content. Every accent-filled button in the app was therefore drawing
near-white text on yellow — the trip-recording **Start** button being the one that made it obvious.

- **The two roles are now separate resources.** `active_buttons_and_links_text_*` keeps the app
  bar, untouched, so all ~40 toolbar call sites behave exactly as before; a new
  `chizu_on_accent_dark` / `chizu_on_accent_light` carries the accent fill, exposed to layouts as
  `?attr/chizu_on_accent`.
- **The on-accent color is derived, not fixed.** Since the accent is user-settable in the 白い熊
  地図 theming page, hard-coding black would break the moment a dark accent was chosen.
  `ChizuTheme.contrastOn()` picks black or white from the WCAG relative luminance of the accent,
  and the override is re-derived whenever the ACCENT slot changes. The default yellow gives black.

Fixed everywhere light content sat on the accent fill:

- the **trip-recording Start button**, and the pressed state of every button in that sheet
- **every PRIMARY dialog button in the app** — Apply, Save, Continue, Replace all — via the
  `dlg_btn_primary_text_dark` selector's resting state
- the **navigation Go button**, split per-branch so the branch that is *not* accent-filled keeps
  its light label on the activity background
- the **route statistic** and **public transport** card buttons
- the **Replace all** icon in the import-duplicates screen
- **wikivoyage** primary buttons
- **FABs filled with the accent** — quick actions, key assignments, marker groups
- the **custom-POI Show bar**, whose subtitle was separately yellow-on-yellow, i.e. invisible

Deliberately left alone, having been checked and found legible: selection-mode toolbars (they fill
with `#0E3A7C`, not the accent), snackbars (black fill), and plugin logos (already black on yellow).

Known limitation, pre-existing: a custom accent only repaints views colored through
`ColorUtilities`. XML-themed views keep the static yellow, so changing the accent does not yet
recolor those fills — only the label contrast on them follows.

## 5.4.0+17 — 2026-07-31

Base refreshed: OsmAnd `master` at `7c597b19bd` (124 commits ahead of the previous base). No
fork-side changes in this build — everything below is upstream's, carried in by the rebase, and
all 22 of our commits replayed onto it without a single conflict.

### What came in from upstream
- **Search reworked, then partly rolled back**: upstream reverted its own "Improve spatial search
  android" wholesale and rebuilt it piecemeal — POI-category search gains a frequency signal and
  zoom-tile deduplication, bounding-box clipping, a search radius raised to **400 km**, short
  region codes in the search URL, "show more" and category items in the result list, the category
  list capped at five, and client-side sorting dropped in favour of the engine's own order.
  Search results will behave noticeably differently from `+16`.
- **Native crash logs can be shared**: a new `NativeCrashHandler` and a refactored
  `FeedbackHelper`; the "Send crash log" dialog no longer interrupts active navigation.
- **A dedicated media folder** for attached media, with a legacy A/V-notes fallback — this
  reworks `AttachedMediaExportType`, which is the stock side of our `my_places.attached_media`
  backup category, so an export/import round-trip of attached media is worth exercising.
- **Wikipedia images fixed**: legacy Wikimedia thumbnail URL matching, and broken article images.
- **Sensors**: the external-sensor battery warning now fires once per connection rather than
  repeatedly; cadence data parsing fixed.
- **Nautical**: AIS rendering optimized, with stable decluttering.
- **POI**: a new `site` type, rare categories resolved at low zooms, chip-scope colors.
- **Fixes**: favourites search UI, GPX layer rendering, OSM GPX upload visibility, the
  trip-recording max-speed and slope widgets, and a simplified quick-search dialog.
- **Translations**: 54 Weblate commits across roughly 25 languages.

## 5.4.0+16 — 2026-07-31

Base unchanged (OsmAnd `master` at `d328a7693c`).

### 保存復元 — every category says whether it starts ticked (new)
- **`LIST_CATEGORIES` gained a fourth field**: each line is now `id⇥label⇥parent⇥on|off`,
  with the third field left **empty** on a group row so the fourth keeps its position. The
  field is positional and optional in the contract — absent means `on` — so nothing written
  against the old three-field reply breaks. 白い熊 自由作業盤 redraws its backup-item picker
  from this reply every time it is opened, so the starting selection is now this app's
  answer to give rather than the caller's to guess.
- **Unticked by default**: the whole `maps` group and each of its parts — standard maps,
  wiki & travel, depth data, road maps, terrain — being gigabytes of downloaded map files,
  and `resources.tts_voice` / `resources.voice`, the downloaded voice packages. All of them
  are re-obtainable from OsmAnd's own servers. Everything under `settings` and `my_places`
  stays ticked: favourites, tracks, attached media and profiles are authored and cannot be
  re-downloaded. The maps rule is structural rather than a list of ids, so an
  upstream-renamed map type cannot silently flip back to ticked.
- **The in-app picker reads the same flag**: the Export / Import panel seeds every checkbox
  from the shared catalogue instead of its own hardcoded defaults, so the sheet and the
  automation picker open on one answer instead of two.
- **An absent `items` extra** still means "the default set" — but that set is now the ticked
  categories rather than every category. Naming a group id explicitly still takes all of its
  parts, ticked or not: asking for a group is an explicit ask, not a default.

### 保存復元 — `CANCEL_EXPORT` (new)
- **A third exported action**, `shiroikuma.chizu.action.CANCEL_EXPORT`, on the same receiver
  and behind the same token, with an optional `reply_id` (absent = whatever is running, which
  is unambiguous because two exports at once are forbidden). It exists because a cancelled run
  used to carry on to the end and deliver a backup that had already been stopped.
- **Fire-and-forget**: it is never answered — not on success, not on a bad token, and not when
  nothing is running, where it is a silent no-op rather than an error or a crash. Safe to send
  at any time, including after the export it names has already finished.
- **The export it stops unwinds cleanly**: the cancel flag is polled between entries, so the
  run ends at the next boundary — never a killed process, never a thread interrupted
  mid-`write()`. It deletes the half-written archive in the very same unwind that handles
  every other failure, leaving the backup directory exactly as it found it — no short archive,
  no stray partial — and sends the one terminal reply for the original request,
  `ERROR:cancelled`, through the existing single-shot replier.
- **Reachable during a cold start**: the flag is published for the whole request rather than
  just the write, so a cancel arriving while a cold-started process is still waiting for the
  app to finish initializing — up to three minutes — lands instead of being ignored.
- **One way to unwind**: the panel's own Cancel button and the broadcast end at the same flag,
  and that path deletes the partial archive for both.

## 5.4.0+15 — 2026-07-25

Base unchanged (OsmAnd `master` at `d328a7693c`).

### 保存復元 — headless, token-gated state export (new)
- **Two exported broadcast actions**, `shiroikuma.chizu.action.EXPORT_STATE` and
  `shiroikuma.chizu.action.LIST_CATEGORIES`, carried by one receiver with no
  `android:permission` — the automation token is the gate. A sister automation app
  (白い熊 自由作業盤) can now back this app up in its one-run batch over every sister app.
- **`LIST_CATEGORIES`** answers `OK:` plus one `id⇥label[⇥parent]` line per category: the
  groups `maps`, `settings`, `my_places`, `resources` with every stock export type as an
  indented part (`maps.standard_maps`, `settings.profile`, `my_places.favorites`, …), plus
  `settings.chizu_ui` for the 白い熊 地図 theming. The caller renders it as a checkbox picker.
- **`EXPORT_STATE`** runs the very same export headlessly — no Activity, no interaction.
  `items` selects categories (absent = everything; a group id expands to all of its parts),
  `path` overrides the configured backup directory (created if missing). Directory
  precedence: `path` → the configured backup directory → `ERROR:no-directory`.
- **The reply is a fresh broadcast** with `FLAG_INCLUDE_STOPPED_PACKAGES` — EMUI will not
  reliably carry a live binder between third-party apps, so no `ResultReceiver`,
  `PendingIntent` or `Messenger`; the ordered result is set too but never relied upon.
  Exactly one terminal reply per request, guarded by an `AtomicBoolean`:
  `OK:<path>|<bytes>|<human size>|<n> categories`, or `ERROR:<reason>` —
  `automation disabled` and `bad token` reported distinctly.
- **Progress broadcasts in real numbers**, never a percentage: a display line
  (`1.20 GB / 4.20 GB`), plus structured `current`/`total`/`unit` extras and the app label,
  throttled to at most one every 500 ms with a final one at completion.
- **Automation gate in the UI**, inside the Export / Import section right under
  「Export / Import…」: an **Automation export** switch (**off by default**) and a token row
  showing `80922d8c…4c49a87c`, copying the full token to the clipboard on tap, with a
  **Regenerate** action that warns pasted copies must be updated. Token = 24 `SecureRandom`
  bytes, hex, generated lazily on first read, compared constant-time; switch and token live
  in the device-local prefs file that is never part of any export.
- **A cold-started process waits for app initialization** before collecting, so a backup
  triggered while the app is not running exports complete data.

### Export / Import (changed)
- **Family file-name convention**: every backup — from the panel as well as the automation
  path — is now `shiroikuma-chizu_<yyyy-MM-dd_HH-mm-ss>.zip`, one ZIP per run, with no
  version and no `-export` infix, so all sister apps' backups sort and read uniformly in one
  directory. The "Last export:" query still recognises the older `.osf` names.
- **One export core** (`ChizuBackup`): the category catalogue, `items` resolution, plain-file
  and SAF destinations, byte-counting progress and the 白い熊 地図 sidecar now live in one
  headless class that the panel and the receiver both call — no duplicated export logic.
- **Export progress** shows real byte counts (`1.20 GB / 4.20 GB`) through both phases,
  collection and writing, in place of the item counter; Cancel still aborts the stock task
  and removes partial files.

## 5.4.0+14 — 2026-07-25

Base refreshed: OsmAnd `master` at `d328a7693c` (328 commits ahead of the previous base —
upstream's new spatial search engine and search-history filter chips, the widget-panel
appearance revamp, solar/lunar eclipse explorers in Star Map, Android 14+ MSL altitude
handling, and more). Includes the unpublished 5.4.0+10 – +13 builds.

### Export / Import (new)
- **Everything settable, one archive** — a new Export / Import section at the top of the
  白い熊 地図 UI page replaces the stock Settings export/import rows.
- **Backup directory** (SAF folder, device-local, never itself exported): chosen inside the
  panel; the UI page reports it read-only — red while unset, yellow with the folder name
  once set — and shows the newest export's timestamp, queried on opening the page.
- **Category panel**: Maps first with the stock subcategories (standard maps, road-only,
  wiki & travel, depth, terrain, map sources), **deselected by default**, each line and the
  Maps total gaining a live size count while the panel is open; then Settings / My places /
  Resources with every stock export type — profiles, global settings, quick actions, POI
  filters, avoid-roads, favorites, tracks, OSM notes/edits, A/V notes, markers and marker
  history, search and navigation history, itineraries, rendering styles, routing files,
  online routing engines, map sources, voices, color palettes.
- **白い熊 地図 UI category**: the theming page's colors, fonts, sizes — including imported
  font files — ride inside the standard `.osf` archive as a fork sidecar entry.
- **Export**: writes the stock `.osf` straight into the backup directory as
  `shiroikuma-chizu_<version>_export_<timestamp>.osf`; live horizontal MB bar plus an
  "Items: x/y" counter; a working Cancel aborts the task and the copy, removing partial
  files and leaving the panel open. Data collection runs off the UI thread.
- **Import**: pick an archive, the selected categories are restored with duplicates
  replaced silently; the finish dialog offers Later / Restart now.
- **Close chain**: export OK and import acknowledgement close the info dialog, the panel
  and the UI page in one go; failure messages toast and leave the panel open.

### UI & theming
- **kxkb-style UI page**: 20sp/17sp bold yellow headings with text-wide underlines, 1px
  hairline separators between sections, the deep 36/72/54/90 dp indent ladder.
- **Export/Import dialogs in the fork look**: black cards with a 2 dp yellow border;
  Arcanechat-style pill buttons (black fill, yellow outline and ripple) — Cancel separated
  left, Import and Export on the right.
- **What's-new dialog** (after an app update): black card with a yellow border, yellow buttons.
- **Yellow icon** for the 白い熊 地図 UI row in main Settings.

### Fixes & behavior
- **Drawer button long-press fires promptly**: an own touch-dispatch timer triggers the
  haptic and opens the UI page the moment the long-press timeout elapses — no more waiting
  for finger-lift — and suppresses the pending drawer click.

## 5.4.0+9 — 2026-07-17

Base unchanged (OsmAnd `master` at `52d8e08df1`).

### Android Auto
- **Launcher icon now full-bleed on car screens** — black disc, yellow pin, no white.
  Car hosts prefer the legacy square mipmap PNG when one exists and inset it with
  padding on a white circular plate; the fork now ships the launcher icon
  **adaptive-only** (the five legacy `mipmap-*/icon.png` removed, like
  shiroikuma-denwa), so every host masks the adaptive icon edge to edge. On
  API 24–25 devices the launcher would show a generic icon — none in use here.

## 5.4.0+8 — 2026-07-16

Base unchanged (OsmAnd `master` at `52d8e08df1`). Android Auto release; includes
the unpublished 5.4.0+7 changes.

### Android Auto
- **Launcher icon without the white rim**: `android:roundIcon` declared, so car hosts
  render the adaptive icon full-bleed instead of insetting the square legacy PNG on a
  white disc.
- **Yellow button glyphs**: every action on the navigation screen (list, compass, 2D/3D,
  settings, pan, my location, zoom in/out) is tinted with the theme yellow via the new
  `ChizuCar` helper; colors resolve through `ColorUtilities`, so the theming page's
  overrides reach the car screen. Button chrome stays host-drawn — the car API restricts
  action background colors to primary actions.
- **Themed car flashes**: messages such as "Position not yet known" show as navigation
  alerts on the host's dark card (with a `CarToast` fallback) instead of the host's
  black-on-white toast pill.

### Fixes & behavior
- **Fixed a template-validation crash loop in Android Auto** (introduced in the
  unpublished 5.4.0+7): action background colors on non-primary actions made
  `NavigationTemplate` validation throw on every car render.
- **OpenGL renderer self-heal**: the crash loop had pushed OsmAnd's `OPENGL_RENDER_FAILED`
  counter past the auto-disable threshold, silently switching the phone to the legacy
  renderer (no 2D/3D button, degraded map). On an app-version change with the counter past
  the threshold, the fork now resets it and re-enables the OpenGL renderer.

## 5.4.0+6 — 2026-07-14

Base: OsmAnd `master` at `52d8e08df1` (5.4.0 dev line, incl. the spatial-search
backend work and the POI multi-contact-value bottom sheet).

### Identity & packaging
- App id `shiroikuma.chizu`, label **白い熊 地図** — installs side-by-side with official
  OsmAnd; the code namespace stays `net.osmand.plus` for a minimal upstream diff.
- FileProvider authority derived from the application id (`${applicationId}.fileprovider`).
- Launcher icon: yellow `#FFFF00` edge-traced pin on black (adaptive icon + legacy mipmaps).
- Fork versioning: `versionName = <base>+N`, `versionCode = <baseCode>*10000+N` — upgrades
  stay monotonic across upstream bumps; `N` resets to 1 on each new upstream base.
- Release signing from a gitignored `keystore.properties`; `buildApk` gradle task assembles
  the signed `androidFullOpenglArm64Release`, copies the APK to `~/tmp/`, bumps the counter.
- 8 GB gradle heap so the OpenGL core AARs process reliably.

### UI & theming
- **Black-yellow rebrand as default**: dark theme by default; pure-black activity, card,
  list, widget, app-bar and map-button backgrounds; yellow primary/secondary/tertiary text
  (with graded alpha), yellow default/primary/active icons, yellow dividers and stroked
  button outlines; black splash with the traced-pin logo, wordmarks removed; in-app
  wordmark string is 白い熊 地図.
- **白い熊 地図 settings page** (Settings row + long-press on the drawer map button):
  - RGBA slider color pickers with prior-color swatches and live preview, overriding any
    themed color at runtime via `ColorUtilities` — no rebuild;
  - external font import (SAF), glyph-rendered font picker, weight choice, live sample,
    applied app-wide through `FontCache`;
  - map button size, roundness and opacity sliders with preview; map text size control.
- **Themed flashes**: in-app toasts render as black rounded cards with yellow text and a
  yellow border instead of the unthemable Android 12+ system pill, and follow the settings
  page's color overrides. Android Auto car toasts unchanged.

### Map & behavior
- **Always-visible position marker**: built-in location/navigation icons are never promoted
  to OpenGL 3D models (which load from storage `models/` and the moving core snapshot, and
  can silently render nothing, leaving only the faint accuracy circle while driving); the
  crisp 2D bitmaps are used instead. Explicitly chosen `model_*` icons still take the 3D path.
- **Black marker border**: the markers' top layer (white in stock) is tinted black — the
  yellow triangle/dot is edged in black on both the yellow-road map and dark terrain.
- **Shared main storage**: declares `MANAGE_EXTERNAL_STORAGE` (as stock's own builds do)
  and routes the "directory not writeable" dead end to the system All-files-access toggle,
  so the main storage can be a shared folder — e.g. one folder of maps shared with the
  official OsmAnd install.

### Repo tooling
- `upstream-new-version` skill: proceed-gated tabular feature summary before any rebase,
  fast-forward-only `master` mirror, `custom` rebased with a pre-rebase conflict-surface
  check (files touched by both sides), build-counter reset rules, post-rebase verification
  of every customization.
- `build-apk` / delivery skills: one-command signed build to `~/tmp/` with automatic
  push to the phone (or scp fallback).
