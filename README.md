<p align="center">
  <img src="design/logo.svg" alt="WeekDish logo" width="120">
</p>

<h1 align="center">WeekDish</h1>

<p align="center">
  Recipes, weekly meal planning, shopping list and pantry, in one offline Android app.
</p>

WeekDish helps you decide what to cook this week, then turns that plan into a shopping list that already
knows what is in your cupboards. The app is available in French and English, free, has no ads and no
account: everything stays on your phone.

## Download

Get the latest APK from the [**Releases**](https://github.com/Khmarigou/WeekDish/releases/latest) page
(Android 8.0 or newer):

1. Download `WeekDish-x.y.apk` from the latest release, on your phone.
2. Open it and allow installing apps from this source when Android asks.

To be notified of new versions and install them in one tap, you can follow this repository with
[Obtainium](https://github.com/ImranR98/Obtainium): add `https://github.com/Khmarigou/WeekDish` as a new app.
Updates keep your data; you can also save everything from **Settings > Backup** at any time.

## Features

### Recipes
- Write recipes quickly: one line per ingredient (quantities and units are detected automatically), one
  numbered card per step (with an optional photo), then servings, times, tags and description.
- Import a recipe from a web page (Marmiton and other sites using schema.org data), with an editable
  preview before saving.
- Import a recipe from text (pasted, shared from another app or a .txt file).
- Import a recipe from a public YouTube, TikTok, Instagram or Facebook link, when it is in the description.
- Search the web from the app, limited to the recipe sites you choose, and import the page in one tap.
- Add a photo from the camera or the gallery.
- Scale ingredients to any number of people, with readable rounding and unit conversion.
- Manage your own tags: add, rename, merge or delete them.
- Browse recipes as a photo grid or a compact list.
- Select several recipes with a long press to delete or share them at once.
- Send, save or print a recipe as a PDF.
- Focus mode while cooking: one step at a time, screen kept on.
- Cooking timers started from the steps, ringing even when the app is closed.
- Share a recipe as a `.weekdish` file (Quick Share, messaging apps…) and open shared files in the app.

### Weekly planner
- Generate a week of lunches and dinners at random, or filtered by tags (healthy, quick, vegetarian…)
  and maximum cooking time.
- Lock the meals you like, replace or remove the others, then regenerate only the rest.
- Set the number of people per week or per meal, and swipe between weeks.
- Pick any week in a calendar, and copy a week's meals to another one.

### Shopping list
- Built automatically from the planned meals, scaled to the number of people and merged by ingredient.
- Subtracts what is already in the pantry and updates as the plan or the pantry changes, keeping your
  checked items and manual additions.
- Remove any line with undo, and put checked purchases away in the pantry in one tap.

### Pantry
- Track what you have at home, with optional expiry dates.
- Quick entry on one line ("500 g flour"), automatic merging of identical products, search, quick
  quantity changes and "buy again" to the shopping list.
- Select several products to delete them or add them to the shopping list.

### And also
- Material 3 Expressive design with light and dark themes and Material You colors.
- Hide the Planner, Shopping or Pantry tabs you don't use.
- Tablet layouts: navigation rail, recipe detail next to the list, planner week as a grid.
- Backup and restore of all data, photos included, as a zip file.
- Optional donations on Ko-fi, which unlock nothing: the app is the same for everyone.

## Privacy

All data (recipes, photos, plans, shopping lists and pantry) is stored on the device. WeekDish collects
nothing: no account, no ads, no trackers, no analytics. The network is only used to import or search for
recipes and, if the option is on, to check GitHub once a day for a new version.

## Tech stack

- Kotlin, Jetpack Compose and Material 3 Expressive
- MVVM with unidirectional data flow, Coroutines and Flow
- Navigation Compose with type-safe routes
- Room for the database, DataStore for preferences
- Koin for dependency injection
- OkHttp and Jsoup for recipe import, kotlinx.serialization for JSON-LD
- Coil for images
- JUnit, MockK, Turbine and Robolectric for tests (unit, Room, migrations and Compose UI)

Android 8.0 (API 26) or newer.

## Building

Open the project in Android Studio, or from the command line at the repository root:

```bash
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # unit, Room and Compose UI tests (Robolectric)
./gradlew lintDebug            # Android lint
```

## Support

WeekDish is a free side project. If it helps you, you can support it on
[Ko-fi](https://ko-fi.com/lucapolicastro).

## Credits

Made by Luca Policastro. Fonts: [Fraunces](https://fonts.google.com/specimen/Fraunces) and
[Nunito](https://fonts.google.com/specimen/Nunito), under the SIL Open Font License.

Claude, Anthropic's AI assistant, helped me design this app.

## License

Copyright (C) 2026 Luca Policastro

WeekDish is free software: you can redistribute it and/or modify it under the terms of the
[GNU General Public License v3.0](LICENSE) as published by the Free Software Foundation, either version 3
of the License, or (at your option) any later version. It is distributed in the hope that it will be
useful, but without any warranty.
