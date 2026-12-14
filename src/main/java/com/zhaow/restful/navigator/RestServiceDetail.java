package com.zhaow.restful.navigator;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorFontType;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.util.SystemInfo;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBPanel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import com.zhaow.restful.common.HttpMethodBadge;
import com.zhaow.restful.common.RequestHelper;
import com.zhaow.restful.method.HttpMethod;
import com.zhaow.utils.JsonUtils;
import com.zhaow.utils.ToolkitUtil;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.zhaow.utils.RestfulToolkitBundle.message;

@Service(Service.Level.PROJECT)
public final class RestServiceDetail extends JBPanel<RestServiceDetail> {
    public JBTextField urlField;
    public JPanel urlPanel;
    public JTextField methodField;
    public JButton sendButton;
    public JTabbedPane requestTabbedPane;

    public RSyntaxTextArea requestParamsTextArea;
    public RSyntaxTextArea requestBodyTextArea;
    public RSyntaxTextArea responseTextArea;

    public RestServiceDetail(Project project) {
        super();
        initComponent();
    }

    public static RestServiceDetail getInstance(Project p) {
        return p.getService(RestServiceDetail.class);
    }

    public void initComponent() {
        initUI();
        initActions();
        initTab();
    }

    private void initActions() {
        bindSendButtonActionListener();
        bindUrlTextActionListener();
    }

    public void initTab() {
        addRequestTabbedPane("JSON", createTextArea("", SyntaxConstants.SYNTAX_STYLE_JSON));
    }

    private void initUI() {
        setLayout(new BorderLayout());
        urlPanel.removeAll();
        urlPanel.setLayout(new BorderLayout(JBUI.scale(5), 0));
        urlPanel.setBorder(JBUI.Borders.empty(9, 8, 6, 8));
        methodField.setHorizontalAlignment(SwingConstants.CENTER);
        methodField.setFont(UIUtil.getLabelFont().deriveFont(Font.BOLD));
        methodField.setColumns(7);
        methodField.getAccessibleContext().setAccessibleName("HTTP");
        urlField.getEmptyText().setText(message("toolkit.navigator.start"));
        urlField.getAccessibleContext().setAccessibleName(message("toolkit.navigator.url"));
        urlField.setAutoscrolls(true);
        sendButton.setText(message("toolkit.navigator.send"));
        sendButton.setIcon(IconLoader.getIcon("/icons/send.svg", RestServiceDetail.class));
        sendButton.setHorizontalTextPosition(SwingConstants.RIGHT);
        sendButton.setEnabled(!urlField.getText().isBlank());
        urlPanel.add(methodField, BorderLayout.WEST);
        urlPanel.add(urlField, BorderLayout.CENTER);
        urlPanel.add(sendButton, BorderLayout.EAST);
        add(urlPanel, BorderLayout.NORTH);

        add(requestTabbedPane, BorderLayout.CENTER);
        String shortcut = SystemInfo.isMac ? "⌘ Enter" : "Ctrl + Enter";
        JLabel tips = new JLabel(shortcut + "  " + message("toolkit.navigator.format")
                + "     ·     " + message("toolkit.navigator.copy"));
        tips.setBorder(JBUI.Borders.empty(6, 12));
        tips.setFont(UIUtil.getLabelFont(UIUtil.FontSize.SMALL));
        tips.setForeground(new JBColor(0x606B7E, 0xAAB2C0));
        tips.setToolTipText(tips.getText());
        add(tips, BorderLayout.SOUTH);
    }

    private void bindSendButtonActionListener() {
        sendButton.addActionListener(e -> {
            // Swing components may only be read here: actionPerformed runs on the EDT.
            final String requestUrl = buildRequestUrl();
            final String method = methodField.getText();
            final String requestBody =
                    requestBodyTextArea == null ? "" : requestBodyTextArea.getText();

            ProgressManager.getInstance().run(new Task.Backgroundable(null, "Sending Request") {
                @Override
                public void run(@NotNull ProgressIndicator indicator) {
                    indicator.setIndeterminate(true);
                    final String response;
                    if (!requestBody.isBlank()) {
                        response = RequestHelper.postRequestBodyWithJson(requestUrl, requestBody);
                    } else {
                        response = RequestHelper.request(requestUrl, method);
                    }
                    if (indicator.isCanceled()) {
                        return;
                    }
                    // addResponseTabPanel mutates the JTabbedPane, so it must be back on the EDT.
                    ApplicationManager.getApplication().invokeLater(
                            () -> addResponseTabPanel(response == null ? requestUrl : response));
                }
            });

        });
    }

