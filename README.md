# Gibber Launcher

Your own Android home screen, with Gibber Hub built in, in the approved dark design: a night
background with slowly drifting gradient circles behind frosted glass.

- **Home background:** the animated GibberCodes logo under the date line, beneath a slight dark glass (`LogoBackground.kt`, drawn natively). Its red and blue jitter. On Home the head rests on the base, its sloped edges flush with the base's and the base's lines cut away behind it. Swipe left or right on Home and the head turns under your finger, then coasts like a bearing, slowing until it settles on a corner; a flick while it still turns speeds it up or turns it back, and red and blue glitch harder the faster it spins. Swipe up and it spins three fast turns as it floats to the middle, bobbing gently, while the body drops away; tap search and it spins again up to the top; it comes back down onto the base when you return to Home; the head's red and blue turn round it with the spin, and the body's red and blue swap sides each time the head passes a corner, keeping its isometric view, and its eye snaps onto where you tap, up and down as well as sideways (the pupil shortens as it looks away, so it stays inside the eye), holds it a second, then glitches back to the centre with a red and blue flicker; every 2 to 5 seconds, when nothing has touched it, it glances about on its own. It stands still while the launcher is in the background or a full-screen page covers home.
- **One page:** Home is the only page, with no tabs, no clock and no bar at the bottom. Everything else is in My apps.
- **Home:** the date line (today as MM/DD/YY; tap it for the month and your next event in a pop-up) with two buttons at its right end: Tailscale's (lit blue while Tailscale's VPN is up, told by its 100.x address so another VPN doesn't count; off, a tap asks Tailscale to connect, so Waiting on you can reach your PC, and if it isn't up 8 seconds later it says so and opens Tailscale; on, a tap opens Tailscale) and the Talk mic, which opens your Everything channel in Claude Duet (hold it to paste the channel's link); open space where the logo stands; what's playing with no picture (tap it for the music screen) and Spotify's own icon beside it; and eight apps. Spotify isn't in My apps (Search still lists it).
- **Talk buttons:** each opens a Claude Duet channel. Home's mic opens Everything; Gibber Settings has one for app-launcher (it keeps the old Dev page's link); each game's pop-up opens its own. Hold one to paste its link.
- **Search:** the apps you use most, then your games. **All ›** opens every app.
- **My apps:** swipe up anywhere. First **Waiting on you**: the Claude Code sessions on your PC waiting for your answer (red, a question) or your look (blue, work ready), newest first, with the project, how long it has waited and what it asks, asked of the hub (its `/api/waiting` add-on) each time My apps opens and every half minute; a tap opens the session in the Claude app at its claude.ai link (a link built from its Remote Control id, not yet tried on the phone), else the Claude app. Nothing waiting, no section; the PC out of reach, a line saying so. Then every app that isn't on Home, then Games (each game's pop-up, and an Add game spot that opens Gibber Hub), with the search bar at the bottom. Swipe down or Back to close.
- **Search:** tap the search bar in My apps. Every app A to Z with the letters down the right side, the search bar still at the bottom and ready to type in. Swipe down or Back to step back to My apps.
- Words used here are in [GLOSSARY.md](GLOSSARY.md).
- **Music screen:** the song, its artist and cover (from Spotify or any player, once notification access is on) and its controls, a row of four buttons (Spotify, your speaker, your earbuds and Bluetooth), the media volume, and a bass boost (a switch and a strength). The boost is made on the phone, so it reaches any speaker, linked JBL speakers too; the curve is kept centred so volume stays even.
- **The music screen's buttons:** one row under the play controls (`Speakers.kt`): the JBL Xtreme 5 and the JBL Endurance Peak 3 earbuds (each drawn after the real thing, orange while connected), and Bluetooth. The Xtreme 5 is known by "Gabes JBL" or "Xtreme", the Endurance by "Endurance", matched against the phone's sound outputs, and by a paired device's address once Nearby devices is allowed. A tap on the speaker or earbuds opens JBL One or JBL Headphones. **Bluetooth:** a tap switches it on or off (lit when on, dim when off); holding it opens the Bluetooth pop-up (Samsung's, with paired devices and a scan, on a Galaxy; else Android's pop-up for picking where sound plays, Android 11 and later; else Bluetooth settings). Android 13 and later don't let an app switch Bluetooth off by itself, so switching off asks Android ("an app wants to turn off Bluetooth"); if the phone won't ask, the pop-up opens instead with a note saying so. Both ways need Nearby devices, asked for the first time. **Volume** (`Volume.kt`): a slider under the buttons for the media volume, with its percentage, set without the system's volume pop-up; it follows the volume keys and a speaker's own buttons, and says so if Do Not Disturb stops a change. **Battery** (`Battery.kt`): a thin ring round the speaker's or earbuds' icon (green from 50%, amber from 20%, red below), the level under it, only while that device is connected and the phone knows its level (Nearby devices allowed; Android's battery level is a hidden call, so a phone that blocks it shows no ring). Earbuds may give one level for the pair. JBL speakers may not report battery to Android at all: then there's no ring, never a guessed number.
- **Hold an app:** Move to a section, Merge, Remove from this card, Uninstall. **Hold a section's name:** edit mode, where you tick apps and remove or merge them at once.
- **Tap a game:** its pop-up, with Play, the dev server switch, Dev build, Style, Talk and older versions.
- **A game's dev build over https:** Dev build (and Play, while it opens the dev build) opens the game at the PC's Tailscale https name, its port plus 10000 (`https://gabesgalleria.tail391988.ts.net:15211` for Drift Sim), when Tailscale serves it there (`tailscale serve --bg --https=15211 5211` on the PC), so the game can use the microphone; a game not served there opens at its plain address as before. The name is the PC's own, kept with its address and the hub's port in `HomePc.kt`.
- **Gibber Hub, Gibber Settings and Ideas** are apps in the list and open full screen.
- Pressing your phone's Home button in another app brings the launcher back as you left it (music, My apps, Gibber Hub, a game). Pressing it again on the launcher goes to Home.

