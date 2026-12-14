package com.zhaow.restful.navigation.action;

import com.intellij.ui.SimpleColoredComponent;
import com.intellij.util.ui.JBUI;
import com.zhaow.restful.method.HttpMethod;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;

import static org.junit.jupiter.api.Assertions.*;

class RestSearchUiTest {
    @Test
    void filterFitsItsDefaultLabelAtLargeFontSizes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JComboBox<String> selector = new JComboBox<>(new String[]{"All Methods", "CONNECT"});
            selector.setFont(selector.getFont().deriveFont(22f));
            RestSearchUi.styleFilter(selector, false);
            int textWidth = selector.getFontMetrics(selector.getFont()).stringWidth("All Methods");
            assertTrue(selector.getPreferredSize().width >= textWidth + JBUI.scale(60));
            selector.setSelectedIndex(1);
            RestSearchUi.updateFilterHint(selector, false);
            assertEquals("CONNECT", selector.getToolTipText());
            assertEquals(RestSearchUi.ACCENT, selector.getForeground());
        });
    }

    @Test
    void narrowRowKeepsOperationNameAndFullAccessiblePath() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var renderer = new RestServiceCellRenderer(new DefaultListCellRenderer());
            JList<String> list = new JList<>();
            list.setSize(JBUI.scale(540), JBUI.scale(120));
            list.setFont(new Font(Font.MONOSPACED, Font.PLAIN, JBUI.scale(13)));
            String url = "/very-long-segment".repeat(12) + "/getList";
            String source = "VeryLongControllerNameForTheCurrentModule#list";
            renderer.renderRow(list, HttpMethod.POST, url, source, true);
            var layout = (BorderLayout) renderer.getLayout();
            var path = (SimpleColoredComponent) layout.getLayoutComponent(BorderLayout.CENTER);
            var controller = layout.getLayoutComponent(BorderLayout.EAST);
            assertTrue(path.getCharSequence(true).toString().endsWith("/getList"));
            assertTrue(controller.getPreferredSize().width <= list.getWidth() / 3);
            assertEquals("POST " + url + "  " + source, renderer.getAccessibleContext().getAccessibleName());

            renderer.renderRow(list, null, "/health", "", false);
            assertEquals("/health", path.getCharSequence(true).toString());
            assertEquals("", ((JLabel) controller).getText());
            assertNotSame(renderer, renderer.getListCellRendererComponent(list, "More…", 1, false, false));
        });
    }
}
