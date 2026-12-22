package vn.ubnd.doan.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import vn.ubnd.doan.model.DocumentRecord;

/** DAO CRUD bảng documents trên PostgreSQL. */
public final class DocumentDAO {
    private static final String COLUMNS =
        "doc_id, tenant_id, huong, so_ky_hieu, trich_yeu, co_quan, ngay_vb, han_xu_ly, dept_id, author_id, approver_id, trang_thai, tom_tat";

    private final DBContext db;

    public DocumentDAO(DBContext db) {
        this.db = db;
    }

    public List<DocumentRecord> getAllDocuments() throws SQLException {
        List<DocumentRecord> list = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM documents ORDER BY ngay_vb DESC, doc_id";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public DocumentRecord getDocumentById(String id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM documents WHERE doc_id = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public void insertDocument(DocumentRecord d) throws SQLException {
        String sql = "INSERT INTO documents (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindInsert(ps, d);
            ps.executeUpdate();
        }
    }

    public void deleteDocumentById(String id) throws SQLException {
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM documents WHERE doc_id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    void replaceAll(Connection conn, List<DocumentRecord> docs) throws SQLException {
        try (PreparedStatement clear = conn.prepareStatement("DELETE FROM documents")) {
            clear.executeUpdate();
        }
        String sql = "INSERT INTO documents (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (DocumentRecord d : docs) {
                bindInsert(ps, d);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void bindInsert(PreparedStatement ps, DocumentRecord d) throws SQLException {
        ps.setString(1, SqlText.cut(d.getId(), 64));
        ps.setString(2, SqlText.cut(d.getTenantId(), 64));
        ps.setString(3, SqlText.cut(d.getDirection(), 64));
        ps.setString(4, SqlText.cut(d.getDocNo(), 120));
        ps.setString(5, SqlText.cut(d.getTitle(), 500));
        ps.setString(6, SqlText.cut(d.getIssuer(), 255));
        ps.setString(7, SqlText.cut(d.getIssuedDate(), 64));
        ps.setString(8, SqlText.cut(d.getDueDate(), 64));
        ps.setString(9, SqlText.cut(d.getDeptId(), 64));
        ps.setString(10, SqlText.cut(d.getAuthorId(), 64));
        ps.setString(11, SqlText.cut(d.getApproverId(), 64));
        ps.setString(12, SqlText.cut(d.getStatus(), 64));
        ps.setString(13, SqlText.cut(d.getSummary(), 2000));
    }

    private static DocumentRecord map(ResultSet rs) throws SQLException {
        return new DocumentRecord(
            rs.getString("doc_id"),
            rs.getString("tenant_id"),
            rs.getString("huong"),
            rs.getString("so_ky_hieu"),
            rs.getString("trich_yeu"),
            rs.getString("co_quan"),
            rs.getString("ngay_vb"),
            rs.getString("han_xu_ly"),
            rs.getString("dept_id"),
            rs.getString("author_id"),
            rs.getString("approver_id"),
            rs.getString("trang_thai"),
            rs.getString("tom_tat")
        );
    }
}
