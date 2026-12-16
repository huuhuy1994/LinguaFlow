# LinguaFlow Kids v9.1.0 — Trình Phát MP3/OGG 2 Chế Độ (Ca Sĩ & Beat) · Phòng Thu Bé Tự Hát Có Nhạc Nền · Đại Tu Toàn Bộ 12 Lỗi Giao Diện & Chức Năng

Phiên bản **v9.1.0** (`versionCode = 90100`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao vàng hay tiến độ của bé.

## 1. Trình phát MP3/OGG & Phòng thu Karaoke cho Bé (`SongAudioManager` + `KaraokeStudioRecorder`)
- **2 chế độ phát thật tách biệt:** `🎤 Ca sĩ hát` (MP3/OGG có lời) và `🎹 Nhạc Beat` (MP3/OGG không lời), kèm nút `🐢 Chậm 0.78x` giữ nguyên tông giọng (`PlaybackParams`) và tự dùng nhạc nền Piano/Ukulele/Xylophone sẵn có nếu bài chưa nạp file.
- **Chế độ `🎙️ Bé hát + Beat` thu cả bài:** Phát nhạc nền Beat dịu 58% xuyên suốt cả bài trong khi thu giọng bé không giới hạn 3 giây (tối đa 180 giây) với bộ khử vang phần cứng AEC, sau đó phát lại giọng bé hòa cùng nhạc nền.
- **Nút `📂 Nạp MP3` ngay trên thanh đỉnh Hát & Vè:** Bố mẹ nạp trực tiếp file MP3/OGG/M4A/WAV (Ca sĩ + Beat + file lời `.LRC` tùy chọn) tải từ mạng về máy cho từng bài hát.

## 2. Toàn bộ 12 lỗi giao diện & chức năng đã xử lý triệt để
1. `ToyCardDrawable`: tự động co tỷ lệ đế 3D `<= 16%` chiều cao view để chip nhỏ và `EditText` không bị đè chữ.
2. `AudioBathActivity`: sửa dứt điểm lỗi chữ trắng trên nền trắng ở chế độ sáng bằng bảng màu đêm dịu mắt riêng.
3. `MainActivity` Tab `Lingua`: đưa khung thoại câu hỏi lên toàn chiều ngang phía trên Robot 3D, không còn bị ép rớt chữ.
4. `MainActivity`: khóa nút mở Góc Phụ Huynh trong hộp đổi hồ sơ bằng `ParentGateDialog`.
5. `RobotMascotView`: phân tách chuẩn `ACTION_DOWN → ACTION_UP` cho vùng chạm Đập tay / Cù lét / Cổ vũ.
6. `StickerSceneActivity` & `BubblePopActivity`: chặn `ScrollView` cướp cử chỉ khi kéo Sticker hoặc bấm Bong bóng.
7. `LessonActivity`: thẻ lót 3D co giãn theo thẻ chính + đồng bộ màu vỏ Robot.
8. `ExerciseActivity`: chống cộng trùng sao kết quả, gắn hiệu ứng lún 3D cho mọi nút và phân tầng nổi–chìm lưới `2×2`.
9. `MemoryFlipActivity`: thêm `deckGen` chống lỗi đồng hồ úp thẻ khi bấm Chơi lại + hoàn thiện đủ 2 nhịp xoay 3D.
10. `PlacementTestActivity`: chống bấm đúp, cố định thứ tự đáp án và khóa cộng sao 1 lần.
11. `LuckyWheelActivity`: hủy animator khi đóng màn hình + cân bằng 1 lượt quay miễn phí/ngày (`-3 ⭐` lượt thêm).
12. `SettingsActivity`, `CertificateGenerator` & `activity_scroll_shell.xml`: thay toàn bộ `AlertDialog` xám sang `StorybookDialog`, đổi thanh kéo thừa thành tốc độ đọc + công tắc rung 3D và phủ nền trời `bg_home_sky` đồng nhất toàn bộ 22 màn hình.
