package com.zhaow.restful.common;

import com.intellij.ui.ColorUtil;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import com.zhaow.restful.method.HttpMethod;

import javax.swing.Icon;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.util.Map;

/** 搜索和服务树共用的圆角标签。使用原生字形渲染，缩放时只重算尺寸，不拉伸文字。 */
public final class HttpMethodBadge implements Icon {
    private static final Color GET = new JBColor(0x047457, 0x67E1BE);
    private static final Color POST = new JBColor(0x5341C1, 0xBBA6FF);
    private static final Color PUT = new JBColor(0x995516, 0xFFC47D);
    private static final Color DELETE = new JBColor(0xB32C52, 0xFF98AF);
    private static final Color PATCH = new JBColor(0x096DA0, 0x70C9FA);
    private static final Color OTHER = new JBColor(0x526079, 0xB6C3D9);

    private HttpMethod method;
    private boolean selected;
    private Font base;
    private Font font;
    private int width;
    private int height;

    public void setMethod(HttpMethod method, boolean selected) {
        this.method = method;
        this.selected = selected;
    }

    public static Color foreground(HttpMethod method) {
        if (method == null) return OTHER;
        return switch (method) {
            case GET -> GET;
            case POST -> POST;
            case PUT -> PUT;
            case DELETE -> DELETE;
            case PATCH -> PATCH;
            default -> OTHER;
        };
    }

    private void measure() {
        Font label = UIUtil.getLabelFont();
        if (label.equals(base)) return;
        base = label;
        font = new Font(Font.DIALOG, Font.PLAIN, label.getSize()).deriveFont(Map.of(
                TextAttribute.SIZE, Math.max(JBUI.scale(12), label.getSize2D() - JBUI.scale(1)),
                TextAttribute.WEIGHT, TextAttribute.WEIGHT_SEMIBOLD,
                TextAttribute.TRACKING, 0.025f));
        FontRenderContext context = new FontRenderContext(null, true, true);
        double widest = 0;
        for (HttpMethod value : HttpMethod.values()) {
            widest = Math.max(widest, font.getStringBounds(value.name(), context).getWidth());
        }
        width = (int) Math.ceil(widest) + JBUI.scale(18);
        int textHeight = (int) Math.ceil(font.getLineMetrics("GET", context).getHeight());
        height = Math.max(JBUI.scale(24), textHeight + JBUI.scale(6));
    }

    @Override
    public int getIconWidth() {
        measure();
        return width;
    }

    @Override
    public int getIconHeight() {
        measure();
        return height;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        measure();
        Graphics2D canvas = (Graphics2D) g.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            canvas.setFont(font);
            FontMetrics metrics = canvas.getFontMetrics();
            String text = method == null ? "ANY" : method.name();
            int textWidth = metrics.stringWidth(text);
            int pill = Math.max(JBUI.scale(60), textWidth + JBUI.scale(18));
            int left = x + (width - pill) / 2;
            Color ink = foreground(method);
            Color background = UIUtil.getListBackground();
            // 只强化选中项，其他行使用低饱和度底色，避免长列表出现大面积色块。
            Color start;
            Color end;
            if (selected) {
                start = switch (method == null ? "" : method.name()) {
                    case "GET" -> new Color(0x008166);
                    case "POST" -> new Color(0x1859DA);
                    case "PUT" -> new Color(0xAD5912);
                    case "DELETE" -> new Color(0xC42950);
                    case "PATCH" -> new Color(0x0975A8);
                    default -> new Color(0x526079);
                };
                end = method == HttpMethod.POST ? new Color(0x893BD0) : start.darker();
            } else {
                double amount = JBColor.isBright() ? .12 : .19;
                start = ColorUtil.mix(background, method == HttpMethod.POST ? new JBColor(0x2868EE, 0x77ACFF) : ink, amount);
                end = ColorUtil.mix(background, method == HttpMethod.POST ? new JBColor(0xA24DE8, 0xD694FF) : ink, amount);
            }
            canvas.setPaint(new GradientPaint(left, y, start, left + pill, y, end));
            canvas.fillRoundRect(left, y, pill, height, height, height);
            canvas.setColor(selected ? Color.WHITE : ink);
            canvas.drawString(text, x + (width - textWidth) / 2f,
                    y + (height - metrics.getHeight()) / 2 + metrics.getAscent());
        } finally {
            canvas.dispose();
        }
    }
}
