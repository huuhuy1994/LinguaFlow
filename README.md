# LinguaFlow Kids v3.0.0 — Ứng dụng Android Native Học Tiếng Anh Toàn Diện cho Trẻ Em

Phiên bản flagship **v3.0.0** (`versionCode = 30000`), giữ nguyên khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất dữ liệu học, sao vàng hay sticker của bé.

## Toàn bộ tính năng tích hợp trong v3.0.0
1. **1.000 Bài học theo 20 Thế giới Phiêu lưu (`linguaflow_lessons_1000.db.gz`):** 4 chặng Cambridge (`3–5t Pre-A1`, `5–7t Starters`, `7–10t Movers`, `10–12+ Flyers`), mỗi Thế giới 10 Đảo × 5 Bài.
2. **100.000+ Từ điển Anh–Việt SQLite FTS5 (`linguaflow_dict_100k.db.gz`):** Đóng gói trực tiếp trong APK (GitHub Actions tự biên dịch bộ Anh–Việt nguồn mở 109K+ từ, có dự phòng offline 102K+ từ), tra cứu `< 10ms` hai chiều Anh ↔ Việt có dấu/không dấu và tự sửa lỗi gõ 1 ký tự.
3. **3 Biểu tượng ColorOS 17 đổi trực tiếp trong Cài đặt (`AppIconSwitcher`):** Icon 1 **ColorOS 17 Fresh** (mặc định), Icon 2 **Soft Ceramic 3D**, Icon 3 **Obsidian Slate Glass**.
4. **Hệ thống đồ họa Storybook 2.5D/Vector 300+ biến thể (`KidsArtRenderer` + `SmartVisualCardView` + 16 bối cảnh `SceneIllustrationView`):** Tự vẽ 80+ nhân vật/đồ vật đa lớp + bảng màu/hình khối/đồng hồ/lịch xé/hành tinh/lưới đếm số/pha màu 3D/tranh giới từ vị trí `in-on-under-next to`.
5. **25+ Chế độ Bài tập & Phòng Lab tương tác:** Tập tô chữ A–Z & số 0–10 phát sáng (`LetterTracingActivity`), Ghép vần CVC (`CvcBlendingActivity`), AI Talk cùng Robot Lingua (`AiTalkActivity`, ngoại tuyến + Gemini API Key), Phòng thu Echo 3s (`EchoRecorderManager`), 25 Truyện tranh mini (75 câu), Phonics A–Z (104 câu), Đếm & Pha màu, Phân loại chủ đề, Tìm hình khác biệt, Xếp chuỗi 3 tranh, Flashcard 3D SRS SM-2, Bubble Pop 60s, Memory Flip, Đấu trường 20 câu.
6. **5 Mảnh ghép Trải nghiệm Gia đình & Flagship:**
   - **🎧 Tắm Tiếng Anh (`AudioBathActivity`):** Nghe thụ động theo Thế giới hoặc 25 truyện tranh (Anh → Chậm 0.6x → Việt → Ví dụ) + Hẹn giờ ngủ 10/20/30 phút.
   - **⚔️ Bố Mẹ & Bé Cùng Thi (`SplitBattleActivity`):** Chia đôi màn hình xoay $180^\circ$ + chế độ chấp 1 giây cho người lớn.
   - **🧭 Kiểm tra Xếp lớp 2 phút (`PlacementTestActivity`):** 8 câu minh họa tự gợi ý đúng Thế giới bắt đầu.
   - **🛡️ Kỷ luật màn hình & Giờ đi ngủ (`ParentToolsActivity`):** Giới hạn 15/20/30 phút/ngày + khóa giờ ngủ (21:00–06:30) với Robot Lingua đắp chăn đi ngủ + Biểu đồ kỹ năng 4 chiều + Tạo bài tập trường học trong 5 giây.
   - **✨ Độ mượt 120Hz:** Phản hồi lún kính Spring (`GlassTouchHelper`), pháo hoa `ConfettiOverlayView`, thanh tiến trình giải nén lần đầu và bố cục 2 cột cho Máy tính bảng.
