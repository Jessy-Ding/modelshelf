# How ModelShelf ranks recommendations

Open **Recommend** to see up to three new items. **View details** opens the corresponding catalog entry. Use **Refresh** to recompute the ranking from the current catalog, your saved edits, the active list and the comparison selection. All scoring runs locally.

## Try it with the bundled catalog

With a fresh profile, open **BERT Base Uncased**, give it a 5 and leave your personal tags empty. In **Recommend**, **RoBERTa Base** comes first with **91.25 points** (91.3 on screen).

| Shared feature | Points |
| --- | ---: |
| NLP category | 30 |
| Text classification task | 25 |
| Text modality | 10 |
| Three shared tags out of four on each item, `encoder`, `nlp` and `transformer` | 35 × 3 / 4 = 26.25 |

Reduce the rating to 4 and its score drops to 45.625. A 3 leaves no preference signal. A 1 or 2 moves RoBERTa below zero and removes it from the suggestions.

## Which items count

- An item with saved personal data is tracked, even if you only saved notes. ModelShelf excludes it from new suggestions.
- Items in the active list or the current comparison are also excluded. If you rated one, its rating can still inform recommendations.
- The service ignores user records whose IDs no longer match the current catalog. It counts each catalog ID once. Exclusion counts in the footer are disjoint, with tracked items counted first.
- The algorithm uses metadata and explicit preferences. It has no usage or popularity data. It never reads your notes to infer interests.

## Preference signals

For every tracked item with a rating from 1 through 5, the preference weight is `w = (rating − 3) / 2`. This gives −1, −0.5, 0, +0.5 and +1. The rating takes precedence over status.

A rating of **0** means unrated. In that case the following weaker signals apply.

| Status | Weight |
| --- | ---: |
| Useful | +0.5 |
| In Progress | +0.25 |
| To Explore with personal tags | +0.25 |
| To Explore without personal tags, or Archived | 0 |

Only nonzero weights enter the average. A simple note or a neutral rating cannot turn a category into a favorite.

## Scoring

For each candidate and tracked item, define `C`, `T` and `M` as 1 for a matching category, task and modality respectively, or 0 for a mismatch. For tags, use binary cosine similarity.

```text
overlap(A, B) = size(A ∩ B) / sqrt(size(A) × size(B))
```

The overlap is zero when either set is empty. Tag sets are trimmed, lowercased and deduplicated. Compare the candidate's catalog tags with the tracked item's catalog tags to obtain `K`, and with its personal tags to obtain `U`.

```text
tag points = 35 × K                         if there are no personal tags
           = 20 × K + 15 × U                otherwise

similarity = 30 × C + 25 × T + 10 × M + tag points
score      = sum(w × similarity) / number of nonzero signals
```

Scores range from −100 to +100. The weights are design choices. They give more influence to a shared task or category than to a broad modality. Normalizing the tags limits the advantage of long tag lists. Averaging preserves rating strength and lets a dislike offset a similar positive match. For example, if a candidate matches a 5-rated item for 80 points and a 2-rated item for 40 points, its score is `(1 × 80 − 0.5 × 40) / 2 = 30`.

The service accumulates the feature contributions once in catalog ID order. Each card shows the signed contributions to its score. Ranking rounds totals to six decimal places to avoid floating-point noise. The interface rounds each displayed number separately, so the visible terms can differ slightly from the total.

## Ordering and exploration

1. Sort positive scores from highest to lowest. Break ties by newer release year, then case-insensitive name and finally item ID.
2. Fill open slots with zero-score items labeled **Explore**. Each time, prefer a category absent from the picks so far, then easier difficulty, then the same year, name and ID order. This also handles a new profile.
3. Never fill a slot with a negative match. There can be fewer than three results or none.

The [profile](../src/main/java/service/RecommendationProfile.java) computes scores and the [service](../src/main/java/service/RecommendationService.java) selects results. Run the [numerical examples](../src/test/java/service/RecommendationServiceTest.java), controller checks and Swing tests with `./gradlew test --tests '*Recommendation*'`.
