package vn.ubnd.doan.controller;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class ListPageTest {
    private static ListPage<String> page(String q, String filter, String index) {
        return ListPage.build("/thong-bao", q, filter, index,
            List.of("Đơn số 1", "Đơn số 2", "Đơn số 3", "Văn bản"), s -> s,
            List.of(new ListPage.Choice<>("don", "Đơn", s -> s.startsWith("Đơn"))), 2, 0);
    }

    @Test void filtersBeforePagingAndClampsBounds() {
        var page = page("DON so", "don", "99");
        assertEquals(2, page.number());
        assertEquals(3, page.total());
        assertEquals(List.of("Đơn số 3"), page.items());
        assertEquals("/thong-bao?trang=2&loc=don&q=DON%20so", page.currentUrl());
        assertEquals(1, page("", "", "-1").number());
        assertEquals(1, page("", "", "x").number());
    }

    @Test void escapesQueryAndHandlesEmptyResults() {
        var page = page("a&b", "unknown", "2");
        assertEquals(0, page.total());
        assertEquals(0, page.first());
        assertEquals("", page.filter());
        assertEquals("/thong-bao?trang=1&q=a%26b", page.currentUrl());
        assertEquals(3, page("", "", "").tabs().get(1).count());
    }

    @Test void successfulWritesUseSpecificMessages() {
        assertTrue(Web.successMessage("saveProfile").contains("lưu"));
        assertTrue(Web.successMessage("updateTask").contains("cập nhật"));
        assertTrue(Web.successMessage("deleteItem").contains("xóa"));
        assertTrue(Web.successMessage("createEvent").contains("thêm"));
    }
}
