package me.tuhin47.searchspec;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordNavigationManagerTest {

    @Test
    void respectsRequestedPageWhenAllIsFalse() {
        var request = new MockHttpServletRequest();
        request.setParameter("all", "false");
        request.setParameter("size", "5");
        request.setParameter("page", "2");

        var pageable = RecordNavigationManager.getPageable(request);

        assertEquals(5, pageable.getPageSize());
        assertEquals(2, pageable.getPageNumber());
    }

    @Test
    void returnsAllRecordsOnlyWhenExplicitlyRequested() {
        var request = new MockHttpServletRequest();
        request.setParameter("all", "true");

        var pageable = RecordNavigationManager.getPageable(request);

        assertEquals(Integer.MAX_VALUE, pageable.getPageSize());
        assertEquals(0, pageable.getPageNumber());
    }
}