# ModelShelf

ModelShelf is a Java desktop library for exploring AI models, datasets, benchmarks and tools. Start with 31 catalog entries, import your own metadata, and keep notes and ratings on your computer. You can compare assets, see patterns in your collection and inspect how each recommendation earned its score.

![The catalog with personal ratings, workflow status and search controls](docs/screenshots/catalog.png)

## Run locally

Use JDK 17 or 21 with a desktop display. The included Gradle wrapper downloads the build tools and dependencies on the first run.

```sh
git clone https://github.com/Jessy-Ding/modelshelf.git
cd modelshelf
./gradlew run
```

On Windows, use `gradlew.bat run`. To try the app with an isolated profile, run `./gradlew run -PdataDir=build/demo`. A clean build deletes this demo profile.

## Try a five-minute tour

1. **Browse.** Search for `BERT`, filter by category, difficulty or status, then press Enter or choose **Apply**. Click a result or press Enter on a selected row. **Clear** resets search, filters and sorting.
2. **Personalize.** Open **BERT Base Uncased**, choose **Edit Notes/Rating** and save a rating of 5. Leave personal tags empty for this example. A rating of 0 means unrated.
3. **Discover.** On a fresh profile, **Recommend** ranks **RoBERTa Base** first with 91.25 points. **View details** opens the item. The [formula and worked example](docs/recommendations.md) explain each contribution and how low ratings affect ranking.
4. **Compare.** Add two to four items with **Add To Compare**. The tab shows the selection count. Use **Differences only** to hide identical rows. [See a comparison](docs/screenshots/comparison.png).
5. **Organize.** Choose **Add To List** to create your first list. In **Lists**, switch the active list, reorder entries, or reopen an item. **Remove selected** removes one entry. **Delete list** removes the active list after confirmation. **Undo delete** restores it until **Save all lists** writes the changes to JSON. **Export CSV** writes the active list to a file you choose.
6. **Analyze.** In **Statistics**, choose the full catalog, current search results, rated or unrated items, or any of your lists. Each option shows its item count. Use **Lists → View statistics** to jump directly to the active list. See [how totals and averages are calculated](docs/statistics.md), including the [activity view](docs/screenshots/activity.png) and [sortable breakdown](docs/screenshots/breakdown.png).

| Personalized recommendations | Catalog statistics |
| --- | --- |
| ![Three ranked items with score contributions](docs/screenshots/recommendations.png) | ![Category and asset type distribution with release timeline](docs/screenshots/statistics.png) |

Screenshots use sample ratings. A fresh profile starts with no personal data. The bundled catalog contains metadata only.

## Files and imports

The default data folder is `~/Documents/ModelShelf/`. **Open Folder** opens the active folder. Personal data stays local. **Open Source** opens a catalog item's website in your default browser.

| File under the data folder | Contents |
| --- | --- |
| `user/user-data.json` | Notes, ratings, status and personal tags, saved when you click **Save** in the editor |
| `user/lists.json` | All saved lists and the order of their entries |
| `imported/imported-catalog.json` | Local catalog additions and replacements |

Use **Import Catalog** with a [JSON example](src/main/resources/examples/catalog.import-demo.json) or [CSV example](src/main/resources/examples/catalog.import-demo.csv). **Load JSON** on the Lists screen expects a saved-lists file. See the [import guide](docs/imports.md) for supported fields, duplicate IDs and removal behavior.

## Build and contribute

```sh
./gradlew clean build
```

The build produces a desktop distribution in `build/distributions/modelshelf.zip` and a [local test report](#testing). Extract the ZIP and use `ModelShelf.command` on macOS, `bin/modelshelf.bat` on Windows or `bin/modelshelf` on Linux. The distribution includes the dependencies and requires Java 17 or newer.

### Testing

Run `./gradlew test` for the full suite. The report is written to `build/reports/tests/test/index.html`. Component tests exercise Swing actions on the event dispatch thread. Window and dialog tests require a display. On a Linux server with Xvfb installed, use `xvfb-run -a ./gradlew test`.

The [application](src/main/java/app/ModelShelfApplication.java) wires Swing panels to controllers. The [services](src/main/java/service) implement ranking, statistics, search and list behavior. The [repositories](src/main/java/repository) handle JSON and CSV. When changing a calculation or interaction, include a regression test and update its example.

## Project history

ModelShelf began as a four-person Java course project. The original team built the data model and persistence, Swing interface, discovery and comparison tools, and statistics and recommendation features. This public edition continues that collaboration with a revised interface, new ranking logic and restored analytics. The team used AI assistance in development, testing and documentation.
