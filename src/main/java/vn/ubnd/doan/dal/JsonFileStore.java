package vn.ubnd.doan.dal;

import java.io.IOException;
import java.nio.file.Path;
import vn.ubnd.doan.repository.SnapshotRepository;

/**
 * Adapter lưu trữ bằng file state.json có khóa tiến trình.
 * Mặc định dùng cho unit test, bản chạy local không bật SQL Server và VPS Ubuntu.
 */
public final class JsonFileStore implements StateStore {
    private final SnapshotRepository repository;

    public JsonFileStore(Path directory) throws IOException {
        this.repository = new SnapshotRepository(directory);
    }

    @Override
    public Path directory() {
        return repository.directory();
    }

    @Override
    public String load() throws IOException {
        return repository.load();
    }

    @Override
    public void save(String json) throws IOException {
        repository.save(json);
    }

    @Override
    public void close() throws IOException {
        repository.close();
    }
}
