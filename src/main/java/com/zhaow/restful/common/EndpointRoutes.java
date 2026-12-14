package com.zhaow.restful.common;

import com.zhaow.restful.navigation.action.RestServiceItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** 每个 URL 对应一组控制器方法，保留同路径的不同 HTTP 方法及不同声明。 */
public final class EndpointRoutes {
    public static final EndpointRoutes EMPTY = new EndpointRoutes(List.of());

    private final Map<String, List<RestServiceItem>> routes = new LinkedHashMap<>();

    public EndpointRoutes(List<RestServiceItem> items) {
        for (RestServiceItem item : items) {
            routes.computeIfAbsent(item.getUrl(), ignored -> new ArrayList<>()).add(item);
        }
        routes.replaceAll((name, group) -> List.copyOf(group));
    }

    public String[] names() {
        return routes.keySet().toArray(String[]::new);
    }

    public List<RestServiceItem> find(String path) {
        return routes.getOrDefault(path, List.of());
    }

    /** IDEA 收到第一批结果后就可能停止消费，完整路径必须先于模糊和占位符匹配。 */
    public boolean process(String pattern, Predicate<String> matches, Predicate<RestServiceItem> consumer,
                           Runnable checkCanceled) {
        checkCanceled.run();
        for (RestServiceItem item : find(pattern)) {
            if (!consumer.test(item)) return false;
        }
        for (var entry : routes.entrySet()) {
            checkCanceled.run();
            String path = entry.getKey();
            if (pattern.equals(path) || !matches.test(path)) continue;
            for (RestServiceItem item : entry.getValue()) {
                if (!consumer.test(item)) return false;
            }
        }
        return true;
    }
}
