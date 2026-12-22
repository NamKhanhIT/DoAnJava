package vn.ubnd.doan.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Chuỗi ghi vào cột VARCHAR phải vừa cột và là UTF-8 hợp lệ. */
class SqlTextTest {
    @Test
    void cutsToColumnLength() {
        assertEquals("", SqlText.cut(null, 5));
        assertEquals("Nam Đàn", SqlText.cut("Nam Đàn", 7));
        assertEquals("Nam", SqlText.cut("Nam Đàn", 3));
    }

    @Test
    void removesNulCharacterRejectedByPostgres() {
        assertEquals("ab", SqlText.cut("a\u0000b", 5));
    }

    @Test
    void neverLeavesHalfAnEmoji() {
        assertEquals("ab", SqlText.cut("ab\uD83D\uDE00", 3));
        assertEquals("ab\uD83D\uDE00", SqlText.cut("ab\uD83D\uDE00", 4));
    }
}
