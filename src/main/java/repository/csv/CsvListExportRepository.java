package repository.csv;

import com.opencsv.CSVWriter;
import model.Catalog;
import model.CatalogItem;
import model.ItemStatus;
import model.SavedList;
import model.SavedListEntry;
import model.UserItemData;
import repository.ListExportRepository;
import repository.RepositoryErrors;
import repository.RepositoryException;
import repository.RepositoryPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * CSV export repository implementation.
 */
public class CsvListExportRepository implements ListExportRepository {

    /**
     * Exports a saved list as CSV rows enriched with catalog and user data.
     *
     * @param list list to export
     * @param catalog catalog used to resolve item metadata
     * @param userDataByItemId user data keyed by item ID
     * @param path output CSV path
     */
    @Override
    public void exportList(SavedList list, Catalog catalog, Map<String, UserItemData> userDataByItemId, String path) {
        Path outputPath = RepositoryPaths.writablePath(path);
        try {
            RepositoryPaths.replaceFile(outputPath, temp -> writeRows(temp, list, catalog, userDataByItemId));
        } catch (IOException exception) {
            throw new RepositoryException(RepositoryErrors.exportFailure(path), exception);
        }
    }

    private void writeRows(Path outputPath, SavedList list, Catalog catalog,
                           Map<String, UserItemData> userDataByItemId) throws IOException {
        try (CSVWriter writer = new CSVWriter(Files.newBufferedWriter(outputPath))) {
            writer.writeNext(new String[]{
                    "listName", "itemId", "name", "category", "taskType", "modality",
                    "license", "releaseYear", "memo", "rank", "personalRating", "status"
            });
            for (SavedListEntry entry : list.getEntries()) {
                CatalogItem item = catalog.findById(entry.getItemId()).orElse(null);
                UserItemData userData = userDataByItemId.get(entry.getItemId());
                writer.writeNext(new String[]{
                        cell(list.getName()),
                        cell(entry.getItemId()),
                        item == null ? "" : cell(item.getName()),
                        item == null ? "" : item.getCategory().name(),
                        item == null ? "" : item.getTaskType(),
                        item == null ? "" : item.getModality(),
                        item == null ? "" : item.getLicense(),
                        item == null ? "" : String.valueOf(item.getReleaseYear()),
                        cell(entry.getMemo()),
                        String.valueOf(entry.getRank()),
                        userData == null ? "0" : String.valueOf(userData.getPersonalRating()),
                        userData == null ? ItemStatus.TO_EXPLORE.name() : userData.getStatus().name()
                });
            }
            if (writer.checkError()) {
                throw new IOException("Could not write the CSV file.", writer.getException());
            }
        }
    }

    // Treat user-provided text as text when opened in a spreadsheet.
    private static String cell(String value) {
        String trimmed = value.stripLeading();
        return !trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0 ? "'" + value : value;
    }
}
