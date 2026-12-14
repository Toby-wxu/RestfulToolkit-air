package com.zhaow.restful.navigator;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.project.Project;
import com.zhaow.restful.common.EndpointCatalog;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RefreshProjectAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent e) {
      final Project project = getProject(e.getDataContext());
      if (project == null) {
        return;
      }

      RestServicesNavigator servicesNavigator = RestServicesNavigator.getInstance(project);

      EndpointCatalog.getInstance(project).invalidate();
      servicesNavigator.scheduleStructureUpdate();
    }

  @Nullable
  public static Project getProject(DataContext context) {
    return CommonDataKeys.PROJECT.getData(context);
  }
}
