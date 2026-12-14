package com.zhaow.restful.navigation.action;

import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.codeStyle.MinusculeMatcher;
import com.intellij.ui.ColorUtil;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.speedSearch.SpeedSearchUtil;
import com.intellij.util.text.MatcherHolder;
import com.intellij.util.ui.JBUI;
import com.zhaow.restful.common.HttpMethodBadge;
import com.zhaow.restful.method.HttpMethod;

import javax.swing.*;
import java.awt.*;

/** 方法、路径、控制器保持单行，长路径优先保留末尾的操作名。 */
final class RestServiceCellRenderer extends JPanel implements ListCellRenderer<Object> {
    private final ListCellRenderer<Object> fallback;
    private final HttpMethodBadge badge = new HttpMethodBadge();
    private final SimpleColoredComponent path = new SimpleColoredComponent();
    private final JLabel controller = new JLabel();
    private boolean selectedRow;
    private Color listBackground;

    @SuppressWarnings("unchecked")
    RestServiceCellRenderer(ListCellRenderer<?> fallback) {
        super(new BorderLayout(JBUI.scale(14), 0));
        this.fallback = (ListCellRenderer<Object>) fallback;
        setOpaque(false);
        setBorder(JBUI.Borders.empty(9, 20));
        path.setOpaque(false);
        path.setIpad(JBUI.insets(0));
        controller.setHorizontalAlignment(SwingConstants.RIGHT);
        add(new JLabel(badge), BorderLayout.WEST);
        add(path, BorderLayout.CENTER);
        add(controller, BorderLayout.EAST);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!selectedRow) return;
        Graphics2D canvas = (Graphics2D) g.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int inset = JBUI.scale(7), arc = JBUI.scale(14);
            canvas.setColor(listBackground);
            canvas.fillRect(0, 0, getWidth(), getHeight());
            canvas.setColor(getBackground());
            canvas.fillRoundRect(inset, 0, getWidth() - 2 * inset, getHeight(), arc, arc);
            canvas.setColor(RestSearchUi.ACCENT);
            int bar = JBUI.scale(3);
            canvas.fillRoundRect(inset, getHeight() / 4, bar, getHeight() / 2, bar, bar);
        } finally {
            canvas.dispose();
        }
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                   boolean selected, boolean focused) {
        // IDEA 自带的「更多结果」等特殊行仍使用平台的渲染器。
        if (!(value instanceof RestServiceItem item)) {
            return fallback.getListCellRendererComponent(list, value, index, selected, focused);
        }
        return renderRow(list, item.getMethod(), StringUtil.notNullize(item.getUrl()), sourceLocation(item), selected);
    }

    Component renderRow(JList<?> list, HttpMethod httpMethod, String url, String location, boolean selected) {
        selectedRow = selected;
        listBackground = list.getBackground();
        setBackground(selected ? ColorUtil.mix(list.getBackground(), RestSearchUi.ACCENT, .13) : list.getBackground());
        badge.setMethod(httpMethod, selected);
        int separator = location.lastIndexOf('#');
        controller.setText(separator < 0 ? location : location.substring(0, separator));
        controller.setForeground(selected ? list.getForeground() : RestSearchUi.SECONDARY);

        // 列宽由实际可见区域决定，避免长类名将 URL 挤出窗口。
        int width = list.getVisibleRect().width;
        if (width <= 0) width = list.getWidth();
        controller.setPreferredSize(null);
        Dimension size = controller.getPreferredSize();
        if (width > 0) size.width = Math.min(size.width, width / 3);
        controller.setPreferredSize(size);

        int available = width - size.width - badge.getIconWidth() - JBUI.scale(72);
        renderPath(list, url, available);
        String method = httpMethod == null ? "ANY" : httpMethod.name();
        setToolTipText(method + " " + url + "  " + location);
        getAccessibleContext().setAccessibleName(getToolTipText());
        return this;
    }

    private void renderPath(JList<?> list, String url, int available) {
        path.clear();
        path.setFont(list.getFont());
        path.setBackground(getBackground());
        FontMetrics metrics = path.getFontMetrics(path.getFont());
        if (available > 0 && metrics.stringWidth(url) > available) {
            int length = Math.max(5, available / Math.max(1, metrics.charWidth('M')));
            url = StringUtil.shortenTextWithEllipsis(url, length, length / 2, "…");
        }
        SimpleTextAttributes normal = new SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, list.getForeground());
        var matcher = MatcherHolder.getAssociatedMatcher(list);
        var fragments = matcher instanceof MinusculeMatcher match ? match.matchingFragments(url) : null;
        if (fragments == null || fragments.isEmpty()) {
            path.append(url, normal);
        } else {
            SpeedSearchUtil.appendColoredFragments(path, url, fragments, normal,
                    new SimpleTextAttributes(SimpleTextAttributes.STYLE_BOLD, RestSearchUi.ACCENT));
        }
    }

    static String sourceLocation(RestServiceItem item) {
        return ReadAction.compute(() -> {
            if (item.getPsiElement() == null || !item.getPsiElement().isValid()) return "";
            String location = item.getPresentation().getLocationString();
            if (location == null) return "";
            return location.startsWith("(") && location.endsWith(")")
                    ? location.substring(1, location.length() - 1) : location;
        });
    }
}
