# LinguaFlow Kids v7.1.0 — Kiểm định Toàn diện 100% Trẻ Em · 531 Tranh 2.5D · Chuẩn Phác Thảo v7.0

Phiên bản hoàn thiện toàn diện **v7.1.0** (`versionCode = 70100`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao vàng hay tiến độ của bé.

## Toàn bộ lỗi đã rà soát & khắc phục triệt để trong v7.1.0
1. **531 Tranh Minh Họa 2.5D WebP trong DUY NHẤT 1 tệp `linguaflow_art_25d_v71.zip` (5,1 MB):**
   - Bổ sung 32 tranh cuối cùng cho toàn bộ Phonics A–Z (`igloo, leaf, noodles, yogurt, zipper, cup, boy, fan, net, jam, quiet, under, yes, question, x_ray, mix`) và 12 bài còn lại trong 6 Cụm Thế giới (`season, character, ending, tradition, algorithm, bubble, wound, recover, future, landmark, monument, wonder, record, chess_board, checkmate, opponent`).
   - Xử lý triệt để lỗi trùng ảnh ẩn do alias trong bài `icecream`, `together`, `technology` — đạt **0 trùng hình & 0 emoji thô** trên 160 bài cốt lõi, 104 Phonics, 30 CVC, 25 Truyện tranh và Bài Xếp lớp.
2. **Xóa sạch 100% từ đại học/người lớn khỏi toàn bộ lộ trình của bé:**
   - Nút **`Học tiếp ▶`** và các trò chơi (`Bubble Pop`, `Memory Flip`, `Bố Mẹ & Bé Thi`) chỉ chạy theo đúng **120 bài thiếu nhi chuẩn hóa** (`KidsTopicCatalog`).
   - Tái cấu trúc sạch toàn bộ **800 bài thiếu nhi** (Thế giới 1–15, chặng `3–5`, `5–7`, `7–10`) trong `linguaflow_lessons_1000.db.gz` — xóa hoàn toàn từ đại học (`curriculum, diploma, exam, scholarship...`) và hộp chữ tím.
3. **Đồng bộ giao diện khớp sát phác thảo v7.0:**
   - **Trang chủ `Học`:** Thanh đỉnh có `🔥 Chuỗi · ⭐ Sao · Huy hiệu Thú cưng 2.5D · Ổ khóa 🔒`; thẻ Hero gọn đặt **Robot Lingua cạnh nút xanh `Học tiếp ▶` + thanh Rương Kho Báu 3 bước** để lưới **6 Cụm Thế giới 2.5D (`104dp`)** hiện ngay đầu màn hình.
   - **Vườn Thú Cưng & Sổ Sticker 2.5D (`StickerWardrobeActivity`):** Robot + Thú cưng 2.5D đứng cạnh nhau, 3 thẻ thưởng **`Sữa tươi 5⭐` · `Bánh cá 8⭐` · `Vương miện 15⭐`**, tự động mở khóa **Sticker tranh 2.5D thật** sau mỗi bài học.
   - **Phóng to tranh 2.5D trên toàn bộ 8 màn hình** (`Nghe & Chọn 128dp`, `Phân loại 108dp`, `Lật tranh 100dp`, `Xếp 3 tranh 96dp`, `Nói cùng Lingua & Lab Cơ thể 74dp`, `Bản đồ đảo 76dp`, `Nối cặp 64dp`) và tự bật nền **Sáng Kem Pastel** khi nâng cấp (`v71DaylightMigrated`).
