package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import vn.ubnd.doan.service.J;

// Viết báo cáo KPI thành một văn bản loại Báo cáo, để bản in và tệp Word đúng thể thức
public final class BaoCaoGiay {
    private BaoCaoGiay() {}

    public static JsonObject vanBan(String ky, String phamVi, List<Map<String, Object>> nguoi, List<Map<String, Object>> phong,
            Map<String, Object> tong, String ngay, String soan, JsonArray users) {
        StringBuilder b = new StringBuilder();
        long so = (Integer) tong.get("onTime") + (Integer) tong.get("late");
        b.append("Ủy ban nhân dân xã báo cáo kết quả thực hiện nhiệm vụ được giao, ").append(ky).append(", phạm vi ")
            .append(phamVi)
            .append(", số liệu tính đến ngày ").append(Views.d(ngay)).append(" như sau:\n");
        b.append("I. KẾT QUẢ CHUNG\n");
        b.append("Tổng số việc được giao là ").append(tong.get("total")).append(" việc, đã hoàn thành ")
            .append(tong.get("approved")).append(" việc.\n");
        if (so > 0)
            b.append("Trong ").append(so).append(" việc đã đến hạn xét có ").append(tong.get("onTime"))
                .append(" việc đúng hạn, đạt ")
            .append(tong.get("onTimePct")).append("%; ").append(tong.get("late")).append(" việc trễ hạn, trong đó ")
                .append(tong.get("openLate")).append(" việc chưa hoàn thành.\n");
        b.append("Kết quả được nộp ").append(tong.get("submitted")).append(" lần, bị trả lại để bổ sung ")
            .append(tong.get("returned")).append(" lần.\n");
        b.append("II. KẾT QUẢ THEO PHÒNG\n");
        bang(b, "Phòng, trung tâm", phong);
        b.append("III. KẾT QUẢ THEO CÁN BỘ\n");
        bang(b, "Họ và tên", nguoi);
        b.append("Điểm kết quả là điểm tham khảo, tính tự động theo tiến độ, số lượng và chất lượng công việc. Xếp loại chính thức do lãnh đạo có thẩm quyền quyết định./.");
        String ky2 = Views.rows(users).stream().filter(u -> J.s(u, "role").equals("ct") && J.s(u, "status").equals("active"))
            .map(u -> J.s(u, "id")).findFirst().orElse("");
        return J.obj("type", "Báo cáo", "title", "Kết quả thực hiện nhiệm vụ " + ky, "date", ngay, "author", soan, "approver",
            ky2,
            "to", "Đảng ủy, HĐND xã; Chủ tịch, các Phó Chủ tịch UBND xã; Các phòng, trung tâm thuộc UBND xã", "body", b.toString());
    }

    private static void bang(StringBuilder b, String ten, List<Map<String, Object>> dong) {
        b.append("| TT | ").append(ten).append(" | Số việc | Hoàn thành | Đúng hạn | Trễ hạn | Bị trả lại | Điểm | Xếp loại |\n");
        int i = 0;
        for (Map<String, Object> d : dong) {
            boolean coDiem = !String.valueOf(d.get("grade")).isEmpty();
            b.append("| ").append(++i).append(" | ").append(String.valueOf(d.get("person")).replace("|", " "));
            for (String cot : List.of("total", "approved", "onTime", "late", "returned")) b.append(" | ").append(d.get(cot));
            b.append(" | ").append(coDiem ? d.get("score") : "").append(" | ").append(coDiem
                ? TheThuc.hoaDau(Reports.GRADES.get(String.valueOf(d.get("grade")))) : "Chưa xếp loại").append(" |\n");
        }
    }
}
