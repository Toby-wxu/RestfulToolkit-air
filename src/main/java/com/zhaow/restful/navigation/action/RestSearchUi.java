package com.zhaow.restful.navigation.action;

import com.intellij.openapi.application.ApplicationInfo;
import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.JBColor;
import com.intellij.ui.SimpleListCellRenderer;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;

import static com.zhaow.utils.RestfulToolkitBundle.message;

/** Go to Service 的外观设置，不接管 IDE 的输入、历史记录或列表选择。 */
final class RestSearchUi {
    static final Color ACCENT = new JBColor(0x225BCD, 0x91B8FF);
    static final Color SECONDARY = new JBColor(0x606B7E, 0xAAB2C0);
    private static final Icon MODULE = IconLoader.getIcon("/icons/modules.svg", RestSearchUi.class);
    private static final Icon FILTER = IconLoader.getIcon("/icons/filter.svg", RestSearchUi.class);
    private static final Icon ENDPOINT = IconLoader.getIcon("/icons/endpoint.svg", RestSearchUi.class);

    private RestSearchUi() {
    }

    static boolean useToolbar() {
        // ExperimentalUI 是内部 API。2022.2 保留经典布局，从 223 起统一使用工具栏。
        return ApplicationInfo.getInstance().getBuild().getBaselineVersion() >= 223;
    }

    static void styleFilter(JComboBox<String> selector, boolean module) {
        if (JBColor.isBright()) {
            selector.setBackground(JBColor.namedColor("ComboBox.background", UIUtil.getTextFieldBackground()));
        }
        selector.setRenderer(new SimpleListCellRenderer<>() {
            @Override
            public void customize(@NotNull JList<? extends String> list, String value, int index,
                                  boolean selected, boolean focused) {
                setText(value);
                if (index == -1) {
                    setIcon(module ? MODULE : FILTER);
                    setIconTextGap(JBUI.scale(7));
                    setForeground(selector.getForeground());
                }
            }
        });
        // 模块名可以很长，收起时限制宽度，展开时让原生下拉展示完整名称。
        FontMetrics metrics = selector.getFontMetrics(selector.getFont());
        int textWidth = metrics.stringWidth(selector.getItemAt(0));
        if (!module) {
            for (int i = 1; i < selector.getItemCount(); i++) {
                textWidth = Math.max(textWidth, metrics.stringWidth(selector.getItemAt(i)));
            }
        }
        int width = Math.max(JBUI.scale(module ? 180 : 148), textWidth + JBUI.scale(76));
        Dimension size = new Dimension(width, Math.max(JBUI.scale(32), selector.getPreferredSize().height));
        selector.setPreferredSize(size);
        selector.setMaximumSize(size);
        updateFilterHint(selector, module);
    }

    static void updateFilterHint(JComboBox<String> selector, boolean module) {
        selector.setForeground(selector.getSelectedIndex() > 0 ? ACCENT : UIUtil.getLabelForeground());
        selector.setToolTipText(selector.getSelectedIndex() > 0 ? (String) selector.getSelectedItem()
                : module ? message("toolkit.goto.module.hint") : message("toolkit.goto.method.hint"));
    }

    static void styleHeader(JComponent panel, JPanel caption, JLabel title, JTextField field, JLabel count) {
        Color background = UIUtil.getListBackground();
        panel.setBackground(background);
        panel.setBorder(JBUI.Borders.empty(12, 14, 12, 14));
        caption.setOpaque(false);
        caption.setBorder(JBUI.Borders.empty(0, 3, 9, 0));
        Font labelFont = UIUtil.getLabelFont();
        title.setFont(labelFont.deriveFont(Font.BOLD, labelFont.getSize2D() + JBUI.scale(2)));
        title.setIcon(ENDPOINT);
        title.setIconTextGap(JBUI.scale(9));
        count.setFont(labelFont);
        count.setForeground(SECONDARY);
        count.setBorder(JBUI.Borders.emptyLeft(12));
        caption.add(count, BorderLayout.CENTER);

        field.getAccessibleContext().setAccessibleName(message("toolkit.goto.search"));
        field.setToolTipText(message("toolkit.goto.placeholder"));
        field.setColumns(0);
        int height = Math.max(JBUI.scale(40), field.getPreferredSize().height);
        field.setPreferredSize(new Dimension(JBUI.scale(400), height));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        // Darcula 在输入区域内绘制搜索图标，提示左侧再留出图标和光标的位置。
        JLabel hint = new JLabel(message("toolkit.goto.placeholder"));
        hint.setForeground(SECONDARY);
        hint.setBorder(JBUI.Borders.emptyLeft(30));
        field.setLayout(new BorderLayout());
        field.add(hint, BorderLayout.CENTER);
        hint.setVisible(field.getText().isEmpty());
        field.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                hint.setVisible(e.getDocument().getLength() == 0);
                count.setText("");
            }
        });

        Dimension size = panel.getPreferredSize();
        size.width = Math.max(JBUI.scale(740), size.width + JBUI.scale(110));
        Window window = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (window != null) {
            int screenWidth = window.getGraphicsConfiguration().getBounds().width;
            size.width = Math.min(size.width, screenWidth - JBUI.scale(52));
        }
        panel.setPreferredSize(size);
    }
}
