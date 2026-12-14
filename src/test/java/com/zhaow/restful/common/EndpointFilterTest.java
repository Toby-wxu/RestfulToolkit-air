package com.zhaow.restful.common;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class EndpointFilterTest {
    @Test
    void emptySettingsKeepAllModulesAndPackages() throws IOException {
        EndpointFilter filter = EndpointFilter.parse("# no rules\nmodules.include= ,\npackages.exclude=");
        assertFalse(filter.filtersModules());
        assertFalse(filter.filtersPackages());
        assertTrue(filter.allowsModule("gateway"));
        assertTrue(filter.allowsPackage(""));
    }

    @Test
    void moduleRulesAreAnchoredAndExclusionsWin() throws IOException {
        var filter = EndpointFilter.parse("\uFEFFmodules.include=lims-*, demo.main,api+v2\nmodules.exclude=*-test, *-old-*");
        assertTrue(filter.allowsModule("lims-service"));
        assertTrue(filter.allowsModule("demo.main"));
        assertTrue(filter.allowsModule("api+v2"));
        assertFalse(filter.allowsModule("apiiv2"));
        assertFalse(filter.allowsModule("demoXmain"));
        assertFalse(filter.allowsModule("lims-service-test"));
        assertFalse(filter.allowsModule("lims-old-main"));
        assertFalse(filter.allowsModule("other-lims-service"));
    }

    @Test
    void packagePrefixesStopAtSegmentBoundaries() throws IOException {
        var filter = EndpointFilter.parse("packages.include=com.demo.api,/org/example/web/\npackages.exclude=com.demo.api.internal.**");
        assertTrue(filter.allowsPackage("com.demo.api"));
        assertTrue(filter.allowsPackage("com.demo.api.v2"));
        assertTrue(filter.allowsPackage("org.example.web"));
        assertFalse(filter.allowsPackage("com.demo.api.internal"));
        assertFalse(filter.allowsPackage("com.demo.api.internal.admin"));
        assertFalse(filter.allowsPackage("com.demo.apis"));
        assertFalse(filter.allowsPackage(""));
    }

    @Test
    void excludesCanBeUsedAlone() throws IOException {
        var filter = EndpointFilter.parse("modules.exclude=demo*\npackages.exclude=com.example.generated");
        assertFalse(filter.allowsModule("demo.main"));
        assertTrue(filter.allowsModule("service"));
        assertFalse(filter.allowsPackage("com.example.generated.client"));
        assertTrue(filter.allowsPackage("com.example.generated2"));
    }

    @Test
    void packagedTemplateDoesNotHideAnyEndpoints() throws IOException {
        try (var template = getClass().getResourceAsStream("/restfultoolkit.properties.example")) {
            assertNotNull(template);
            var filter = EndpointFilter.parse(new String(template.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            assertFalse(filter.filtersModules());
            assertFalse(filter.filtersPackages());
        }
    }
}
