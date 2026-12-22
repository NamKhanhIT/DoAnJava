package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.UserAccount;

/** DAO CRUD bảng users trên PostgreSQL (dùng PreparedStatement). */
public final class UserDAO {
    private static final String COLUMNS =
        "user_id, tenant_id, dept_id, ho_ten, chuc_vu, vai_tro, email, dien_thoai, trang_thai, mau_avatar";

    private final DBContext db;

    public UserDAO(DBContext db) {
        this.db = db;
    }

    public List<UserAccount> getAllUsers() throws SQLException {
        List<UserAccount> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY user_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public UserAccount getUserById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE user_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insertUser(UserAccount u) throws SQLException {
        String sql = "INSERT INTO users (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsert(ps, u);
            ps.executeUpdate();
        }
    }

    public void updateUser(UserAccount u) throws SQLException {
        String sql = "UPDATE users SET tenant_id=?, dept_id=?, ho_ten=?, chuc_vu=?, vai_tro=?, email=?, dien_thoai=?, trang_thai=?, mau_avatar=? WHERE user_id=?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqlText.cut(u.getTenantId(), 64));
            ps.setString(2, SqlText.cut(u.getDeptId(), 64));
            ps.setString(3, SqlText.cut(u.getName(), 255));
            ps.setString(4, SqlText.cut(u.getTitle(), 255));
            ps.setString(5, SqlText.cut(u.getRole(), 64));
            ps.setString(6, SqlText.cut(u.getEmail(), 255));
            ps.setString(7, SqlText.cut(u.getPhone(), 64));
            ps.setString(8, SqlText.cut(u.getStatus(), 64));
            ps.setInt(9, u.getColor());
            ps.setString(10, SqlText.cut(u.getId(), 64));
            ps.executeUpdate();
        }
    }

    public void deleteUserById(String id) throws SQLException {
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    void replaceAll(Connection conn, List<UserAccount> users) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM users")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO users (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (UserAccount u : users) {
                bindInsert(ps, u);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void bindInsert(PreparedStatement ps, UserAccount u) throws SQLException {
        ps.setString(1, SqlText.cut(u.getId(), 64));
        ps.setString(2, SqlText.cut(u.getTenantId(), 64));
        ps.setString(3, SqlText.cut(u.getDeptId(), 64));
        ps.setString(4, SqlText.cut(u.getName(), 255));
        ps.setString(5, SqlText.cut(u.getTitle(), 255));
        ps.setString(6, SqlText.cut(u.getRole(), 64));
        ps.setString(7, SqlText.cut(u.getEmail(), 255));
        ps.setString(8, SqlText.cut(u.getPhone(), 64));
        ps.setString(9, SqlText.cut(u.getStatus(), 64));
        ps.setInt(10, u.getColor());
    }

    private static UserAccount map(ResultSet rs) throws SQLException {
        return new UserAccount(
            rs.getString("user_id"),
            rs.getString("tenant_id"),
            rs.getString("dept_id"),
            rs.getString("ho_ten"),
            rs.getString("chuc_vu"),
            rs.getString("vai_tro"),
            rs.getString("email"),
            rs.getString("dien_thoai"),
            rs.getString("trang_thai"),
            rs.getInt("mau_avatar")
        );
    }
}
