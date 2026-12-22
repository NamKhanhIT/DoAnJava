package vn.ubnd.doan.service;

final class MauThu {
    private MauThu() {}

    // Thư báo mã sáu số
    static String ma(String viec, String code, int minutes, String logo) {
        return """
            <!DOCTYPE html>
            <html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>%1$s</title></head>
            <body style="margin:0;padding:0;background:#EFF5FC">
            <div style="display:none;max-height:0;overflow:hidden">Mã của bạn là %2$s, dùng được trong %3$d phút.</div>
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#EFF5FC"><tr><td align="center" style="padding:32px 16px">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:520px;background:#FFFFFF;border:1px solid #D5E0EC;border-radius:10px;font-family:'Segoe UI',Roboto,Arial,sans-serif;color:#13294B">
            <tr><td style="padding:22px 32px;border-bottom:1px solid #D5E0EC">
              <table role="presentation" cellpadding="0" cellspacing="0"><tr>
              <td style="padding-right:14px"><img src="%4$s" width="64" alt="Hành chính số" style="display:block;border:0"></td>
              <td style="font-size:17px;font-weight:600;line-height:1.35">Hành chính số<br><span style="font-size:13px;font-weight:400;color:#52657F">Quản lý và giám sát công vụ cấp xã</span></td>
              </tr></table></td></tr>
            <tr><td style="padding:28px 32px 8px">
              <h1 style="margin:0 0 12px;font-size:21px;line-height:1.35;font-weight:600">%1$s</h1>
              <p style="margin:0 0 20px;font-size:15px;line-height:1.6">Nhập mã dưới đây vào trang đang mở để tiếp tục.</p>
              <p style="margin:0 0 20px;padding:18px 0;background:#DCEAFB;border-radius:8px;text-align:center;font-size:34px;font-weight:700;letter-spacing:10px;text-indent:10px;color:#1B4F8A">%2$s</p>
              <p style="margin:0 0 20px;font-size:15px;line-height:1.6">Mã dùng được trong <b>%3$d phút</b> và chỉ dùng một lần.</p>
            </td></tr>
            <tr><td style="padding:16px 32px 24px;border-top:1px solid #D5E0EC;font-size:13px;line-height:1.6;color:#52657F">
              Không đưa mã này cho bất kỳ ai, kể cả người của bộ phận hỗ trợ. Nếu bạn không yêu cầu mã, hãy bỏ qua thư này và đổi mật khẩu.<br>
              Thư gửi tự động, vui lòng không trả lời.</td></tr>
            </table></td></tr></table></body></html>
            """.formatted(viec, code, minutes, logo.replace("&", "&amp;").replace("\"", "&quot;"));
    }
}
