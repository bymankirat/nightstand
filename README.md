# Nightstand

Turns a spare Android phone into a bedside clock and smart display, a bit like a Google Nest Hub.
You can leave it at any time and use the phone normally. It never locks you in.

## What it does

- **Bedside mode:** a big, dim clock on a pure black screen with the date, weather and next alarm.
  It moves a few pixels every minute so it can't burn into the screen. Optional red night clock.
- **Dashboard:** live weather with a sky background that follows the weather and the time of day,
  your music, your calendar, alarms, battery, world clocks, Brave shortcuts and quick settings.
  Every card can be switched off in Settings.
- **Alarms:** as many as you like, with names, repeat days, snooze length, volume that rises slowly,
  vibration, and any alarm tone or song on your phone. They ring even when the app is closed or after a restart.
- **Timer, stopwatch and world clocks.**
- **Music:** works with any music app. Pick your app once; then play, pause, skip, volume,
  plus the song name and cover (after you allow "Song info").
- **Brave:** a Brave button, a Videos button (YouTube in Brave), and your own list of websites.
- **Night schedule:** switches to bedside mode at bedtime and back to the dashboard when you wake up.
  Optional bedtime reminder.
- **Screen saver:** can also show the clock by itself whenever the phone charges
  (Settings → Display → Screen saver → Nightstand clock).
- **Exit to phone** on the dashboard closes everything and gives you the normal phone back.

## Install on your spare phone

1. On the spare phone, open this repository's **Releases** page and tap **Nightstand.apk**.
2. When Android asks, allow your browser to **install unknown apps**.
3. Open the file and tap **Install**. If Play Protect warns you, tap **More details → Install anyway**.
   The warning appears because the app was built by you, not downloaded from the Play Store.
4. Open **Nightstand** and allow notifications.

New builds install over the old one and keep your alarms and settings.

## First-time setup (2 minutes)

In **Settings** inside the app:

- **Weather:** Cork is set. Search for another city, or switch on "Use my location".
  No API key is needed: the forecast comes from Open-Meteo.com, which is free.
- **Music app:** choose the app you use for music.
- **Permissions:** tap **Allow** next to anything not yet allowed. "Song info" opens Android's
  "Notification access" page. Switch Nightstand on there. Nightstand only reads what's playing;
  it does not read or keep your notifications.
- **Bedtime / Wake-up time** for the automatic night switch.

On the phone itself, for the best result:

- Keep it on the charger at night. The screen only stays on while charging (you can change this).
- Optional: Settings → Display → Screen saver → choose **Nightstand clock**, "When charging".

## Battery

Any phone with its screen on all night uses power, so it belongs on a charger. Nightstand keeps that cost low:
a black screen (black pixels use no power on OLED screens), 5% brightness in bedside mode, the clock redrawn
only once a minute, weather fetched once an hour and cached, no GPS tracking, and no background work except
alarms and the hourly weather check. Off the charger, the screen turns off normally.

## What Android doesn't allow, and what Nightstand does instead

- **Reading another app's music library:** not possible. Nightstand controls whatever is playing
  through Android's media controls and opens your music app for choosing songs.
- **Showing Brave inside Nightstand:** apps can't embed another app. Nightstand opens Brave, and
  the "Back to Nightstand" notification or the app icon brings you back.
- **Alarms if the phone is switched off:** no Android app can do this.
- **Some phone brands (Xiaomi, Huawei, OnePlus)** pause apps aggressively. If weather stops updating,
  allow "Unrestricted battery" in Settings → Permissions. Alarms are not affected.

## For developers

Kotlin, Jetpack Compose, Material 3, DataStore, WorkManager, AlarmManager (setAlarmClock),
MediaSession, a foreground service for ringing, and a DreamService. No Room, Retrofit or Play Services:
settings are a few kilobytes, and the platform's HTTP and location APIs are enough, which keeps the app small.

Build: `./gradlew assembleRelease` (Android Studio Ladybug or newer, JDK 17).
Every push to `main` builds the APK on GitHub Actions and publishes it under Releases.