    /**
     * Substitute {placeholder} path variables and append the remaining params as a query string.
     */
    @NotNull
    private String buildRequestUrl() {
        String url = urlField.getText();
        if (requestParamsTextArea == null) {
            return url;
        }

        String requestParamsText = requestParamsTextArea.getText();
        Map<String, String> paramMap = ToolkitUtil.textToParamMap(requestParamsText);
        for (Map.Entry<String, String> entry : paramMap.entrySet()) {
            // Both the key (regex) and the value (replacement) come from user text.
            String pattern = "\\{" + Pattern.quote(entry.getKey()) + "[\\s\\S]*?}";
            url = url.replaceFirst(pattern, Matcher.quoteReplacement(entry.getValue()));
        }

        String params = ToolkitUtil.textToRequestParam(requestParamsText);
        if (!params.isEmpty()) {
            url += (url.contains("?") ? "&" : "?") + params;
        }
        return url;
    }

    private void bindUrlTextActionListener() {
        urlField.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                sendButton.setEnabled(!urlField.getText().isBlank());
            }
        });
        updateMethodColor();
        methodField.getDocument().addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                updateMethodColor();
            }
        });
        methodField.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                super.mousePressed(e);
                methodField.selectAll();
            }
        });
    }


    private void updateMethodColor() {
        for (HttpMethod method : HttpMethod.values()) {
            if (method.name().equalsIgnoreCase(methodField.getText())) {
                methodField.setForeground(HttpMethodBadge.foreground(method));
                return;
            }
        }
        methodField.setForeground(UIUtil.getTextFieldForeground());
    }

    public void addRequestParamsTab(String requestParams) {
        StringBuilder paramBuilder = new StringBuilder();

        if (requestParams != null && !requestParams.isBlank()) {
            String[] paramArray = requestParams.split("&");
            for (String paramPairStr : paramArray) {
                String[] paramPair = paramPairStr.split("=");

                String param = paramPair[0];
                String value = paramPairStr.substring(param.length() + 1);
                paramBuilder.append(param).append(" : ").append(value).append("\n");
            }
        }

        if (requestParamsTextArea == null) {
            requestParamsTextArea = createTextArea(paramBuilder.toString(), SyntaxConstants.SYNTAX_STYLE_NONE);
        } else {
            requestParamsTextArea.setText(paramBuilder.toString());
        }

        addRequestTabbedPane(message("toolkit.navigator.params"), requestParamsTextArea);
    }

    public void addRequestBodyTabPanel(String text) {
        String reqBodyTitle = message("toolkit.navigator.body");
        if (requestBodyTextArea == null) {
            requestBodyTextArea = createTextArea(text, SyntaxConstants.SYNTAX_STYLE_JSON);
        } else {
            requestBodyTextArea.setText(text);
        }
        addRequestTabbedPane(reqBodyTitle, this.requestBodyTextArea);
    }


    public void addRequestTabbedPane(String title, RSyntaxTextArea jTextArea) {
        jTextArea.setCaretPosition(0);
        RTextScrollPane jbScrollPane = new RTextScrollPane(jTextArea);
        jbScrollPane.setBorder(JBUI.Borders.customLineTop(JBColor.border()));
        var gutter = jbScrollPane.getGutter();
        gutter.setBackground(jTextArea.getBackground());
        gutter.setLineNumberColor(UIUtil.getContextHelpForeground());
        gutter.setBorderColor(JBColor.border());
        gutter.setLineNumberFont(jTextArea.getFont());
        requestTabbedPane.addTab(title, jbScrollPane);
        requestTabbedPane.setSelectedComponent(jbScrollPane);
    }


    public void addResponseTabPanel(String text) {
        //FIXME RSyntaxTextArea 中文乱码
        String responseTabTitle = message("toolkit.navigator.response");
        if (responseTextArea == null) {
            responseTextArea = createTextArea(text, SyntaxConstants.SYNTAX_STYLE_JSON);
            addRequestTabbedPane(responseTabTitle, responseTextArea);
        } else {
            Component componentAt = null;
            responseTextArea.setText(text);
            int tabCount = requestTabbedPane.getTabCount();
            for (int i = 0; i < tabCount; i++) {
                if (requestTabbedPane.getTitleAt(i).equals(responseTabTitle)) {
                    componentAt = requestTabbedPane.getComponentAt(i);
                    requestTabbedPane.addTab(responseTabTitle, componentAt);
                    requestTabbedPane.setSelectedComponent(componentAt);
                    break;
                }
            }
            if (componentAt == null) {
                addRequestTabbedPane(responseTabTitle, responseTextArea);
            }
        }
    }

    @NotNull
    public RSyntaxTextArea createTextArea(String text, String style) {
        Font font = getTextAreaFont();

        RSyntaxTextArea jTextArea = new RSyntaxTextArea(text);
        jTextArea.setFont(font);
        jTextArea.setSyntaxEditingStyle(style);
        jTextArea.setCodeFoldingEnabled(true);

        jTextArea.setMargin(JBUI.insets(6, 8));
        jTextArea.setForeground(new JBColor(0x27282E, 0xDFE1E5));
        jTextArea.setBackground(new JBColor(0xFFFFFF, 0x1E1F22));
        jTextArea.setCaretColor(jTextArea.getForeground());
        jTextArea.setSelectionColor(new JBColor(0xC9DEFF, 0x2B4C7E));
        jTextArea.setCurrentLineHighlightColor(new JBColor(0xF3F6FC, 0x282D36));
        // RSyntaxTextArea 默认 JSON 色板在深色背景下仍有黑色标点。
        var scheme = jTextArea.getSyntaxScheme();
        for (var token : scheme.getStyles()) {
            if (token != null) token.foreground = jTextArea.getForeground();
        }
        scheme.getStyle(Token.VARIABLE).foreground = new JBColor(0x6342A6, 0xC6A5FF);
        scheme.getStyle(Token.LITERAL_STRING_DOUBLE_QUOTE).foreground = new JBColor(0x087654, 0x78CB9E);
        scheme.getStyle(Token.LITERAL_NUMBER_DECIMAL_INT).foreground = new JBColor(0x2459BE, 0x83B2FF);
        scheme.getStyle(Token.LITERAL_BOOLEAN).foreground = new JBColor(0xA55308, 0xFFB46F);
        // 编辑器按接口复用，监听器只安装一次。
        jTextArea.addKeyListener(new TextAreaKeyAdapter(jTextArea));
        jTextArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() > 1) {
                    CopyPasteManager.getInstance().setContents(new StringSelection(jTextArea.getText()));
                }
            }
        });
        return jTextArea;
    }

    public Font getTextAreaFont() {
        return EditorColorsManager.getInstance().getGlobalScheme().getFont(EditorFontType.PLAIN);
    }

    public void resetRequestTabbedPane() {
        this.requestTabbedPane.removeAll();
        resetTextComponent(requestParamsTextArea);
        resetTextComponent(requestBodyTextArea);
        resetTextComponent(responseTextArea);
    }

    private void resetTextComponent(JTextArea textComponent) {
        if (textComponent != null && !textComponent.getText().isBlank()) {
            textComponent.setText("");
        }
    }

    public void setMethodValue(String method) {
        methodField.setText(String.valueOf(method));
    }

    public void setUrlValue(String url) {
        urlField.setText(url);
        urlField.setCaretPosition(0);
    }

    private class TextAreaKeyAdapter extends KeyAdapter {
        private final JTextArea jTextArea;

        public TextAreaKeyAdapter(JTextArea jTextArea) {
            this.jTextArea = jTextArea;
        }

        @Override
        public void keyPressed(KeyEvent event) {
            super.keyPressed(event);
            if ((event.getKeyCode() == KeyEvent.VK_ENTER)
                    && (event.isControlDown() || event.isMetaDown())) {
                String oldValue = jTextArea.getText();
                if (!JsonUtils.isValidJson(oldValue)) {
                    return;
                }
                jTextArea.setText(JsonUtils.format(oldValue));
            }
        }
    }


}
