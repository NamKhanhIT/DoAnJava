package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.Commune;
import vn.ubnd.doan.model.Department;

/** DAO thao tác bảng dbo.communes và dbo.departments trên SQL Server. */
public final class CommuneDAO {
    private final DBContext db;

    public CommuneDAO(DBContext db) {
        this.db = db;
    }

    public List<Commune> getAllCommunes() throws SQLException {
        List<Commune> list = new ArrayList<>();
        String sql = "SELECT commune_id, ten_don_vi, ten_ngan, tinh_thanh, trang_thai FROM dbo.communes ORDER BY commune_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Commune(
                    rs.getString("commune_id"),
                    rs.getString("ten_don_vi"),
                    rs.getString("ten_ngan"),
                    rs.getString("tinh_thanh"),
                    rs.getString("trang_thai")
                ));
            }
        }
        return list;
    }

    public List<Department> getAllDepartments() throws SQLException {
        List<Department> list = new ArrayList<>();
        String sql = "SELECT dept_id, tenant_id, ten_phong FROM dbo.departments ORDER BY dept_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Department(
                    rs.getString("dept_id"),
                    rs.getString("tenant_id"),
                    rs.getString("ten_phong")
                ));
            }
        }
        return list;
    }

    void replaceAll(Connection conn, List<Commune> communes, List<Department> departments) throws SQLException {
        if (conn.getAutoCommit()) {
            throw new SQLException("Cần mở giao dịch trước khi thay thế dữ liệu đơn vị và phòng ban.");
        }
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM dbo.departments")) {
            clear.executeUpdate();
        }
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM dbo.communes")) {
            clear.executeUpdate();
        }
        String insertCommune = "INSERT INTO dbo.communes (commune_id, ten_don_vi, ten_ngan, tinh_thanh, trang_thai) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertCommune)) {
            for (Commune c : communes) {
                ps.setNString(1, cut(c.getId(), 64));
                ps.setNString(2, cut(c.getName(), 255));
                ps.setNString(3, cut(c.getShortName(), 120));
                ps.setNString(4, cut(c.getProvince(), 120));
                ps.setNString(5, cut(c.getStatus(), 64));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        String insertDept = "INSERT INTO dbo.departments (dept_id, tenant_id, ten_phong) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertDept)) {
            for (Department d : departments) {
                ps.setNString(1, cut(d.getId(), 64));
                ps.setNString(2, cut(d.getTenantId(), 64));
                ps.setNString(3, cut(d.getName(), 255));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static String cut(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }
}
