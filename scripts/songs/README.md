# Dựng lại các bài hát

Các file trong `app/src/main/assets/songs` được tạo từ thư mục này. Không cần chạy lại khi đóng gói ứng dụng.

- `songs.py`: lời, nghĩa tiếng Việt, giai điệu (ký hiệu ABC), tông, tốc độ và hợp âm của từng bài. Muốn sửa hoặc thêm bài thì sửa ở đây. Chạy riêng file này để kiểm tra mọi ô nhịp có đủ phách.
- `score.py`: chuyển sang bản nhạc cho chương trình hát, chỉnh phát âm các chữ cái và vài từ đặc biệt, thêm tiếng lấy hơi giữa các câu và cho nhịp xê dịch nhẹ như người hát.
- `render.sh`: hát mỗi bài ba lần, thấp và chậm hơn rồi phát nhanh lại để thành giọng trẻ em. Số 3 là số nửa cung, càng lớn giọng càng trẻ.
- `sing.py`: giữ cách luyến tự nhiên của giọng, chỉ kéo nốt bị lệch về đúng cao độ.
- `vocal.py`: xử lý giọng hát, mạnh nhẹ theo từng câu. `judge.py`: chấm độ rõ lời và đúng nốt của từng câu.
- `arrange.py`: phần đệm. `export.py`: chọn lần hát rõ nhất cho từng câu (câu lặp lại dùng lần hát khác nhau), trộn và xuất `.ogg` cùng `songs.json`.

Chuẩn bị: tải bản dòng lệnh `OpenUtau-Chiaki-cli-linux-x64.tar.gz` (bản 1.4.0, giọng CHiAKi v1.8.3) từ trang phát hành của `chiakich/OpenUtau-chiaki`, giải nén vào thư mục `chiaki/` hoặc đặt biến `CHIAKI`. Cài `pip install pyyaml mido numpy scipy soundfile pyworld sherpa-onnx` và `fluidsynth`, `fluid-soundfont-gm`, `vorbis-tools`, `ffmpeg`. Phần chọn câu dùng `sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8` và `sherpa-onnx-whisper-small.en` của `k2-fsa/sherpa-onnx`, đặt trong thư mục `m/`.

```
bash render.sh
python3 export.py
```

Đổi nhạc xong thì tăng `SongBook.MUSIC_VERSION` để bản thu cũ của bé không bị ghép với nhạc mới.
