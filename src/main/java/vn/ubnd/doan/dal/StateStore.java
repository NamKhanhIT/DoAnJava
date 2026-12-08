package vn.ubnd.doan.dal;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Seam lưu trữ trạng thái của ứng dụng.
 * Cho phép thay thế adapter (file JSON cục bộ cho test/VPS hoặc SQL Server qua JDBC)
 * mà không phải sửa logic nghiệp vụ trong WorkspaceService.
 */
public interface StateStore extends AutoCloseable {
    /** Thư mục dùng để lưu tệp đính kèm tải lên. */
    Path directory();

    /** Đọc bản chụp JSON hiện tại, trả null nếu kho chưa có dữ liệu. */
    String load() throws IOException;

    /** Lưu bản chụp JSON mới (kèm đồng bộ sang các bảng quan hệ nếu dùng adapter SQL Server). */
    void save(String json) throws IOException;

    @Override
    void close() throws IOException;
}
