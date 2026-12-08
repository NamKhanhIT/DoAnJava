package vn.ubnd.doan.repository;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import vn.ubnd.doan.dal.StateStore;

/** Stores one workspace snapshot and holds the writer lock for this application instance. */
public final class SnapshotRepository implements StateStore {
    private final Path directory;
    private final FileChannel lockChannel;
    private final FileLock lock;

    public SnapshotRepository(Path directory) throws IOException {
        this.directory = directory.toAbsolutePath().normalize();
        Files.createDirectories(this.directory);
        lockChannel = FileChannel.open(this.directory.resolve("store.lock"),
            StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = lockChannel.tryLock();
            if (lock == null) {
                throw new IOException("Thư mục dữ liệu đã được một tiến trình khác sử dụng.");
            }
        } catch (IOException | RuntimeException failure) {
            lockChannel.close();
            throw failure;
        }
    }

    public Path directory() {
        return directory;
    }

    public String load() throws IOException {
        Path snapshot = directory.resolve("state.json");
        return Files.exists(snapshot) ? Files.readString(snapshot, StandardCharsets.UTF_8) : null;
    }

    public void save(String json) throws IOException {
        Path temporary = directory.resolve("state.json.tmp");
        Path destination = directory.resolve("state.json");
        ByteBuffer bytes = ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8));
        try (FileChannel file = FileChannel.open(temporary, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            while (bytes.hasRemaining()) {
                file.write(bytes);
            }
            file.force(true);
        }
        Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void close() throws IOException {
        try {
            if (lock.isValid()) {
                lock.close();
            }
        } finally {
            lockChannel.close();
        }
    }
}
