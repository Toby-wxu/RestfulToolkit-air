package com.zhaow.restful.navigation.action;

import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;

import javax.swing.*;
import java.awt.*;

import static com.zhaow.utils.RestfulToolkitBundle.message;

/** 左侧随选择变化，右侧保持固定，窄窗口优先保留当前源码位置。 */
final class RestSearchFooter extends JPanel {
    private final JLabel source = new JLabel();
    private final JPanel hints = new JPanel();
    private final JPanel history = new JPanel();
    private final int basicHintWidth;

    RestSearchFooter(String back, String forward) {
        super(new BorderLayout(JBUI.scale(12), 0));
        setBackground(JBColor.namedColor("Popup.Header.background", UIUtil.getPanelBackground()));
        setBorder(JBUI.Borders.compound(JBUI.Borders.customLineTop(JBColor.border()), JBUI.Borders.empty(10, 16)));
        source.setIcon(IconLoader.getIcon("/icons/source.svg", RestSearchFooter.class));
        source.setIconTextGap(JBUI.scale(7));
        source.setForeground(UIUtil.getLabelForeground());
        add(source, BorderLayout.CENTER);
        hints.setOpaque(false);
        hints.setLayout(new BoxLayout(hints, BoxLayout.X_AXIS));
        addHint(hints, message("toolkit.goto.navigate"), "↑", "↓");
        addHint(hints, message("toolkit.goto.open"), "Enter");
        basicHintWidth = hints.getPreferredSize().width;
        if (!back.isBlank() && !forward.isBlank()) {
            history.setOpaque(false);
            history.setLayout(new BoxLayout(history, BoxLayout.X_AXIS));
            addHint(history, message("toolkit.goto.history"), back, forward);
            hints.add(history);
        }
        add(hints, BorderLayout.EAST);
    }

    void setSource(String location) {
        source.setText(location.isEmpty() ? message("toolkit.goto.select") : location);
        source.setToolTipText(location.isEmpty() ? null : location);
    }

    private void addHint(JPanel panel, String label, String... keys) {
        if (panel == history || panel.getComponentCount() > 0) panel.add(Box.createHorizontalStrut(JBUI.scale(14)));
        for (String key : keys) {
            JLabel cap = new JLabel(key) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D canvas = (Graphics2D) g.create();
                    canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int arc = JBUI.scale(8);
                    canvas.setColor(UIUtil.getListBackground());
                    canvas.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                    canvas.setColor(JBColor.border());
                    canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                    canvas.dispose();
                    super.paintComponent(g);
                }
            };
            cap.setBorder(JBUI.Borders.empty(2, 5));
            cap.setFont(UIUtil.getLabelFont(UIUtil.FontSize.SMALL));
            panel.add(cap);
            panel.add(Box.createHorizontalStrut(JBUI.scale(4)));
        }
        JLabel text = new JLabel(label);
        text.setForeground(RestSearchUi.SECONDARY);
        text.setFont(UIUtil.getLabelFont(UIUtil.FontSize.SMALL));
        panel.add(text);
    }

    @Override
    public void doLayout() {
        int available = getWidth() - getInsets().left - getInsets().right - JBUI.scale(12);
        int sourceWidth = source.getPreferredSize().width;
        history.setVisible(available >= sourceWidth + basicHintWidth + history.getPreferredSize().width);
        hints.setVisible(available >= basicHintWidth + Math.min(sourceWidth, JBUI.scale(240)));
        super.doLayout();
    }
}
