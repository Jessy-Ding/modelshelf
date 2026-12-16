package app;

import com.formdev.flatlaf.FlatLightLaf;
import controllers.*;
import model.Catalog;
import model.CatalogItem;
import model.UserItemData;
import repository.csv.CsvCatalogImportRepository;
import repository.csv.CsvListExportRepository;
import repository.json.JsonCatalogRepository;
import repository.json.JsonListRepository;
import repository.json.JsonUserDataRepository;
import service.*;
import views.swing.*;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Owns a single window and coordinates selection and snapshots across the six screens. */
public final class ModelShelfApplication {
    private final JsonCatalogRepository catalogFiles = new JsonCatalogRepository();
    private final Catalog seed = catalogFiles.loadCatalog(AppPaths.catalogLocation());
    private Catalog imported;
    private CatalogItem selected;
    private final CatalogControllerImpl catalog;
    private final ComparisonControllerImpl comparison;
    private final RecommendationControllerImpl recommendations;
    private final StatisticsControllerImpl statistics;
    private final ListControllerImpl lists;
    private final UserDataControllerImpl users;
    private final CatalogPanel browser;
    private final ItemDetailPanel detail = new ItemDetailPanel();
    private final ListPanel listPanel;
    private final MainFrame window;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                configureTheme();
                new ModelShelfApplication().window.display();
            } catch (RuntimeException failure) {
                JOptionPane.showMessageDialog(null,
                        "Could not open ModelShelf. Check your data files and folder permissions.\n"
                                + failure.getMessage(), "ModelShelf", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    static void configureTheme() {
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.showButtons", false);
    }

    ModelShelfApplication() {
        Path snapshot = Path.of(AppPaths.importedCatalogPath());
        imported = Files.exists(snapshot) ? catalogFiles.loadCatalog(snapshot.toString()) : new Catalog(List.of());
        Catalog active = merge(seed, imported);
        users = new UserDataControllerImpl(new UserDataService(new JsonUserDataRepository()), active, Map.of());
        users.setSavePath(AppPaths.userDataPath());
        users.loadAll(AppPaths.userDataPath());
        Map<String, UserItemData> data = users.getUserDataByItemId();

        lists = new ListControllerImpl(new ListService(new JsonListRepository(), new CsvListExportRepository()),
                active, data, List.of());
        lists.setSavePath(AppPaths.listsPath());
        lists.setExportPath(AppPaths.defaultCsvExportPath());
        lists.loadList(AppPaths.listsPath());

        catalog = new CatalogControllerImpl(new CatalogService(), active.getAllItems(), data);
        comparison = new ComparisonControllerImpl(new ComparisonService(), active, data);
        recommendations = new RecommendationControllerImpl(new RecommendationService(), active.getAllItems(), data);
        recommendations.setContext(lists::getActiveList, comparison::getSelection);
        statistics = new StatisticsControllerImpl(new StatisticsService(), active.getAllItems(), data);
        statistics.setCurrentResultsSupplier(catalog::getCurrentResults);
        statistics.setSavedListsSupplier(lists::getSavedLists);

        browser = new CatalogPanel(catalog);
        listPanel = new ListPanel(lists);
        ComparisonPanel comparePanel = new ComparisonPanel(comparison);
        RecommendationPanel picks = new RecommendationPanel(recommendations);
        StatisticsPanel charts = new StatisticsPanel(statistics);
        window = new MainFrame(browser, detail, listPanel, comparePanel, picks, charts);
        window.setStorageLocation(AppPaths.dataDirectory().toAbsolutePath().toString());
        charts.setEditFiltersListener(window::showCatalogView);
        window.onRefresh(recommendations::refreshRecommendations, () -> {
            browser.applyControls();
            statistics.refreshStatistics();
        });
        window.onActions(this::addToList, () -> comparison.addItemToComparison(selected.getId()),
                this::chooseImport, this::removeImport);

        catalog.setResultsPresenter(browser::displayResults);
        catalog.setSelectionPresenter((item, userData) -> {
            selected = item;
            browser.highlightItem(item.getId());
            lists.setSelectedItemId(item.getId());
            detail.displayItem(item, userData);
            updateActions();
            window.showItemDetailView();
        });
        detail.setEditListener(this::editSelection);
        lists.setListPresenter(listPanel::displayList);
        listPanel.setOpenItemListener(catalog::selectItem);
        listPanel.setStatisticsListener(this::showListStatistics);
        comparison.setSelectionPresenter(ids -> {
            comparePanel.updateSelection(ids);
            updateActions();
        });
        comparison.setComparisonDetailsPresenter(comparePanel::displayDetails);
        comparison.setErrorPresenter(message -> warn("Comparison", message));
        recommendations.setRecommendationPresenter(picks::displayRecommendations);
        picks.setOpenItemListener(catalog::selectItem);
        statistics.setStatisticsPresenter(charts::displayStatistics);
        catalog.initializeCatalog();
    }

    MainFrame window() {
        return window;
    }

    void showListStatistics(String listId) {
        statistics.selectList(listId);
        window.showStatisticsView();
    }

    private void updateActions() {
        boolean removable = selected != null && imported.findById(selected.getId()).isPresent();
        window.updateSelection(selected, removable, comparison.getSelection());
    }

    private void addToList() {
        try {
            if (lists.getActiveList() == null && !listPanel.createList()) {
                return;
            }
            lists.addSelectedItemToList();
            window.showListView();
        } catch (RuntimeException failure) {
            warn("Add To List", failure.getMessage());
        }
    }

    private void editSelection() {
        EditItemDialog dialog = new EditItemDialog(window, users, selected.getId());
        users.setEditPresenter(data -> {
            dialog.prefillData(data.getNotes(), data.getPersonalRating(), data.getStatus().name());
            dialog.prefillTags(data.getUserTags());
        });
        users.loadItemDataForEdit(selected.getId());
        users.setEditPresenter(null);
        dialog.setVisible(true);
        refreshUserData();
        detail.displayItem(selected, users.getUserDataByItemId().get(selected.getId()));
    }

    private void refreshUserData() {
        Map<String, UserItemData> data = users.getUserDataByItemId();
        catalog.setUserData(data);
        lists.setUserDataByItemId(data);
        comparison.setUserData(data);
        recommendations.setUserData(data);
        statistics.setUserData(data);
    }

    private void chooseImport() {
        JFileChooser files = new JFileChooser(AppPaths.importedDirectory().toFile());
        files.setFileFilter(new FileNameExtensionFilter("Catalog files (*.json, *.csv)", "json", "csv"));
        if (files.showOpenDialog(window) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = files.getSelectedFile().toPath();
        runFileTask("Reading catalog", () -> readCatalog(file), incoming -> {
            List<CatalogItem> items = incoming.getAllItems();
            if (items.isEmpty()) {
                warn("Import Catalog", "No items found in this file.");
                return;
            }
            long existing = items.stream().filter(item -> imported.findById(item.getId()).isPresent()
                    || seed.findById(item.getId()).isPresent()).count();
            if (existing > 0 && !confirm("Import Catalog",
                    existing + " existing ID(s) will use the new metadata. Notes and ratings stay linked by ID.\n"
                            + "Continue with the import?")) {
                return;
            }
            saveImports(merge(imported, incoming), "Imported " + items.size() + " item(s).");
        });
    }

    Catalog readCatalog(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".json")) {
            return catalogFiles.loadCatalog(file.toString());
        }
        if (name.endsWith(".csv")) {
            return new CsvCatalogImportRepository().loadCatalog(file.toString());
        }
        throw new IllegalArgumentException("Select a JSON or CSV catalog.");
    }

    private void removeImport() {
        String id = selected.getId();
        String effect = seed.findById(id).isPresent()
                ? "The built-in item will be restored."
                : "Saved list entries and notes will be kept for re-import.";
        if (confirm("Remove Imported", "Remove the imported copy of " + selected.getName() + "?\n" + effect)) {
            saveImports(new Catalog(imported.getAllItems().stream()
                    .filter(item -> !id.equals(item.getId())).toList()), "Removed the imported copy.");
        }
    }

    private void saveImports(Catalog updated, String message) {
        runFileTask("Saving catalog", () -> {
            catalogFiles.saveCatalog(updated, AppPaths.importedCatalogPath());
            return updated;
        }, saved -> {
            applyImports(saved);
            JOptionPane.showMessageDialog(window, message, "Catalog", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    void applyImports(Catalog updated) {
        Catalog active = merge(seed, updated);
        imported = updated;
        selected = null;
        browser.highlightItem(null);
        detail.clearDetails();
        lists.setSelectedItemId(null);
        lists.setCatalog(active);
        users.setCatalog(active);
        catalog.setCatalogItems(active.getAllItems());
        comparison.setCatalog(active);
        recommendations.setCatalogItems(active.getAllItems());
        statistics.setCatalogItems(active.getAllItems());
        refreshUserData();
        updateActions();
        window.showCatalogView();
    }

    static Catalog merge(Catalog base, Catalog overlay) {
        Map<String, CatalogItem> combined = new LinkedHashMap<>();
        base.getAllItems().forEach(item -> combined.put(item.getId(), item));
        overlay.getAllItems().forEach(item -> combined.put(item.getId(), item));
        return new Catalog(List.copyOf(combined.values()));
    }

    /** Serialize import actions while keeping the event thread free to paint and respond. */
    private <T> void runFileTask(String title, Callable<T> task, Consumer<T> success) {
        JDialog busy = new JDialog(window, title, true);
        busy.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        busy.add(progress, BorderLayout.CENTER);
        busy.setSize(300, 60);
        busy.setLocationRelativeTo(window);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override protected void done() {
                busy.dispose();
                try {
                    success.accept(get());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    warn(title, "Operation interrupted.");
                } catch (ExecutionException failure) {
                    warn(title, failure.getCause().getMessage());
                }
            }
        }.execute();
        busy.setVisible(true);
    }

    private void warn(String title, String message) {
        JOptionPane.showMessageDialog(window, message, title, JOptionPane.WARNING_MESSAGE);
    }

    private boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(window, message, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
