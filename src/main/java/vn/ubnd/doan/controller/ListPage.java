package vn.ubnd.doan.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Chỉ nhận dữ liệu đã lọc quyền. Dùng cùng listFilter.tag và pager.tag. */
public record ListPage<T>(String path, String query, String filter, List<T> items,
        List<Tab> tabs, int total, int number, int pages, int first, int last) {
    public record Tab(String key, String label, int count) {}
    public record Choice<T>(String key, String label, java.util.function.Predicate<T> matches) {}
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    public static String normalize(String s) {
        return MARKS.matcher(Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD))
            .replaceAll("").replace('đ', 'd').strip();
    }

    public static <T> ListPage<T> from(HttpServletRequest request, List<T> source,
            Function<T, String> text, List<Choice<T>> choices, int size, int minLength) {
        return build(request.getServletPath(), Web.text(request, "q"), Web.text(request, "loc"),
            Web.text(request, "trang"), source, text, choices, size, minLength);
    }

    static <T> ListPage<T> build(String path, String query, String filter, String page,
            List<T> source, Function<T, String> text, List<Choice<T>> choices, int size, int minLength) {
        if (size < 1) throw new IllegalArgumentException("Invalid page size");
        String q = query.length() > 100 ? query.substring(0, 100) : query;
        String needle = normalize(q);
        List<T> matches = needle.length() < minLength ? List.of() : needle.isEmpty() ? source :
            source.stream().filter(row -> normalize(text.apply(row)).contains(needle)).toList();
        List<Tab> tabs = new ArrayList<>();
        tabs.add(new Tab("", "Tất cả", matches.size()));
        List<T> selected = matches;
        String active = "";
        for (Choice<T> choice : choices) {
            var rows = matches.stream().filter(choice.matches()).toList();
            tabs.add(new Tab(choice.key(), choice.label(), rows.size()));
            if (choice.key().equals(filter)) {
                selected = rows;
                active = filter;
            }
        }
        int count = selected.size();
        int pages = Math.max(1, (count + size - 1) / size);
        int number = 1;
        try { number = Math.clamp(Integer.parseInt(page), 1, pages); }
        catch (NumberFormatException ignored) { /* Về trang đầu khi tham số không hợp lệ. */ }
        int start = (number - 1) * size;
        int end = Math.min(start + size, count);
        return new ListPage<>(path, q, active, selected.subList(start, end), tabs, count,
            number, pages, count == 0 ? 0 : start + 1, end);
    }

    public String url(String key, int page) {
        return path + "?trang=" + page + (key.isEmpty() ? "" : "&loc=" + Web.urlPart(key))
            + (query.isEmpty() ? "" : "&q=" + Web.urlPart(query));
    }

    public String currentUrl() { return url(filter, number); }
}
