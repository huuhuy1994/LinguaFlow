# LinguaFlow Kids v8.4.0 — Hoàn Thiện 100% Chuẩn Phác Thảo 2.5D Storybook · Robot 2.5D 6 Biểu Cảm · Giọng Hát Auto-Tune & Thu Âm Chấm Điểm

Phiên bản hoàn thiện chuẩn phác thảo **v8.4.0** (`versionCode = 80400`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao vàng hay tiến độ của bé.

## Toàn bộ tinh chỉnh chuẩn 100% phác thảo trong v8.4.0
1. **Robot Lingua 2.5D có khối bóng, phản quang kính & 6 biểu cảm động (`RobotMascotView.kt`):**
   - Bổ sung bóng đổ, ánh phản chiếu mặt kính, trái tim phát sáng, vương miện đính đá, cùng trạng thái **`SINGING`** (cầm micro vàng hát có nốt nhạc bay) và **`LISTENING`** (sóng âm xanh phát sáng hai bên tai).
2. **Trang chủ (`MainActivity` + `TreasureQuestBarView`):**
   - Thanh Rương Kho Báu nâng cấp thành **thanh tiến độ vàng có 3 ngôi sao nổi & Rương gỗ 2.5D thật** nổi trên nền trời mây hoa cúc `bg_home_sky`.
3. **Bản đồ Đảo Chủ đề (`TopicMapActivity`):**
   - Đổi toàn bộ bài học thành **Huy chương tròn 2.5D (`98–112dp`)** uốn lượn hình chữ S trên bản đồ đảo cối xay gió `bg_topic_map` kèm vòng sáng vàng quanh bài đang học và 3 sao vàng phía dưới.
4. **Sân khấu Hát & Vè (`SingAlongActivity` + `SmilingStarProgressView` + `PitchLockedVocalVocoder`):**
   - Kết hợp sân khấu rèm đỏ 2.5D (`bg_theater_stage`), Robot cầm micro vàng, **thẻ Karaoke kính tối sao lấp lánh**, **thanh tiến độ ngôi sao cười**, **4 nút chế độ** (*Robot hát · Hát chậm · Thu âm bé hát · Chấm điểm vui*), bộ hát khóa cao độ TD-PSOLA độ lệch 0 ms và số sao vàng ngay thanh đỉnh.
5. **Học thẻ 3D (`LessonActivity`), Săn Kho Báu (`TreasureHuntActivity`), Vườn Thú Cưng (`StickerWardrobeActivity`), Cảnh Sticker (`StickerSceneActivity`) & Bằng Khen (`CertificateGenerator`):**
   - Học thẻ có bộ bài xếp chồng 3D, 2 nút ngang `Nghe lại / Rùa chậm 0.6x` và Robot cổ vũ + bong bóng thoại có đuôi.
   - Săn Kho Báu có nền trời sáng 2.5D, **vòng đếm ngược cung tròn `CountdownRingView`**, Robot đứng cạnh bong bóng thoại có đuôi.
   - Vườn Thú Cưng có mũi tên `→` nối 4 cấp tiến hóa + huy hiệu sao/XP thanh đỉnh; Bằng Khen có ruy-băng vàng uốn cong phía sau tiêu đề.
