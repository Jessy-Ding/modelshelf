package repository.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.SavedList;
import model.SavedListEntry;
import repository.ListRepository;
import repository.RepositoryErrors;
import repository.RepositoryException;
import repository.RepositoryPaths;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * JSON-backed implementation of {@link ListRepository}.
 */
public class JsonListRepository implements ListRepository {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Loads saved lists from a JSON document.
     *
     * @param path filesystem location
     * @return loaded saved lists
     */
    @Override
    public List<SavedList> loadLists(String path) {
        if (!Path.of(path).toFile().exists()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(RepositoryPaths.openReader(path));
            JsonNode listsNode = root.path("lists");
            if (!listsNode.isArray()) {
                throw new RepositoryException(RepositoryErrors.invalidStructure(path, "lists file must contain a 'lists' array"));
            }
            List<SavedList> lists = new ArrayList<>();
            var listIds = new java.util.HashSet<String>();
            for (JsonNode listNode : listsNode) {
                if (!listIds.add(listNode.path("id").asText().trim())) {
                    throw new RepositoryException(RepositoryErrors.invalidStructure(path, "duplicate list ID"));
                }
                if (listNode.has("entries") && !listNode.path("entries").isArray()) {
                    throw new RepositoryException(RepositoryErrors.invalidStructure(path, "entries must be an array"));
                }
                List<SavedListEntry> entries = new ArrayList<>();
                for (JsonNode entryNode : listNode.path("entries")) {
                    entries.add(new SavedListEntry(
                            entryNode.path("itemId").asText(),
                            entryNode.path("memo").asText(""),
                            entryNode.path("rank").asInt()));
                }
                lists.add(new SavedList(
                        listNode.path("id").asText(),
                        listNode.path("name").asText(),
                        entries));
            }
            return lists;
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof RepositoryException repositoryException) {
                throw repositoryException;
            }
            throw new RepositoryException(RepositoryErrors.loadFailure(path), exception);
        }
    }

    /**
     * Saves saved lists to a JSON document.
     *
     * @param lists lists to persist
     * @param path filesystem location
     */
    @Override
    public void saveLists(List<SavedList> lists, String path) {
        Path outputPath = RepositoryPaths.writablePath(path);
        List<Object> serializedLists = new ArrayList<>();
        for (SavedList list : lists) {
            List<Object> entries = new ArrayList<>();
            for (SavedListEntry entry : list.getEntries()) {
                entries.add(new EntryDto(entry.getItemId(), entry.getMemo(), entry.getRank()));
            }
            serializedLists.add(new ListDto(list.getId(), list.getName(), entries));
        }
        try {
            RepositoryPaths.replaceFile(outputPath, temp -> objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(temp.toFile(), new ListsDto(serializedLists)));
        } catch (IOException exception) {
            throw new RepositoryException(RepositoryErrors.saveFailure(path), exception);
        }
    }

    /** DTO wrapper used when serializing the root saved-lists JSON object. */
    private record ListsDto(List<Object> lists) { }
    /** DTO used when serializing one saved list and its entries. */
    private record ListDto(String id, String name, List<Object> entries) { }
    /** DTO used when serializing one saved-list entry. */
    private record EntryDto(String itemId, String memo, int rank) { }
}
