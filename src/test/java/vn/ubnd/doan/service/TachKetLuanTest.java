package vn.ubnd.doan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Ba kết luận mẫu tự soạn trong docs/nghien-cuu/02-van-ban-ket-luan-hop.md. */
class TachKetLuanTest {
    private static final String MAU_1 = "(1) Ghi nhận kết quả thu ngân sách hai tháng đầu năm, biểu dương các thôn rà soát xong sớm. "
        + "(2) Giao Phòng Kinh tế chủ trì, phối hợp với Văn phòng HĐND và UBND, Công an xã và các trưởng thôn rà soát điểm đổ rác tự phát, "
        + "lập danh sách kèm ảnh, đề xuất cách xử lý, báo cáo Chủ tịch UBND xã trước ngày 10/3/2027. "
        + "(3) Phòng Văn hóa - Xã hội cập nhật xong dữ liệu người hưởng trợ cấp trong tháng. "
        + "(4) Văn phòng thường xuyên đôn đốc việc trả lời kiến nghị của người dân, báo cáo tại giao ban hằng tháng.";
    private static final String MAU_2 = "(1) Cơ bản thống nhất dự thảo phương án ứng phó mưa lũ. Phòng Kinh tế tiếp thu ý kiến, hoàn thiện, "
        + "trình Chủ tịch UBND xã ký trong 03 ngày làm việc kể từ ngày họp. "
        + "(2) Phòng Kinh tế và Ban Chỉ huy Quân sự xã chủ trì kiểm tra các vị trí xung yếu, xong trước mùa mưa bão. "
        + "(3) Sau khi phương án được ban hành, Văn phòng gửi các thôn trong 02 ngày làm việc; các thôn phổ biến đến từng hộ, "
        + "báo cáo Văn phòng trước ngày 30/4/2027. "
        + "(4) Đề nghị các đồng chí tiếp tục nêu cao tinh thần trách nhiệm.";
    private static final String MAU_3 = "(1) Đồng ý lùi hạn trình hồ sơ quyết toán nhà văn hóa đã giao tháng trước, từ 31/3/2027 sang 20/4/2027. "
        + "(2) Trường hợp chưa đủ vốn đối ứng, Phòng Kinh tế tham mưu văn bản đề nghị Sở Tài chính hỗ trợ. "
        + "(3) Đồng chí Phó Chủ tịch phụ trách kinh tế chỉ đạo giải quyết dứt điểm các đơn kiến nghị về ranh giới đất tại khu dân cư số 3, "
        + "báo cáo trong quý II. "
        + "(4) Các nội dung khác thực hiện theo chương trình công tác tháng.";

    /** Tên phòng như trong dữ liệu của xã, có gạch ngang dài. */
    private static Map<String, String> phong() {
        Map<String, String> phong = new LinkedHashMap<>();
        phong.put("ld", "Lãnh đạo UBND xã");
        phong.put("vhxh", "Phòng Văn hóa – Xã hội");
        phong.put("kt", "Phòng Kinh tế");
        phong.put("vp", "Văn phòng HĐND và UBND");
        return phong;
    }

    private static void hoi(TachKetLuan.Dong dong, String doan) {
        assertTrue(dong.canHoi().stream().anyMatch(h -> h.contains(doan)), () -> dong.canHoi() + " thiếu: " + doan);
    }

    @Test
    void mau1TachBaViecVaBoLoiGhiNhan() {
        List<TachKetLuan.Dong> d = TachKetLuan.tach(MAU_1, phong());
        assertEquals(List.of(false, true, true, true), d.stream().map(TachKetLuan.Dong::laViec).toList());
        assertEquals("kt", d.get(1).phong());
        assertEquals(List.of("vp"), d.get(1).phoiHop());
        assertEquals("2027-03-10", d.get(1).han());
        assertTrue(d.get(1).cauGoc().startsWith("Giao Phòng Kinh tế"), "không còn số thứ tự");
        hoi(d.get(1), "Trước ngày");
        hoi(d.get(1), "Công an xã");
        assertEquals("vhxh", d.get(2).phong());
        assertEquals("", d.get(2).han());
        hoi(d.get(2), "Hạn");
        assertEquals("vp", d.get(3).phong());
    }

    @Test
    void mau2HaiDonViChuTriThiDeTrongVaHoi() {
        List<TachKetLuan.Dong> d = TachKetLuan.tach(MAU_2, phong());
        assertEquals(List.of(true, true, true, false), d.stream().map(TachKetLuan.Dong::laViec).toList());
        assertEquals("kt", d.get(0).phong());
        assertEquals("", d.get(1).phong());
        hoi(d.get(1), "chọn một");
        assertEquals("vp", d.get(2).phong());
        assertEquals("", d.get(2).han(), "câu gồm hai việc, không lấy hạn của việc sau cho việc trước");
        hoi(d.get(2), "nhiều việc");
    }

    @Test
    void mau3DoiHanVaViecCoDieuKien() {
        List<TachKetLuan.Dong> d = TachKetLuan.tach(MAU_3, phong());
        assertEquals(List.of(true, true, true, false), d.stream().map(TachKetLuan.Dong::laViec).toList());
        assertEquals("", d.get(0).han());
        hoi(d.get(0), "đổi hạn");
        assertEquals("kt", d.get(1).phong());
        hoi(d.get(1), "điều kiện");
        assertEquals("", d.get(2).phong());
    }

    @Test
    void khongPhanBietDauVaNhanDongDanhSo() {
        List<TachKetLuan.Dong> d = TachKetLuan.tach("1. PHONG KINH TE nop bao cao 5-4-2027\n\n- Phòng văn hoá - xã hội sửa loa 31/2/2027", phong());
        assertEquals(2, d.size());
        assertEquals("kt", d.get(0).phong());
        assertEquals("2027-04-05", d.get(0).han());
        assertEquals("", d.get(1).han());
        hoi(d.get(1), "không có thật");
    }

    @Test
    void tenPhongLayTuDuLieuCuaXa() {
        TachKetLuan.Dong d = TachKetLuan.tach("Tổ Nông nghiệp kiểm tra đê trước ngày 10/3/2027", Map.of("x1", "Tổ Nông nghiệp")).get(0);
        assertEquals("x1", d.phong());
        assertFalse(TachKetLuan.tach("Phòng Kinh tế làm báo cáo", Map.of("x1", "Tổ Nông nghiệp")).get(0).phong().equals("kt"));
    }
}
