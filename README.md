# LinguaFlow Kids v6.0.0 — Giao diện 3 Tab Tập trung cho Trẻ Em + Góc Phụ Huynh Ẩn sau Khóa

Phiên bản tái thiết kế toàn diện **v6.0.0** (`versionCode = 60000`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất dữ liệu học, sao vàng hay tiến độ của bé.

## Kiến trúc "2 Thế giới – 3 Tab Tập trung"
1. **Khu vực Bé (3 Tab: `Học` · `Chơi` · `Lingua`, nền Sáng Kem Pastel cố định):**
   - **Tab `Học`:** Chỉ 1 nút xanh lá lớn `Học tiếp · Bài X ▶`, Robot Lingua cổ vũ, thanh Rương Kho Báu 3 bước (`1. Học → 2. Chơi → 3. Lingua → 🎁`) và con đường 5 đảo tranh 2.5D của chặng hiện tại.
   - **Tab `Chơi`:** Tự thích ứng theo độ tuổi — **4 ô lớn 2×2** cho bé 3–6 tuổi (*Bong bóng, Lật tranh, Tập tô A–Z, Truyện tranh*) và tự mở thêm **Ghép vần CVC & Thi cùng Bố Mẹ** cho bé 7–10 tuổi.
   - **Tab `Lingua`:** Trò chuyện tương tác có 3 thẻ tranh 2.5D + nút Micro xanh `Nói với Lingua` + nút `🐾 Tủ đồ` chăm sóc thú cưng & phụ kiện Robot.
2. **Luồng học 4 phút & 5 Tinh chỉnh Zero-Clutter:**
   - **Thẻ tranh đơn phóng to (`216dp`):** Tự phát âm khi mở, chạm trực tiếp vào tranh để nảy & nghe lại, ẩn IPA cho bé 3–6 tuổi.
   - **Thử lại dịu dàng (No-Fail Gentle Retry):** Chạm nhầm tranh không hiện dấu đỏ gắt; ô sai chỉ rung nhẹ rồi mờ xuống `36%`, máy tự đọc chậm `0.6x` để bé chọn lại tới khi đúng.
   - **Gợi ý giọng nói sau 5 giây (`IdleVoiceHintController`):** Nhắc dịu dàng bằng tiếng Việt và tạo nhịp thở quanh nút chính khi bé chần chừ.
   - **Chống bấm đúp (`DoubleTapGuard 320ms`)** và **Màn hình Mở Rương + Pháo hoa + Lên cấp Thú cưng**.
3. **Góc Phụ Huynh (`🔒`, 4 thẻ gọn sạch):**
   - **Từ điển 102.000+ từ Anh–Việt offline (SQLite FTS4)**
   - **Kho 1.000 Bài học (20 Thế giới Cambridge) & Kiểm tra Xếp lớp 2 phút**
   - **Tắm Tiếng Anh hẹn giờ ngủ · Flashcard 3D SRS · Báo cáo 4D · Tạo bài tập riêng**
   - **Giới hạn giờ chơi (15/20/30p) · Khóa giờ ngủ (21:00–06:30) · Đổi 3 biểu tượng ColorOS 17 · Sao lưu JSON**
