# LinguaFlow Kids v5.0.0 — 195 Tranh 2.5D Storybook WebP + Phủ 100% 530/530 Từ & Tối Ưu Toàn Diện

Phiên bản flagship **v5.0.0** (`versionCode = 50000`), giữ nguyên khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao, sticker hay tiến độ của bé.

## Những nâng cấp cốt lõi trong v5.0.0
1. **195 Tranh Minh Họa 2.5D Storybook WebP thật (`assets/art_25d/` — 1,64 MB):** Đã cắt nén đồng bộ `256×256 WebP` cho 195 từ cốt lõi trẻ 4–10 tuổi (*Chào hỏi chuẩn ngữ cảnh, Gia đình, Cảm xúc, Động vật, Đồ ăn, Trường học, Cơ thể, Trái cây & Rau củ, Sở thú & Đại dương, Côn trùng & Thiên nhiên, Phương tiện & Địa điểm, Đồ chơi & Cổ tích, Nhà cửa & Quần áo, Thể thao & Cắm trại, Nghề nghiệp & Khoa học, 4 Mùa & Lễ hội, Giao tiếp & Bếp núc*).
2. **Phủ 100% 530/530 từ cốt lõi & 1.000 bài học (0 emoji thô):** Kết hợp bộ dựng Vector 2.5D nâng cấp (`KidsArtRenderer` + `KidsVectorFallbackRenderer` có viền mềm, đổ bóng, quốc kỳ, khoa học, thể thao, tình huống) kèm bộ kiểm định tự động `semanticArtGuardV5` trong Unit Test.
3. **Hiệu năng 120Hz & Tối ưu Bộ nhớ:**
   - **`ArtBitmapCache` (`LruCache`):** Giải mã WebP và rasterize Vector đúng 1 lần, loại bỏ cấp phát nặng trong `onDraw()`.
   - **`RecyclerView` (`StorybookListAdapters.kt`):** Cuộn mượt danh sách 1.000 bài học & kết quả Từ điển 100.000+ từ SQLite FTS5.
   - **Âm thanh & Cảm giác chạm:** Chống chồng giọng đọc (`180ms` debounce) + rung phản hồi nhẹ Haptic trên nút 3D (có công tắc bật/tắt trong Cài đặt).
4. **Đồng bộ 15/15 Màn hình & Hộp thoại (`StorybookDialog.kt`):** Nút quay lại tròn `KidsUiIconView` ở mọi màn hình con, thay sạch hộp thoại Android xám mặc định bằng hộp thoại pastel 3D, giữ trọn 3 biểu tượng ColorOS 17 đổi trực tiếp trong Cài đặt và toàn bộ 25+ chế độ học/game/phụ huynh.
