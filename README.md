# Taxi Meter

A retro taxi meter for Android that works like the real thing. It measures distance by GPS and charges by distance when you're moving, or by time when you're crawling or stopped, with a flag fall, three tariffs and extras.

**Three looks:** a red **7-segment LED** box, a split-flap **flip board** that clacks as it counts, and a loud **arcade** style. Each has a "TAXI" roof sign that lights up when you're for hire.

## ⬇ Download

**[Download TaxiMeter.apk](https://github.com/RoaringNoodle/taximeter/releases/latest/download/TaxiMeter.apk)** (newest build) and open it on an Android phone. Needs Android 10 or newer.

Want to try it on a computer first? Open `app/src/main/assets/meter.html` in Chrome or Edge, then use **Menu → Start a test drive**.

## How the fare works

- **HIRE** starts the meter at the **flag fall** (default £3.20), which covers the first stretch (230 m on tariff 1).
- After that the fare goes up one **step** (20p) for every 110 m travelled, **or** every 23 seconds when you're slower than the **changeover speed** (about 10.7 mph), like a real meter in traffic. The meter shows **BY DISTANCE** or **BY TIME** so you can see which is counting.
- **TARIFF** switches between 1, 2 and 3 (for example day, night and holidays). A change mid-trip applies from that moment.
- **EXTRA** adds a fixed amount (default £1) per tap, for luggage or extra passengers.
- **STOP** freezes the fare. **CLEAR** gets you ready for the next hire.

Every rate is editable under **Menu → Rates**, with a live "works out at £x per mile / £y per minute" for each tariff. You can choose miles or kilometres, and £, $ or €.

The defaults are made up to feel realistic; they aren't any council's official fares. This is for fun and testing, not a certified meter for charging real passengers.

## Good to know

- The meter keeps counting with the screen off: GPS runs in the background while you're hired, with a notification.
- Each button press and GPS reading is saved as it happens, and the fare is worked out from that record. If the phone closes the app mid-trip, the fare is still right when you reopen it.
- GPS readings worse than 35 m accuracy are ignored. If the signal drops (a tunnel, say), the missing stretch is filled in with the straight-line distance once it's back.
- **Test drive** (in the menu) feeds the meter a made-up journey so you can try it indoors.

## How it's built

| File | What it does |
|---|---|
| `app/src/main/assets/meter.html` | The whole meter: fare logic, the three looks, settings, test drive. Runs in the app and in any browser |
| `TrackService.java` | Reads GPS once a second in the background while the meter is running |
| `TripLog.java` | Saves the current trip's events to a file |
| `MainActivity.java` | Shows the meter page and connects it to GPS, settings and keep-screen-on |

---

MIT © RoaringNoodle. See [LICENSE](LICENSE).
