package com.zhaow.restful.navigation.action;

import com.intellij.navigation.ChooseByNameContributor;
import com.intellij.navigation.NavigationItem;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.Project;
import com.zhaow.restful.common.EndpointCatalog;
import com.zhaow.restful.common.EndpointRoutes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class GotoRequestMappingContributor implements ChooseByNameContributor {
    private volatile Module myScopeModule;

    public @Nullable Module getScope() {
        return myScopeModule;
    }

    public void setScope(@Nullable Module scopeModule) {
        this.myScopeModule = scopeModule;
    }

    EndpointRoutes routes(Project project) {
        Module scope = myScopeModule;
        return ReadAction.compute(() -> EndpointCatalog.getInstance(project).routes(scope));
    }

    @Override
    public @NotNull String[] getNames(Project project, boolean includeNonProjectItems) {
        return routes(project).names();
    }

    @Override
    public @NotNull NavigationItem[] getItemsByName(String name, String pattern, Project project, boolean includeNonProjectItems) {
        return routes(project).find(name).toArray(NavigationItem[]::new);
    }
}
