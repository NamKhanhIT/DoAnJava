package vn.ubnd.doan.model;

/**
 * Bản ghi văn bản dùng để ánh xạ giữa dữ liệu nghiệp vụ và bảng {@code dbo.documents}.
 */
public record DocumentRecord(
    String id,
    String number,
    String direction,
    String title,
    String summary,
    String issuer,
    String status,
    String issuedAt
) {}
