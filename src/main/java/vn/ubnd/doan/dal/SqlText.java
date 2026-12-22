package vn.ubnd.doan.dal;

/** Chuẩn hóa chuỗi trước khi ghi vào cột VARCHAR của PostgreSQL. */
final class SqlText {
    private SqlText() {}

    /** Bỏ ký tự NUL (PostgreSQL không nhận) và cắt vừa cột, không cắt đôi một emoji. */
    static String cut(String value, int max) {
        if (value == null) return "";
        String text = value.replace("\0", "");
        if (text.length() <= max) return text;
        int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
        return text.substring(0, end);
    }
}
