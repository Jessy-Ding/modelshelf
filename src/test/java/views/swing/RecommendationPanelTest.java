package views.swing;

import controllers.RecommendationControllerImpl;
import model.AssetType;
import model.CatalogItem;
import model.DifficultyLevel;
import model.ItemCategory;
import org.junit.jupiter.api.Test;
import service.RecommendationService;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationPanelTest {
    @Test
    void refreshAndOpenDetailsStillWorkWithLongImportedNames() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var item = new CatalogItem.Builder().id("long-name").name("Very long ".repeat(60))
                    .assetType(AssetType.MODEL).category(ItemCategory.NLP).taskType("TEXT_CLASSIFICATION")
                    .modality("TEXT").license("OPEN").difficulty(DifficultyLevel.BEGINNER)
                    .releaseYear(2020).build();
            var controller = new RecommendationControllerImpl(new RecommendationService(), List.of(item), Map.of());
            var panel = new RecommendationPanel(controller);
            var opened = new AtomicReference<String>();
            panel.setOpenItemListener(opened::set);
            controller.setRecommendationPresenter(panel::displayRecommendations);
            var refresh = buttons(panel, "Refresh").findFirst().orElseThrow();
            refresh.doClick(0);
            panel.setSize(850, 420);
            layout(panel);

            var open = buttons(panel, "View details").findFirst().orElseThrow();
            Rectangle bounds = SwingUtilities.convertRectangle(open.getParent(), open.getBounds(), panel);
            assertTrue(bounds.width > 0 && bounds.height > 0 && panel.contains(bounds.x, bounds.y));
            assertTrue(bounds.getMaxX() <= panel.getWidth(), "Details must stay reachable");
            open.doClick(0);
            assertEquals("long-name", opened.get());

            controller.setCatalogItems(List.of());
            refresh.doClick(0);
            assertTrue(buttons(panel, "View details").findAny().isEmpty());
        });
    }

    private static void layout(Container container) {
        container.doLayout();
        for (Component component : container.getComponents()) {
            if (component instanceof Container child) {
                layout(child);
            }
        }
    }

    private static Stream<JButton> buttons(Container container, String text) {
        return Arrays.stream(container.getComponents()).flatMap(component -> {
            if (component instanceof JButton button && text.equals(button.getText())) {
                return Stream.of(button);
            }
            return component instanceof Container child ? buttons(child, text) : Stream.empty();
        });
    }
}
