# LinguaFlow Kids

Ứng dụng Android học tiếng Anh cho trẻ em Việt Nam, `applicationId = com.linguaflow.app`. Từ bản 9.7.1 APK được ký bằng khóa mới, kèm xác nhận của khóa cũ, nên vẫn cài đè lên bản cũ mà không mất sao hay tiến độ của bé.

## Build, phát hành và tự cập nhật

Ứng dụng tự cập nhật, không cần tải và cài lại:

1. Mỗi thay đổi mã trên `main` được GitHub Actions kiểm thử, ký và đăng thành một bản phát hành mới, kèm `update.json` (mã phiên bản, dung lượng, SHA-256). Chỉ sửa tệp `.md` thì không phát hành.
2. Ứng dụng đọc `update.json` khoảng 6 giờ một lần, tự tải bản mới, đối chiếu SHA-256 và chữ ký rồi cài khi bé không học; gói nặng nên chỉ tự tải qua Wi-Fi. Dữ liệu giữ nguyên.
3. Điều kiện: đã bật “Cho phép cài ứng dụng từ nguồn này” cho ứng dụng (hỏi một lần khi mở), và mọi bản đều ký cùng một khóa.

Muốn tắt hoặc cập nhật ngay: ô “Tự cập nhật” trong phần cài đặt của ứng dụng. Mã nằm ở `AutoUpdate.java`, kịch bản phát hành ở `tools/phat-hanh.sh`.

Khóa ký nằm trong secret `KHOA_KY` (Settings > Secrets and variables > Actions), là một dòng JSON gồm `ks` (tệp khóa dạng base64), `pass`, `alias`, `old` và `oldpass` (khóa cũ, chỉ để xác nhận khóa mới). Không đưa tệp khóa hay mật khẩu vào repo.

## Mới trong 10.0

- Giao diện kính lỏng giữa trời và mây: thẻ kính nhìn xuyên xuống nền trời, nút chính nằm ở thanh kính dưới đáy, Cài đặt và Góc phụ huynh gọn thành từng dòng.
- Tự cập nhật trong nền, thay cho nút kiểm tra và cài đè trước đây.

## Mới trong 9.7.0

Chỉ tính khi bé làm đúng và đủ:

- Săn kho báu viết lại (`core/engine/TreasureHuntEngine.kt`): mỗi nhiệm vụ phải tìm đủ mọi món theo đề, chạm sai 3 lần thì nhiệm vụ không được tính và làm lại. Rương chỉ mở sau 5 nhiệm vụ đúng.
- Rương kho báu mỗi ngày: bước Học, Chơi, Lingua chỉ sáng khi bé làm xong thật. Mở màn hình ra xem không còn được tính.
- Bài tập: dưới 60% thì "Chưa qua bài", không sao, không tính hoàn thành (`core/engine/ExerciseScore.kt`). Bài kiểm tra tổng kết cần 70%.
- Luyện nói chấm đúng thứ tự từ, đọc thiếu từ hay nói lan man không được tính. Trò chơi và bài hát cũng tính sao theo kết quả thật.

Từ điển:

- Mục "Tất cả" hiện đủ 102.694 từ, cuộn liền từ A đến Z, có thanh chữ cái bên phải và số từ trên từng mục (`core/data/DictionaryIndex.kt`).
- Tìm trong cả tiếng Anh lẫn tiếng Việt, không giới hạn số kết quả. Gõ "dogs", "running", "went" vẫn ra từ cần tìm, gõ sai một chữ vẫn gợi ý.
- Hơn 600 từ thông dụng được đưa nghĩa hay dùng lên đầu. Dữ liệu gốc ghi "mum: lặng yên", "bye: thứ yếu".

Hình minh họa:

- Thêm 2.887 tranh. 5.820 từ có tranh của chính từ đó (bản cũ khoảng 1.400), 3.300 từ dùng tranh của thứ cùng loại, hơn 52.000 từ có biểu tượng lĩnh vực. Những từ còn lại hiện chữ cái đầu.
- Từ điển tranh cho bé tăng từ 365 lên 646 từ, 15 nhóm.
- Câu hỏi "đây là gì" chỉ dùng tranh nhìn là gọi được tên.

## Mới trong 9.6.0

- Từ điển tranh cho bé: 12 nhóm, 365 từ có tranh. Chạm tranh là nghe tiếng Anh rồi nghĩa tiếng Việt, có câu đố bằng tranh.
- Từ điển: mục "Có tranh" chỉ còn từ có tranh thật. Từ đã lưu luôn hiện đủ. Từ không có tranh hiện một chữ cái lớn thay cho chữ bị cắt.
- Kho bài: nút Quay lại về danh sách thế giới thay vì thoát ra. "Đường đi" hiện đủ mọi bài. Tên bài bỏ mã "Island 4 ·". Tìm được khi gõ không dấu.
- Săn kho báu: mỗi lượt 5 món rồi mở rương, tranh gợi ý đúng với món cần tìm, hết giờ vẫn tìm tiếp được.
- Bài hát: bấm "Câu sau" ở câu cuối thì sang bài kế tiếp, tranh trên sân khấu đổi theo lời.
- Báo cáo kỹ năng cho bố mẹ tính từ số câu bé trả lời đúng ngay lần đầu, ít nhất 5 câu mới hiện phần trăm.
- Câu hỏi nhìn tranh chỉ dùng từ có tranh thật.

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
| Từ điển tranh | `ui/kids/PictureDictionaryActivity.kt`, `core/data/PictureDictionary.kt` |
| Từ điển đầy đủ | `ui/parent/DictionaryActivity.kt`, `core/data/DictionaryDatabase.kt`, `core/data/DictionaryIndex.kt` |
| Săn kho báu | `ui/kids/TreasureHuntActivity.kt`, `core/engine/TreasureHuntEngine.kt` |
| Khám phá số, bảng màu | `ui/kids/NumberExplorerActivity.kt`, `ui/kids/ColorPaletteActivity.kt` |
| Mở cơ sở dữ liệu đóng gói | `core/data/PackedDatabase.kt` |
| Hồ sơ, sao, lịch ôn | `core/profile/ProfileManager.kt` |

Dữ liệu: 1.051 bài học, từ điển 102.694 từ, 546 tranh vẽ và 2.887 tranh từ vựng, dùng được khi không có mạng.

Dựng lại từ điển: `python3 scripts/build_dict_100k_db.py` (thêm `--fetch-online` để lấy lại từ nguồn).

Dựng lại tranh từ vựng: xem `scripts/pictures/README.md`. Sửa nghĩa thường dùng của từ: `scripts/dictionary/everyday.txt`.

Dựng lại bài hát: xem `scripts/songs/README.md`.

Giấy phép phông chữ (SIL OFL), từ điển (GNU GPL), tranh từ vựng (MIT, Apache 2.0, CC BY-SA 4.0) và ghi chú nguồn gốc bài hát nằm trong thư mục `licenses`. Dữ liệu từ điển theo GPL, cần xem kỹ điều khoản nếu định phát hành ứng dụng thương mại.
