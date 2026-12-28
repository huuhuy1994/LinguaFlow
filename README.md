# LinguaFlow Kids v9.5.0

Ứng dụng Android học tiếng Anh cho trẻ em Việt Nam. Phiên bản `9.5.0` (`versionCode = 90500`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký `app/linguaflow-signing.jks`, nên cài đè lên bản cũ không mất sao hay tiến độ của bé.

## Tạo file APK

1. Đưa mã nguồn này lên nhánh `main`. GitHub Actions tự chạy kiểm thử rồi tạo APK đã ký.
2. Vào tab **Actions**, mở lần chạy mới nhất, tải `LinguaFlow-Kids-v9-APK`.
3. Muốn nút "Kiểm tra & Cài đè bản mới" trong ứng dụng thấy bản này, tạo tag `v9.5.0` để GitHub đăng thành Release.

## Mới trong 9.5.0

- Thay giọng của cả 12 bài bằng mô hình chuyên để hát, âm sắc gần giọng trẻ em, lời rõ hơn. Vocal: CHiAKi (DiffSinger).
- Giọng có lấy hơi giữa các câu, mạnh nhẹ theo câu, nhịp xê dịch nhẹ; câu lặp lại là lần hát khác, không chép lại.
- Nâng tông vừa giọng bé, tám bài được hát chậm lại cho bé theo kịp, giọng hát nổi hơn nhạc đệm.

## Mới trong 9.4.0

- 12 bài hát thu sẵn trọn vẹn, đúng giai điệu, nhịp và lời của bài gốc, có nhạc đệm. Bản cũ ghép từng mẩu tiếng máy đọc nên đứt giữa các câu và sai nốt.
- Chữ sáng theo mốc thời gian của từng từ, xuất cùng lúc với file nhạc (`assets/songs/songs.json`).
- Màn hình hát mới: chọn bài bằng tranh, tạm dừng, lùi hoặc tới một câu, hát chậm, chỉ nghe nhạc, tập từng câu.
- Bé hát cùng nhạc rồi nghe lại khớp với nhạc. Sao được cộng theo số câu bé có hát.
- Bỏ ba bài Five Little Ducks, If You're Happy và The Wheels on the Bus vì chưa chắc đã hết bản quyền. Thay bằng Bingo, Mary Had a Little Lamb, This Is the Way, This Old Man và Jingle Bells.
- Nạp nhạc riêng chuyển vào khu vực bố mẹ. Bài đã nạp ở bản cũ vẫn còn.

## Mới trong 9.3.0

- Sửa hàng ô ở tab Học và tab Chơi bị ép dẹt trên máy thật (`ui/common/EqualRow.kt`).
- Sửa từ điển và kho bài không mở được trên máy thật: Gradle tự giải nén tệp `.gz` trong assets và bỏ đuôi khi đóng gói, còn mã cũ chỉ tìm tên có đuôi `.gz` (`core/data/PackedDatabase.kt`). Cài đặt, mục Phiên bản, cho biết dữ liệu có mở được không.
- Khóa phụ huynh có bàn số riêng, không gọi bàn phím của máy.
- Khám phá số 1–999, bảng 28 màu, trò nghe và tìm số, nghe và tìm màu, bài "Thêm nhiều xe".
- Thẻ số có khối đếm. Phụ kiện của robot khớp với đầu ở mọi tư thế.

## Giao diện cho bé

- Lần đầu mở, bé chọn bạn đồng hành, bố mẹ chọn tuổi và nhập tên. Không còn tiến độ giả cài sẵn.
- Trang chủ có một nút chính "Học thôi!", bài tiếp theo hiện sẵn bằng tranh.
- Mỗi lần học một từ, tranh lớn, tự đọc. Vuốt hoặc bấm nút xanh để sang từ mới.
- Đề bài nào cũng nghe được bằng tiếng Việt. Đáp án chữ có loa riêng cho bé chưa biết đọc.
- Nút kết quả và "Tiếp theo" luôn nằm sát mép dưới. Trả lời sai không bị trừ điểm, câu sai được hỏi lại ở cuối buổi.
- Chữ tròn có đủ dấu tiếng Việt (Baloo 2, Nunito), nút to, tự co giãn từ máy nhỏ đến máy tính bảng.

## Học tập

- Bài học dẫn dắt: học từ, luyện nghe, nhìn, nói, rồi mở quà.
- Từ sai và từ đến hạn tự vào mục "Ôn từ" trên trang chủ.
- Tập tô chữ chấm theo nét thật, vẽ bừa không được tính.
- Bảy dạng bài trước đây có trong mã nhưng không có đường vào nay đã mở: chữ cái đầu, đếm và màu, phân nhóm, vị trí, xếp tranh, thử thách 20 câu, kiểm tra tổng kết.
- Sửa nghĩa tiếng Việt của 50 câu mẫu bị ghi nhầm bằng mô tả bài học.
- Từ điển là dữ liệu thật của Hồ Ngọc Đức, hơn 102.000 mục. Bản cũ chỉ có khoảng 1.500 từ thật, còn lại là cụm từ máy ghép, có cả tiếng Anh sai như "goed", "childs".

## Bố mẹ

- Giới hạn giờ, giờ ngủ và nhắc nghỉ mắt tính trên mọi màn hình, không chỉ trang chủ.
- Thêm, đổi tuổi và xóa hồ sơ của bé. Bài bố mẹ giao được lưu lại sau khi tắt ứng dụng.
- Tệp sao lưu không còn chứa khóa Gemini API.

## Cấu trúc chính

| Phần | Vị trí |
| --- | --- |
| Lớp nền mọi màn hình, mảnh ghép giao diện | `ui/common/KidsActivity.kt`, `ui/common/KidsUi.kt` |
| Màn hình chào | `ui/welcome/WelcomeActivity.kt` |
| Học từ, luyện tập | `ui/lesson/LessonActivity.kt`, `ui/exercise/ExerciseActivity.kt` |
| Tạo câu hỏi | `core/engine/ExerciseEngine.kt` |
| Bộ đọc dùng chung | `core/audio/TtsHub.kt` |
| Tính giờ học | `core/session/ScreenTimeTracker.kt` |
| Hát tiếng Anh | `ui/kids/SingAlongActivity.kt`, `core/audio/SongPlayer.kt`, `core/data/SongBook.kt`, `core/data/FamilySongs.kt` |
| Khám phá số, bảng màu | `ui/kids/NumberExplorerActivity.kt`, `ui/kids/ColorPaletteActivity.kt` |
| Mở cơ sở dữ liệu đóng gói | `core/data/PackedDatabase.kt` |
| Hồ sơ, sao, lịch ôn | `core/profile/ProfileManager.kt` |

Dữ liệu: 1.051 bài học, từ điển khoảng 102.000 từ, 546 tranh, dùng được khi không có mạng.

Dựng lại từ điển: `python3 scripts/build_dict_100k_db.py` (thêm `--fetch-online` để lấy lại từ nguồn).

Dựng lại bài hát: xem `scripts/songs/README.md`.

Giấy phép phông chữ (SIL OFL), từ điển (GNU GPL) và ghi chú nguồn gốc bài hát nằm trong thư mục `licenses`. Dữ liệu từ điển theo GPL, cần xem kỹ điều khoản nếu định phát hành ứng dụng thương mại.
