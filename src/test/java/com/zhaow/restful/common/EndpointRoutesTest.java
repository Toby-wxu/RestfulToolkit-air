package com.zhaow.restful.common;

import com.zhaow.restful.navigation.action.RestServiceItem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.*;

class EndpointRoutesTest {
    @Test
    void unfinishedMappingDoesNotInterruptTheNextEndpoint() {
        var partial = new RestServiceItem(null, "RequestMethod.PO", "/editing");
        var valid = new RestServiceItem(null, "RequestMethod.POST", "/ready");
        assertNull(partial.getMethod());
        assertEquals(com.zhaow.restful.method.HttpMethod.POST, valid.getMethod());
        assertEquals(List.of(valid), new EndpointRoutes(List.of(partial, valid)).find("/ready"));
    }

    @Test
    void preservesEveryDeclarationForOnePath() {
        var get = new RestServiceItem(null, "GET", "/users/{id}");
        var post = new RestServiceItem(null, "POST", "/users/{id}");
        var other = new RestServiceItem(null, "GET", "/users/{id}");
        var routes = new EndpointRoutes(List.of(get, post, other));
        assertArrayEquals(new String[]{"/users/{id}"}, routes.names());
        assertEquals(List.of(get, post, other), routes.find("/users/{id}"));
        assertTrue(routes.find("/missing").isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> routes.find("/users/{id}").clear());
    }

    @Test
    void literalMatchPrecedesThirtyResultLimitEvenWhenScannedLast() {
        List<RestServiceItem> items = new ArrayList<>();
        for (int i = 0; i < 5000; i++) items.add(new RestServiceItem(null, "GET", "/api/list" + i));
        var exact = new RestServiceItem(null, "GET", "/api/list");
        items.add(exact);
        var routes = new EndpointRoutes(items);
        var found = new ArrayList<RestServiceItem>();
        boolean completed = routes.process("/api/list", path -> true, item -> {
            found.add(item);
            return found.size() < 30;
        }, () -> {});
        assertFalse(completed);
        assertEquals(30, found.size());
        assertSame(exact, found.get(0));
    }

    @Test
    void exactGroupIsNotReturnedTwiceAndCancellationStopsTraversal() {
        var item = new RestServiceItem(null, "GET", "/endpoint");
        var routes = new EndpointRoutes(List.of(item));
        var found = new ArrayList<RestServiceItem>();
        assertTrue(routes.process("/endpoint", name -> true, found::add, () -> {}));
        assertEquals(List.of(item), found);
        assertThrows(CancellationException.class, () -> routes.process("/other", name -> true, found::add,
                () -> { throw new CancellationException(); }));
    }
}
