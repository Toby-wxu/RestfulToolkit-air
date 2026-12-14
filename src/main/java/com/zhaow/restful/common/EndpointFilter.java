package com.zhaow.restful.common;

import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

/** 项目扫描范围。模块使用完整名称匹配，包按声明的包名及其子包匹配，排除优先。 */
public final class EndpointFilter {
    public static final String FILE_NAME = ".restfultoolkit.properties";
    public static final EndpointFilter ALL = new EndpointFilter(new Properties());

    private final List<Pattern> includedModules;
    private final List<Pattern> excludedModules;
    private final List<String> includedPackages;
    private final List<String> excludedPackages;

    private EndpointFilter(Properties properties) {
        includedModules = modules(properties.getProperty("modules.include", ""));
        excludedModules = modules(properties.getProperty("modules.exclude", ""));
        includedPackages = packages(properties.getProperty("packages.include", ""));
        excludedPackages = packages(properties.getProperty("packages.exclude", ""));
    }

    public static EndpointFilter parse(String text) throws IOException {
        Properties properties = new Properties();
        properties.load(new StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text));
        return new EndpointFilter(properties);
    }

    private static List<Pattern> modules(String value) {
        return Arrays.stream(value.split(",")).map(String::strip).filter(s -> !s.isEmpty())
                .map(s -> Pattern.compile(Pattern.quote(s).replace("*", "\\E.*\\Q")))
                .toList();
    }

    private static List<String> packages(String value) {
        return Arrays.stream(value.split(","))
                .map(s -> s.strip().replace('/', '.').replaceAll("^\\.+|[.*]+$", ""))
                .filter(s -> !s.isEmpty()).toList();
    }

    public boolean filtersModules() {
        return !includedModules.isEmpty() || !excludedModules.isEmpty();
    }

    public boolean filtersPackages() {
        return !includedPackages.isEmpty() || !excludedPackages.isEmpty();
    }

    public boolean allowsModule(String name) {
        return (includedModules.isEmpty() || includedModules.stream().anyMatch(p -> p.matcher(name).matches()))
                && excludedModules.stream().noneMatch(p -> p.matcher(name).matches());
    }

    public boolean allowsPackage(String name) {
        return (includedPackages.isEmpty() || matchesPackage(includedPackages, name))
                && !matchesPackage(excludedPackages, name);
    }

    private static boolean matchesPackage(List<String> prefixes, String name) {
        for (String prefix : prefixes) {
            if (name.equals(prefix) || name.startsWith(prefix + ".")) return true;
        }
        return false;
    }
}
