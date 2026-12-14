package com.zhaow.restful.navigator;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.zhaow.restful.common.EndpointFilter;
import com.zhaow.utils.RestfulToolkitBundle;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 只在用户主动点击时创建空配置，已有文件直接打开。 */
public final class EditEndpointFiltersAction extends DumbAwareAction {
    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        if (project == null || project.getBasePath() == null) return;
        Path path = Path.of(project.getBasePath(), EndpointFilter.FILE_NAME);
        var app = ApplicationManager.getApplication();
        app.executeOnPooledThread(() -> {
            try {
                if (!Files.exists(path)) {
                    try (InputStream template = getClass().getResourceAsStream("/restfultoolkit.properties.example")) {
                        if (template == null) throw new IOException("Missing filter template");
                        Files.copy(template, path);
                    } catch (FileAlreadyExistsException ignored) {
                        // 两次点击并发创建时仍打开先写入的文件。
                    }
                }
                VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path);
                if (file == null || file.isDirectory()) throw new IOException(path.toString());
                app.invokeLater(() -> {
                    if (!project.isDisposed()) FileEditorManager.getInstance(project).openFile(file, true);
                });
            } catch (IOException e) {
                app.invokeLater(() -> {
                    if (!project.isDisposed()) Messages.showErrorDialog(project,
                            RestfulToolkitBundle.message("toolkit.filter.open.error", e.getMessage()), "RESTful Toolkit");
                });
            }
        });
    }
}
