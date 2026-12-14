/*
 * Copyright 2000-2017 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.zhaow.restful.navigation.action;

import com.intellij.ide.util.gotoByName.ChooseByNameItemProvider;
import com.intellij.ide.util.gotoByName.ChooseByNameModel;
import com.intellij.ide.util.gotoByName.ChooseByNamePopup;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.keymap.KeymapUtil;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.util.ui.JBUI;
import com.zhaow.utils.ToolkitUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import static com.zhaow.utils.RestfulToolkitBundle.message;

public class RestServiceChooseByNamePopup extends ChooseByNamePopup {
  public static final Key<RestServiceChooseByNamePopup> CHOOSE_BY_NAME_POPUP_IN_PROJECT_KEY = new Key<>("ChooseByNamePopup");

  protected RestServiceChooseByNamePopup(@Nullable Project project, @NotNull ChooseByNameModel model, @NotNull ChooseByNameItemProvider provider, @Nullable ChooseByNamePopup oldPopup, @Nullable String predefinedText, boolean mayRequestOpenInCurrentWindow, int initialIndex) {
    super(project, model, provider, oldPopup, predefinedText, mayRequestOpenInCurrentWindow, initialIndex);
  }

  private @NotNull List<JComponent> myToolComponents = List.of();
  private final JLabel resultCount = new JLabel();
  private RestSearchFooter footer;

  private boolean usesToolbarUi() {
    return getModel() instanceof GotoRequestMappingModel model && model.usesToolbarUi();
  }

  /**
   * Drop-downs for the caption row, in display order. {@code ChooseByNameBase#setToolArea} cannot be
   * used: {@code ChooseByNameFilter} claims that single slot from its own constructor.
   */
  public void setToolComponents(@NotNull List<JComponent> components) {
    myToolComponents = components;
  }

  @Override
  protected void showTextFieldPanel() {
    installToolbar();
    super.showTextFieldPanel();
    if (myProject == null) return;
    // 代码刚输入且尚未提交给 PSI 时，首轮查询可能仍读取旧声明，不要求用户再敲一次键。
    PsiDocumentManager documents = PsiDocumentManager.getInstance(myProject);
    if (documents.hasUncommitedDocuments()) {
      documents.performWhenAllCommitted(this::refreshSearch);
    }
    myProject.getMessageBus().connect(this).subscribe(DumbService.DUMB_MODE, new DumbService.DumbModeListener() {
      @Override
      public void exitDumbMode() {
        SwingUtilities.invokeLater(RestServiceChooseByNamePopup.this::refreshSearch);
      }
    });
    if (DumbService.isDumb(myProject)) resultCount.setText(message("toolkit.goto.indexing"));
  }

  private void refreshSearch() {
    if (!checkDisposed() && !myProject.isDisposed() && getTextField().isShowing() && !getTrimmedText().isEmpty()) {
      rebuildList(false);
    }
  }

  private void installToolbar() {
    if (footer != null || myToolComponents.isEmpty()) return;
    Container parent = getTextField().getParent();
    if (!(parent instanceof JComponent panel) || panel.getComponentCount() == 0
            || !(panel.getComponent(0) instanceof JPanel caption)
            || !(caption.getLayout() instanceof BorderLayout layout)) return;

    // 平台工具栏有隐藏按钮的占位，独立排列筛选框以免挤压右侧文字。
    JPanel filters = new JPanel();
    filters.setOpaque(false);
    filters.setLayout(new BoxLayout(filters, BoxLayout.X_AXIS));
    for (JComponent selector : myToolComponents) {
      if (filters.getComponentCount() > 0) filters.add(Box.createHorizontalStrut(JBUI.scale(6)));
      filters.add(selector);
    }
    Component tools = layout.getLayoutComponent(BorderLayout.EAST);
    if (tools != null) caption.remove(tools);
    caption.add(filters, BorderLayout.EAST);
    if (!usesToolbarUi() || !(layout.getLayoutComponent(BorderLayout.WEST) instanceof JLabel title)) return;

    RestSearchUi.styleHeader(panel, caption, title, getTextField(), resultCount);
    footer = new RestSearchFooter(KeymapUtil.getFirstKeyboardShortcutText(IdeActions.ACTION_GOTO_BACK),
                                  KeymapUtil.getFirstKeyboardShortcutText(IdeActions.ACTION_GOTO_FORWARD));
    myList.setBorder(JBUI.Borders.empty(6, 0));
    myList.setVisibleRowCount(10);
    // 固定的是测量时的最小列宽，垂直列表会填满视口。
    myList.setFixedCellWidth(JBUI.scale(320));
  }

  @Override
  public String getAdText() {
    return footer == null ? super.getAdText() : null;
  }

  @Override
  protected void chosenElementMightChange() {
    super.chosenElementMightChange();
    if (footer != null) footer.setSource(selectedLocation());
  }

  private String selectedLocation() {
    return myList.getSelectedValue() instanceof RestServiceItem item ? RestServiceCellRenderer.sourceLocation(item) : "";
  }

  @Override
  protected void hideList() {
    super.hideList();
    if (footer != null) {
      resultCount.setText(getTrimmedText().isEmpty() ? "" :
              DumbService.isDumb(myProject) ? message("toolkit.goto.indexing") : message("toolkit.goto.no.matches"));
    }
  }

  @Override
  protected void showList() {
    if (footer == null) {
      super.showList();
      return;
    }
    ListModel<?> model = myList.getModel();
    int count = 0;
    for (int i = 0; i < model.getSize(); i++) {
      if (model.getElementAt(i) instanceof RestServiceItem) count++;
    }
    resultCount.setText(message("toolkit.goto.results", count));
    footer.setSource(selectedLocation());

    // ChooseByName 按滚动面板的首选尺寸创建下拉窗，预留独立页脚的高度。
    if (SwingUtilities.getAncestorOfClass(JScrollPane.class, myList) instanceof JScrollPane scroll) {
      scroll.setPreferredSize(null);
      Dimension size = scroll.getPreferredSize();
      size.height += footer.getPreferredSize().height + JBUI.scale(2);
      if (getTextField().isShowing()) {
        Rectangle bounds = getTextField().getGraphicsConfiguration().getBounds();
        int remaining = bounds.y + bounds.height - getTextField().getLocationOnScreen().y
                - getTextField().getHeight() - JBUI.scale(64);
        size.height = Math.min(size.height, Math.max(JBUI.scale(100), remaining));
      }
      scroll.setPreferredSize(size);
    }
    super.showList();
    if (myDropdownPopup == null || myDropdownPopup.isDisposed()) return;
    JComponent content = myDropdownPopup.getContent();
    if (footer.getParent() == content) return;
    if (content.getLayout() instanceof BorderLayout layout && layout.getLayoutComponent(BorderLayout.SOUTH) == null) {
      content.add(footer, BorderLayout.SOUTH);
      content.revalidate();
      content.repaint();
    } else {
      myDropdownPopup.setAdText(selectedLocation(), SwingConstants.LEFT);
    }
  }

  public static RestServiceChooseByNamePopup createPopup(final Project project,
                                                         @NotNull final ChooseByNameModel model,
                                                         @NotNull ChooseByNameItemProvider provider,
                                                         @Nullable final String predefinedText,
                                                         boolean mayRequestOpenInCurrentWindow,
                                                         final int initialIndex) {
      if (!StringUtil.isEmptyOrSpaces(predefinedText)) {
          return new RestServiceChooseByNamePopup(project, model, provider, null, predefinedText, mayRequestOpenInCurrentWindow, initialIndex);
      }

    final RestServiceChooseByNamePopup oldPopup = project == null ? null : project.getUserData(CHOOSE_BY_NAME_POPUP_IN_PROJECT_KEY);
    if (oldPopup != null) {
      oldPopup.close(false);
    }
    RestServiceChooseByNamePopup newPopup = new RestServiceChooseByNamePopup(project, model, provider, oldPopup, predefinedText, mayRequestOpenInCurrentWindow, initialIndex);

    if (project != null) {
      project.putUserData(CHOOSE_BY_NAME_POPUP_IN_PROJECT_KEY, newPopup);
    }
    return newPopup;
  }

  @Override
  public String transformPattern(String pattern) {
    final ChooseByNameModel model = getModel();
    return getTransformedPattern(pattern, model);
  }

//TODO: resolve PathVariable
  public static String getTransformedPattern(String pattern, ChooseByNameModel model) {
    if (! (model instanceof GotoRequestMappingModel) ) {
      return pattern;
    }

    pattern = ToolkitUtil.removeRedundancyMarkup(pattern);;
    return pattern;
  }


  @Nullable
  public String getMemberPattern() {
    final String enteredText = getTrimmedText();
    final int index = enteredText.lastIndexOf('#');
    if (index == -1) {
      return null;
    }

    String name = enteredText.substring(index + 1).trim();
    return StringUtil.isEmptyOrSpaces(name) ? null : name;
  }

/*  public void repaintList() {
    myRepaintQueue.cancelAllUpdates();
    myRepaintQueue.queue(new Update(this) {
      @Override
      public void run() {
        RestServiceChooseByNamePopup.this.repaintListImmediate();
      }
    });
  }*/

}