Built with Kotlin and Jetpack Compose. Android 8 or newer.

### Things to allow once

- **Notification access** (the music screen offers it): shows what's playing and the number badges on Home's apps. On Android 13 and later a sideloaded app's switch is greyed out ("Restricted setting"): the music screen then says to open App info, tap ⋮, choose Allow restricted settings, and try again.
- **Calendar** (tap "Show your events" under the month): shows your events.
- **Microphone** (asked the first time a game's dev build records your voice): given only to the https page the launcher opened, never the camera.

## Get it on your phone

Every push to `main` builds a new version and posts it on this repo's **Releases** page as
`gibber-launcher.apk`. A job's branch builds too, only to check it compiles; it reaches the phone once
it's merged into `main`. A commit on `main` whose message holds `[no release]` builds without posting.

**First install:** on your phone, open the newest release, tap `gibber-launcher.apk`, and install it. Then press Home and pick **Gibber Launcher** (Settings > Apps > Choose default apps > Home app on Samsung).

**Updates after that:** a new build posts a "Gibber Launcher update ready" notification (tap it to install), downloads by itself and tries to install when you leave the launcher; or open Gibber Settings and tap **Check** on the Launcher row. The launcher looks at most every half hour, when you return to Home. If GitHub's hourly limit for the API is used up, it reads the latest release's web page instead. The first time, Android asks you to let Gibber Launcher install apps; turn that on, come back and tap Check again.

The launcher and People update through one shared updater, the `:updates` module (`Updates.kt`, `Releases.kt`, `GitHub.kt`): each app says which tag and APK are its own, and keeps its own timing and words. A change there rebuilds both apps, and a push of it to `main` posts a new build of each.

Every build is signed with the same key (`signing/launcher.p12`, locked with the repo secret `LAUNCHER_KEY_PASSWORD`), so a new version installs right over the old one and keeps your favorites. Without that secret the build still runs but isn't posted as a release.

To go back to Samsung's home screen at any time, pick One UI Home in that same setting.

## Reaching Gibber Hub from the phone

The hub runs on your PC (port 5175). The launcher looks for it at `http://100.112.100.42:5175`, your PC's Tailscale address, which stays the same on any network, until you set another address in Gibber Settings. Turn Tailscale on on the phone. A hub address saved with the PC's old Wi-Fi address (192.168.1.216) is replaced by the Tailscale one.
- **Same Wi-Fi:** the hub's server has to listen on your network, not only on localhost (`HUB_HOST=lan`), and Windows Firewall has to allow the port.
- **From anywhere:** Tailscale is on both the PC and the phone, so the hub is reachable on mobile data too.

**Ideas** reads `GET /api/ideas` from the hub (`{ "ideas": [{ "key", "title", "kind" }] }`, newest first). Until the hub sends it, the widget says the ideas weren't read.
