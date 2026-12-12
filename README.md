# LinguaFlow Kids v6.1.0 — Gói 211 Tranh 2.5D Hợp Nhất (1 Tệp Duy Nhất) & Giao Diện Sáng Tự Động

Phiên bản **v6.1.0** (`versionCode = 61000`), giữ nguyên khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao vàng hay tiến độ của bé.

## Những cải tiến dứt điểm trong v6.1.0
1. **Gộp trọn bộ 211 ảnh 2.5D WebP vào DUY NHẤT 1 tệp `app/src/main/assets/linguaflow_art_25d_v61.zip` (~1,89 MB):**
   - Bổ sung 16 tranh 2.5D mới cho 25 truyện tranh mini, giới từ & Phonics (`park, rain, island, volcano, crown, planet, clock, earth, box, lamp, palette, beaker, treasure, parrot, sandcastle, clown`) — **xóa sạch hoàn toàn hộp chữ tím như `"PARK"`**.
   - Loại bỏ toàn bộ 195 tệp `.webp` rời trong `assets/art_25d/` để thư mục `assets/` chỉ còn **6 tệp duy nhất** (tải lên GitHub Web UI trong 1 lượt không bao giờ vướng giới hạn 100 tệp).
   - `ArtBitmapCache.kt` chỉ đọc **độc quyền từ `linguaflow_art_25d_v61.zip`** qua `ZipFile` truy cập ngẫu nhiên O(1) + `LruCache`, bỏ qua hoàn toàn mọi ảnh cũ nếu trên kho GitHub còn sót thư mục `art_25d/`.
2. **Tự động chuyển sang nền Sáng Kem Pastel 1 lần (`v61DaylightMigrated`):** Khi cài đè `v6.1.0` từ các bản cũ đang kẹt nền tối, ứng dụng tự động bật giao diện *Kids Storybook Sáng* dịu mắt cho bé (bố mẹ vẫn có thể chủ động đổi lại Dark Mode trong Cài đặt bất kỳ lúc nào).
3. **Giữ trọn kiến trúc 3 Tab Tập trung (`Học · Chơi · Lingua`) + 5 Tinh chỉnh Zero-Clutter + Góc Phụ Huynh (`🔒`)** với 1.000 bài học & 102.000+ từ điển SQLite FTS4 ngoại tuyến.
