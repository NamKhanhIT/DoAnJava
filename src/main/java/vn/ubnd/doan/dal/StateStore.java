package vn.ubnd.doan.dal;

import java.io.IOException;
import java.nio.file.Path;

// Nơi lưu dữ liệu của phần mềm
public interface StateStore extends AutoCloseable {
    // Thư mục dùng để lưu tệp đính kèm tải lên
    Path directory();

    // Đọc bản chụp JSON hiện tại, trả null nếu kho chưa có dữ liệu
    String load() throws IOException;

    // Lưu bản chụp JSON mới
    void save(String json) throws IOException;

    @Override
    void close() throws IOException;
}
