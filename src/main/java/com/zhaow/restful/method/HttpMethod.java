package com.zhaow.restful.method;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public enum HttpMethod {
    GET, POST, PUT, DELETE, PATCH, HEAD, OPTIONS, TRACE, CONNECT;

    private static final Map<String, HttpMethod> METHODS = new HashMap<>();

    static {
        for (HttpMethod method : values()) {
            METHODS.put(method.name(), method);
        }
    }

    public static HttpMethod getByRequestMethod(String method) {
        if (method == null || method.isEmpty()) return null;
        // 编辑中的 RequestMethod.PO 等未完成表达式不能中断整个项目的扫描。
        String name = method.substring(method.lastIndexOf('.') + 1).strip().toUpperCase(Locale.ROOT);
        return METHODS.get(name);
    }
}
