package vn.ubnd.doan.model;

/** Two training documents with explicit or unresolved deadlines. */
public enum IncomingSample {
    DATED("dated", "01/CV-MAU", "Tổng hợp số liệu phục vụ họp giao ban",
        "Đề nghị UBND xã tổng hợp số liệu thực hiện công việc theo biểu mẫu, gửi báo cáo trước hạn ghi ở cuối công văn.",
        "Tổng hợp số liệu và nộp báo cáo", "Báo cáo kết quả theo biểu mẫu", "Mục 2, thời hạn gửi báo cáo"),
    REVIEW("review", "02/CV-MAU", "Chuẩn bị ý kiến cho chương trình công tác",
        "Đề nghị chuẩn bị ý kiến theo các nội dung đính kèm. Thời hạn được tính từ ngày có xác nhận tiếp nhận.",
        "Chuẩn bị ý kiến và dự thảo văn bản trả lời", "Dự thảo trả lời đã được kiểm tra",
        "Mục 2, cần xác nhận ngày bắt đầu tính hạn");

    private final String key;
    private final String reference;
    private final String title;
    private final String summary;
    private final String task;
    private final String result;
    private final String evidence;

    IncomingSample(String key, String reference, String title, String summary, String task, String result, String evidence) {
        this.key = key;
        this.reference = reference;
        this.title = title;
        this.summary = summary;
        this.task = task;
        this.result = result;
        this.evidence = evidence;
    }

    public static IncomingSample fromKey(String key) {
        for (IncomingSample sample : values()) {
            if (sample.key.equals(key)) return sample;
        }
        return null;
    }

    public String getKey() { return key; }
    public String getReference() { return reference; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getTask() { return task; }
    public String getResult() { return result; }
    public String getEvidence() { return evidence; }
}
