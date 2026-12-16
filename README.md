# ModelShelf

ModelShelf is a Java Swing app for comparing AI models, datasets, benchmarks, and tools. Browse 31 built-in entries, import metadata from CSV or JSON, and keep your ratings, lists, and notes on your computer.

![ModelShelf catalog with search filters and ratings](docs/screenshots/catalog.png)

## Run locally

Use JDK 17 or 21 with a desktop display. The Gradle wrapper downloads dependencies on the first run.

```sh
./gradlew run
```

On Windows, use `gradlew.bat run`. To explore with a fresh profile, run `./gradlew run -PdataDir=build/demo`. A clean build removes this demo profile.

## Try a recommendation

On a fresh profile, give **BERT Base Uncased** a rating of 5 and leave personal tags empty. Open **Recommend**. **RoBERTa Base** ranks first with 91.25 points from its shared category, task, modality, and tags. [See the calculation](docs/recommendations.md).

Compare two to four entries [side by side](docs/screenshots/comparison.png), or explore [statistics](docs/statistics.md) for the catalog, search results, or a saved list.

[User guide](docs/guide.md) · [Import formats](docs/imports.md) · [Tests](src/test/java/)

## Development

Run `./gradlew test` for the JUnit suite or `./gradlew clean build` to create `build/distributions/modelshelf.zip`. Window and dialog tests require a display.

## Origins

ModelShelf began as a four-person Java course project (CS5004 Mengyuan Ding, Kecheng Hu, Hongkun Yi, Yunmengze Fang). The public edition builds on the team’s work with a revised Swing interface, explainable recommendations, and collection analytics. The team used AI tools for development, testing, and documentation.
