# Importing catalog metadata

Choose **Import Catalog** and select a UTF-8 CSV or JSON file. Try either [the two-row CSV](../src/main/resources/examples/catalog.import-demo.csv) or [the equivalent JSON](../src/main/resources/examples/catalog.import-demo.json). Both use the same item IDs.

For JSON, put item objects in a top-level `items` array. For CSV, include a header row. The following fields are required.

| Field | Expected value |
| --- | --- |
| `id` | Stable, nonempty text, unique within the file |
| `name` | Nonempty display name |
| `assetType` | `MODEL`, `DATASET`, `BENCHMARK` or `TOOL` |
| `category` | A [category name](../src/main/java/model/ItemCategory.java) such as `NLP` or `COMPUTER_VISION` |
| `taskType`, `modality`, `license` | One of the [supported values for each field](../src/main/java/model/CatalogFieldRules.java) |
| `difficulty` | `BEGINNER`, `INTERMEDIATE` or `ADVANCED` |
| `releaseYear` | A positive integer |

Optional fields are `organization`, `sizeLabel`, `description`, `impactNote`, `sourceLink`, `thumbnailPath` and `tags`. Use an array of strings for JSON tags. Separate CSV tags with semicolons. The detail view can open HTTP and HTTPS source links. Thumbnail paths are stored for compatibility.

## How IDs affect your library

- Use a new ID for a new asset. Reusing an existing ID links that entry to the same personal notes, rating and list memberships. The app asks for confirmation before replacing matching metadata.
- An imported entry with a built-in ID takes precedence locally. **Remove Imported** restores the bundled metadata. The original seed file stays unchanged.
- Removing a local-only entry hides it from browsing, statistics and recommendations. Its saved list entries are marked missing. Importing the same ID again restores access to the associated notes and ratings.
- **Load JSON** in **Lists** replaces the lists in the current session. **Save all lists** writes the full set to the app's lists file. CSV export contains only the active list and does not replace the saved JSON.
