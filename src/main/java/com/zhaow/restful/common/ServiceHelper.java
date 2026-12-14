package com.zhaow.restful.common;

import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.project.Project;
import com.intellij.psi.search.GlobalSearchScope;
import com.zhaow.restful.common.resolver.JaxrsResolver;
import com.zhaow.restful.common.resolver.SpringResolver;
import com.zhaow.restful.navigation.action.RestServiceItem;
import com.zhaow.restful.navigator.RestServiceProject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 搜索和服务树共用同一套扫描范围。 */
public final class ServiceHelper {
    private ServiceHelper() {}

    public static List<RestServiceProject> buildRestServiceProjectListUsingResolver(Project project) {
        EndpointFilter filter = EndpointCatalog.getInstance(project).filter();
        List<RestServiceProject> projects = new ArrayList<>();
        for (Module module : ModuleManager.getInstance(project).getModules()) {
            ProgressManager.checkCanceled();
            if (!filter.allowsModule(module.getName())) continue;
            // 只有服务树需要解析模块端口及上下文路径。
            List<RestServiceItem> items = new SpringResolver(module, filter).findAllSupportedServiceItemsInModule();
            items.addAll(new JaxrsResolver(module, filter).findAllSupportedServiceItemsInModule());
            if (!items.isEmpty()) projects.add(new RestServiceProject(module, items));
        }
        return projects;
    }

    static List<RestServiceItem> search(Project project, @Nullable Module selected, EndpointFilter filter) {
        GlobalSearchScope scope;
        if (selected != null) {
            scope = GlobalSearchScope.moduleScope(selected);
        } else if (filter.filtersModules()) {
            List<GlobalSearchScope> scopes = new ArrayList<>();
            for (Module module : ModuleManager.getInstance(project).getModules()) {
                if (filter.allowsModule(module.getName())) scopes.add(GlobalSearchScope.moduleScope(module));
            }
            if (scopes.isEmpty()) return List.of();
            scope = GlobalSearchScope.union(scopes);
        } else {
            scope = GlobalSearchScope.projectScope(project);
        }
        // 在注解索引查询前限定模块，避免逐模块重复查询。
        List<RestServiceItem> items = new SpringResolver(project, filter).getRestServiceItemList(project, scope);
        items.addAll(new JaxrsResolver(project, filter).getRestServiceItemList(project, scope));
        return items;
    }
}
