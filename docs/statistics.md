# Statistics

The **Scope** menu shows how many items each option includes. Changing the scope immediately updates the cards, charts and breakdown table. **Refresh** recomputes the same selection.

| Scope | Items counted |
| --- | --- |
| Full catalog | Every catalog item, including local imports |
| Current search & filters | The items matching the search text and filters in **Catalog**. Opening **Statistics** applies pending changes automatically. |
| Rated only | Items from the full catalog with a personal rating from 1 to 5 |
| Unrated only | Items from the full catalog with a zero rating or no personal record |
| List · *name* | Available items in that list, regardless of the current search and filters |

Searching and filtering only affect **Current search & filters**. If every item matches, the dashboard explains why the charts match the full catalog. Choose **Edit filters** to return to the catalog. Sorting alone leaves the totals unchanged. A scope with no results clears the charts.

To try it with the bundled catalog, type `BERT` in **Catalog**, open **Statistics** and choose **Current search & filters**. The count drops from 31 to 2. Choose **Edit filters**, then **Clear** to reset the search.

## Statistics for a list

Choose **Lists → View statistics** for the active list, or open **Statistics → Scope** and choose any list by name. The cards, overview charts, activity charts and breakdown table all use the same list membership. Switching lists in **Scope** keeps the active list in **Lists** unchanged, so adding items and generating recommendations still use your original selection.

- List counts include unsaved additions and removals in this window. Use **Save all lists** to keep changes after closing.
- An item in two lists counts once in each list. Ratings and status belong to the item and are shared by all lists.
- A missing catalog entry stays in the list. The dashboard reports how many entries are missing and excludes them from calculations. An empty list clears the charts.
- Deleting the selected list or loading a file without its ID returns the dashboard to **Full catalog**. Use **Undo delete** in **Lists** before saving to restore a deleted list, then choose **View statistics** to reopen its charts.

![Statistics for an example saved list](screenshots/list-statistics.png)

## Overview

Category and asset bars show the share of **all items in scope**, including groups outside the top five. For example, the bundled catalog contains 17 NLP items out of 31, or 54.8%. Each item contributes once per chart. Percentages round independently.

The release chart uses the recorded release year. A gap means there are no releases in this catalog for that year. If the earliest and latest years differ by more than 40, the chart switches to labeled years with releases only. The latest release card uses the maximum year in scope.

## My activity

- A saved personal record supplies its status, even if its rating is zero. **Untracked** means there is no saved record for that item.
- **Rated** counts personal ratings from 1 through 5. The mean and the star histogram use just these ratings. A zero is unrated. An absent mean appears as a dash.
- Status shares use all items in scope. Each stacked bar uses the items of that asset type as its denominator. The adjacent columns give exact counts, including untracked items.
- A personal record outside the current scope has no effect, including a reference to a removed import.

## Breakdown

Choose a task, category, asset type, release year, difficulty, modality or license grouping. Select a column header to sort. **Share** divides the row count by the total in scope. **Rated** is the sample size behind that row’s mean. A group with one five-star rating and ten unrated items has a mean of 5.00 based on one rating.
