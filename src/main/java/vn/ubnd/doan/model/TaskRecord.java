package vn.ubnd.doan.model;

/**
 * Bản ghi công việc dùng để ánh xạ giữa dữ liệu nghiệp vụ và bảng {@code dbo.tasks}.
 */
public record TaskRecord(
    String id,
    String code,
    String title,
    String description,
    String status,
    String priority,
    String ownerId,
    String reviewerId,
    String docId,
    String dueAt
) {}
