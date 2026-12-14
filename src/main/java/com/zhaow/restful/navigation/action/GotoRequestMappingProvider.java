package com.zhaow.restful.navigation.action;


import com.intellij.ide.actions.searcheverywhere.FoundItemDescriptor;
import com.intellij.ide.util.gotoByName.ChooseByNameViewModel;
import com.intellij.ide.util.gotoByName.DefaultChooseByNameItemProvider;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.psi.PsiElement;
import com.intellij.util.Processor;
import com.intellij.util.indexing.FindSymbolParameters;
import com.zhaow.utils.ToolkitUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The default provider runs a second pass over the names it already accepted
 * ({@code matchQualifiedName}), comparing them with a plain {@code MinusculeMatcher}. That pass
 * knows nothing about path variables, so every Ant hit between a declared {@code /x/{id}} and the
 * concrete {@code /x/2} the user typed was thrown away. Matching is decided once, by the model.
 */
public class GotoRequestMappingProvider extends DefaultChooseByNameItemProvider {

    public GotoRequestMappingProvider(@Nullable PsiElement context) {
        super(context);
    }

    /**
     * Kept alongside the {@link FindSymbolParameters} overload on purpose: recent builds route every
     * {@code filterElements} entry point through that one, but the String-shaped entry still exists and
     * older builds are free to reach it directly.
     */
    @Override
    public boolean filterElementsWithWeights(@NotNull ChooseByNameViewModel base,
                                             @NotNull String pattern,
                                             boolean everywhere,
                                             @NotNull ProgressIndicator indicator,
                                             @NotNull Processor<? super FoundItemDescriptor<?>> consumer) {
        return filterServices(base, ToolkitUtil.removeRedundancyMarkup(pattern), indicator, consumer);
    }

    @Override
    public boolean filterElementsWithWeights(@NotNull ChooseByNameViewModel base,
                                             @NotNull FindSymbolParameters parameters,
                                             @NotNull ProgressIndicator indicator,
                                             @NotNull Processor<? super FoundItemDescriptor<?>> consumer) {
        return filterServices(base,
                ToolkitUtil.removeRedundancyMarkup(parameters.getCompletePattern()),
                indicator,
                consumer);
    }

    private static boolean filterServices(@NotNull ChooseByNameViewModel base,
                                          @NotNull String pattern,
                                          @NotNull ProgressIndicator indicator,
                                          @NotNull Processor<? super FoundItemDescriptor<?>> consumer) {
        if (!(base.getModel() instanceof GotoRequestMappingModel model)) return true;
        indicator.checkCanceled();
        // 同一次查询始终使用同一份路径表，切换模块时旧任务不会覆盖新任务的数据。
        var routes = model.getContributor().routes(model.getProject());
        return routes.process(pattern, GotoRequestMappingModel.matcherFor(pattern), item -> {
            indicator.checkCanceled();
            return !model.accepts(item) || consumer.process(new FoundItemDescriptor<>(item, 0));
        }, indicator::checkCanceled);
    }
}
