package com.zhaow.restful.common;

import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectRootModificationTracker;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.util.PsiModificationTracker;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

/** 仅在后台读动作中解析配置和构建索引。每个项目只保留最近一次查询范围的结果。 */
@Service(Service.Level.PROJECT)
public final class EndpointCatalog {
    private static final Logger LOG = Logger.getInstance(EndpointCatalog.class);
    private final Project project;
    private final AtomicLong refresh = new AtomicLong();
    private volatile Rules rules;
    private volatile SoftReference<Snapshot> last = new SoftReference<>(null);

    private record Rules(VirtualFile file, long stamp, EndpointFilter filter) {}
    private record Version(long psi, long roots, long indexing, long refresh, EndpointFilter filter, Module scope) {}
    private record Snapshot(Version version, EndpointRoutes routes) {}

    public EndpointCatalog(Project project) {
        this.project = project;
    }

    public static EndpointCatalog getInstance(Project project) {
        return project.getService(EndpointCatalog.class);
    }

    public EndpointFilter filter() {
        String base = project.getBasePath();
        VirtualFile file = base == null ? null : LocalFileSystem.getInstance().findFileByPath(base + "/" + EndpointFilter.FILE_NAME);
        if (file == null || file.isDirectory()) {
            rules = null;
            return EndpointFilter.ALL;
        }
        long stamp = file.getModificationStamp();
        Rules current = rules;
        if (current != null && current.file == file && current.stamp == stamp) return current.filter;
        EndpointFilter parsed;
        try {
            if (file.getLength() > 65536) throw new IOException("Filter file exceeds 64 KiB");
            parsed = EndpointFilter.parse(new String(file.contentsToByteArray(), StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("Cannot read " + EndpointFilter.FILE_NAME + ", using the last valid filters", e);
            parsed = current == null ? EndpointFilter.ALL : current.filter;
        }
        rules = new Rules(file, stamp, parsed);
        return parsed;
    }

    public EndpointRoutes routes(@Nullable Module selected) {
        ProgressManager.checkCanceled();
        DumbService dumb = DumbService.getInstance(project);
        // 索引未就绪时的空结果不能写入缓存，弹窗会在退出索引模式后重查。
        if (dumb.isDumb()) return EndpointRoutes.EMPTY;
        EndpointFilter filter = filter();
        Module scope = selected != null && !selected.isDisposed() && filter.allowsModule(selected.getName()) ? selected : null;
        Version version = new Version(PsiModificationTracker.getInstance(project).getModificationCount(),
                ProjectRootModificationTracker.getInstance(project).getModificationCount(),
                dumb.getModificationTracker().getModificationCount(), refresh.get(), filter, scope);
        Snapshot snapshot = last.get();
        if (snapshot != null && version.equals(snapshot.version)) return snapshot.routes;

        EndpointRoutes routes = new EndpointRoutes(ServiceHelper.search(project, scope, filter));
        ProgressManager.checkCanceled();
        last = new SoftReference<>(new Snapshot(version, routes));
        return routes;
    }

    public void invalidate() {
        refresh.incrementAndGet();
        last.clear();
    }
}
