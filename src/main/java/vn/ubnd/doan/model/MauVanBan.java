package vn.ubnd.doan.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import vn.ubnd.doan.service.J;

// Các mẫu nội dung để soạn văn bản đi, nằm trong tệp mau-van-ban.json. Dấu … là chỗ cần điền
public final class MauVanBan {
    private static final String TEP = docTep();

    private MauVanBan() {}

    private static String docTep() {
        try (InputStream vao = MauVanBan.class.getResourceAsStream("/mau-van-ban.json")) {
            return new String(vao.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException loi) {
            throw new UncheckedIOException(loi);
        }
    }

    // Điền sẵn tên xã, tỉnh và năm vào mọi mẫu
    public static List<JsonObject> tatCa(String tenXa, String tinh, int nam) {
        String xa = tenXa.replaceFirst("^(UBND|Ủy ban nhân dân) ", "");
        String chu = TEP.replace("{XAHOA}", TheThuc.hoa(xa)).replace("{XA}", xa).replace("{TINH}", tinh)
            .replace("{NAM}", String.valueOf(nam));
        return Views.rows(J.GSON.fromJson(chu, JsonArray.class));
    }
}
