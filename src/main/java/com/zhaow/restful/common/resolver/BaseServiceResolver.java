package com.zhaow.restful.common.resolver;


import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiClassOwner;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.zhaow.restful.common.EndpointFilter;
import org.jetbrains.kotlin.psi.KtFile;
import com.intellij.psi.search.GlobalSearchScope;
import com.zhaow.restful.method.RequestPath;
import com.zhaow.restful.method.action.ModuleHelper;
import com.zhaow.restful.navigation.action.RestServiceItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseServiceResolver implements ServiceResolver{
    Module myModule;
    Project myProject;
    private final EndpointFilter filter;

    protected BaseServiceResolver(EndpointFilter filter) {
        this.filter = filter;
    }

    /** 先看声明的包名，再展开方法。Kotlin 源文件的目录与包名可以不同。 */
    protected final boolean acceptsController(PsiClass controller) {
        if (!filter.filtersPackages()) return true;
        PsiFile source = controller.getNavigationElement().getContainingFile();
        if (source instanceof KtFile kotlin) return filter.allowsPackage(kotlin.getPackageFqName().asString());
        if (source instanceof PsiClassOwner java) return filter.allowsPackage(java.getPackageName());
        return filter.allowsPackage("");
    }

    // Resolved once per resolver: reading server.port touches the file index.
    private String hostPrefix;
    private boolean hostPrefixResolved;

    @Override
    @NotNull
    public List<RestServiceItem> findAllSupportedServiceItemsInModule() {
        if (myModule == null) {
            return new ArrayList<>();
        }
        return getRestServiceItemList(myModule.getProject(), GlobalSearchScope.moduleScope(myModule));
    }

    @NotNull
    public abstract List<RestServiceItem> getRestServiceItemList(@NotNull Project project,
                                                                @NotNull GlobalSearchScope globalSearchScope);

    @Override
    @NotNull
    public List<RestServiceItem> findAllSupportedServiceItemsInProject() {
        if (myProject == null && myModule != null) {
            myProject = myModule.getProject();
        }
        if (myProject == null) {
            return new ArrayList<>();
        }
        return getRestServiceItemList(myProject, GlobalSearchScope.projectScope(myProject));
    }

    @NotNull
    protected RestServiceItem createRestServiceItem(PsiElement psiMethod,
                                                    @Nullable String classUriPath,
                                                    RequestPath requestMapping) {
        String requestPath = RequestPath.join(classUriPath, requestMapping.getPath());

        RestServiceItem item = new RestServiceItem(psiMethod, requestMapping.getMethod(), requestPath);
        if (myModule != null) {
            item.setModule(myModule);
            item.setHostPrefix(resolveHostPrefix());
        }
        return item;
    }

    /**
     * Resolved during the scan, where index reads are allowed.
     */
    @Nullable
    private String resolveHostPrefix() {
        if (!hostPrefixResolved) {
            hostPrefixResolved = true;
            hostPrefix = ModuleHelper.create(myModule).getServiceHostPrefix();
        }
        return hostPrefix;
    }
}
