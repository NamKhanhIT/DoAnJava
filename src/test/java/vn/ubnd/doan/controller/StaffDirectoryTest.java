package vn.ubnd.doan.controller;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.ubnd.doan.service.J;

class StaffDirectoryTest {
    private StaffDirectory find(String query, String dept, String filter, String sort) {
        return StaffDirectory.build(List.of(J.obj("id","p","name","Phòng A"),J.obj("id","q","name","Phòng B")),
            List.of(J.obj("id","a","dept","p","status","active","name","Đỗ An","skills",List.of("Kế toán")),
                J.obj("id","b","dept","p","status","active","name","Bình"),
                J.obj("id","c","dept","q","status","invited","name","Lan"),
                J.obj("id","d","dept","q","status","active","role","admin")),
            List.of(J.obj("id","later","owner","b","st","review","due","2026-12-20"),
                J.obj("id","first","owner","b","st","doing","due","2026-12-10"),
                J.obj("id","draft","owner","b","st","draft"),J.obj("id","done","owner","a","st","done")),
            LocalDateTime.of(2026,12,15,9,0),query,dept,filter,sort);
    }

    @Test void searchesWithoutAccentsAndCombinesFilters() {
        assertEquals(1,find("do an","p","active","").count());
        assertEquals(1,find("ke toan","","","").count());
        assertEquals(0,find("ke toan","q","","").count());
        assertEquals(1,find("","","invited","").waiting());
        assertEquals(2,find("","","low","").count());
    }

    @Test void ordersMembersAndTheirVisibleWork() {
        var result = find("","","","open");
        assertEquals(3,result.count());
        assertEquals(2,result.open());
        assertEquals(1,result.late());
        var member = result.groups().getFirst().members().getFirst();
        assertEquals("b",member.get("id"));
        var work = (List<?>) member.get("work");
        assertEquals(2,work.size());
        assertEquals("first",((java.util.Map<?,?>) work.getFirst()).get("id"));
        assertEquals(1,find("","","late","").count());
        assertEquals(1,find("","","review","").count());
    }
}
