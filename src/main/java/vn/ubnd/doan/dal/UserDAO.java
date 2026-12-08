package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.UserAccount;

/** DAO CRUD bảng dbo.users trên SQL Server (dùng PreparedStatement + setNString). */
public final class UserDAO {
    private static final String COLUMNS =
        "user_id, tenant_id, dept_id, ho_ten, chuc_vu, vai_tro, email, dien_thoai, trang_thai, mau_avatar";

    private final DBContext db;

    public UserDAO(DBContext db) {
        this.db = db;
    }

    public List<UserAccount> getAllUsers() throws SQLException {
        List<UserAccount> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM dbo.users ORDER BY user_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public UserAccount getUserById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM dbo.users WHERE user_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insertUser(UserAccount u) throws SQLException {
        String sql = "INSERT INTO dbo.users (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsert(ps, u);
            ps.executeUpdate();
        }
    }

    public void updateUser(UserAccount u) throws SQLException {
        String sql = "UPDATE dbo.users SET tenant_id=?, dept_id=?, ho_ten=?, chuc_vu=?, vai_tro=?, email=?, dien_thoai=?, trang_thai=?, mau_avatar=? WHERE user_id=?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, u.getTenantId());
            ps.setNString(2, u.getDeptId());
            ps.setNString(3, u.getName());
            ps.setNString(4, u.getTitle());
            ps.setNString(5, u.getRole());
            ps.setNString(6, u.getEmail());
            ps.setNString(7, u.getPhone());
            ps.setNString(8, u.getStatus());
            ps.setInt(9, u.getColor());
            ps.setNString(10, u.getId());
            ps.executeUpdate();
        }
    }

    public void deleteUserById(String id) throws SQLException {
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.users WHERE user_id = ?")) {
            ps.setNString(1, id);
            ps.executeUpdate();
        }
    }

    void replaceAll(Connection conn, List<UserAccount> users) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM dbo.users")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO dbo.users (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (UserAccount u : users) {
                bindInsert(ps, u);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void bindInsert(PreparedStatement ps, UserAccount u) throws SQLException {
        ps.setNString(1, u.getId());
        ps.setNString(2, u.getTenantId());
        ps.setNString(3, u.getDeptId());
        ps.setNString(4, u.getName());
        ps.setNString(5, u.getTitle());
        ps.setNString(6, u.getRole());
        ps.setNString(7, u.getEmail());
        ps.setNString(8, u.getPhone());
        ps.setNString(9, u.getStatus());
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
