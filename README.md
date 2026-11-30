# rocket-launch

### A Campsite Reservation System Application by `teamrocket`

Wiki can be found here: -> https://github.com/rocket-cmput301/rocket-launch/wiki

## How to Run
1. Clone the repo and open the `lem-code` folder in Android Studio.
2. Add a Google Maps API key to `lem-code/local.properties` (this file is not committed):
   ```
   MAPS_API_KEY=your_key_here
   ```
   Without it, the app still runs, but the maps are blank.
3. Let Gradle sync. `app/google-services.json` is already included for Firebase.
4. Run on an emulator or a phone with Android 8.0 (API 26) or newer.
5. On first launch, register on the Welcome screen and pick a role.

Tests (from `lem-code`):
```bash
./gradlew testDebugUnitTest          # unit tests
./gradlew connectedDebugAndroidTest  # UI tests, needs a running emulator
```

## User Roles
- **Entrant:** browses campsites, joins lotteries, books and cancels reservations, messages owners, leaves ratings
- **Owner:** creates and edits campsites, runs lotteries, sees reservations, sends announcements
- **Admin:** removes campsites, images and ratings, and reviews message and notification logs

## Main Features
- **Explore:** search, filter and map view of campsites, with details and reviews
- **Lotteries:** entrants join a waitlist; the draw marks winners and losers automatically
- **Reservations:** pick dates, book, cancel; owners can reject
- **Inbox:** saved notifications (lottery results, reservations, cancellations, rejections) with Dismiss, plus conversations
- **Profile:** personal info, profile picture, accessibility settings

## Firestore Collections
| Collection | What it holds |
|---|---|
| `users` | Profiles, keyed by device id |
| `campsites` | Campsite listings and availability |
| `lotteries` / `waitlistEntries` | Lotteries and who joined them |
| `reservations` / `bookedNights` | Bookings, and one doc per booked night to prevent double booking |
| `notifications` | Saved notices; never deleted, Dismiss only hides them |
| `messages` | Owner ↔ entrant conversations |
| `ratings` | Campsite reviews |

Images are stored in Firebase Storage.

## Important Notes
- **Device ids:** users are identified by their device id, not a login. Uninstalling the app or clearing its data gives a new id, so you have to register again (the UI tests uninstall the app).
- **Firestore rules:** the rules are in `firestore.rules` at the repo root and must match what's published in the Firebase console. Change both together.
- **Location:** the app asks for location permission for "Locate me" and nearby search.

## Project Structure
```
lem-code/app/src/
├── main/java/com/example/rl_v1/
│   ├── model/         # data classes
│   ├── repository/    # Firestore access
│   ├── navigation/    # routes and nav graphs
│   └── ui/theme/
│       ├── components/  # shared UI pieces
│       ├── screens/     # one folder per tab (explore, activity, inbox, profile, owner, admin, auth)
│       └── viewmodel/   # view models
├── test/              # unit tests
└── androidTest/       # UI tests
```
