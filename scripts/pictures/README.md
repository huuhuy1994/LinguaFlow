# Tranh từ vựng

Thư mục này dựng ba thứ cho ứng dụng:

- `app/src/main/assets/linguaflow_art_words_v97.zip`: 2.887 tranh.
- `scripts/dictionary/word_pictures.tsv.gz`: từ nào dùng tranh nào. `ART:` là tranh của đúng từ đó, `KIN:` là tranh của thứ cùng loại, `TOPIC:` là biểu tượng lĩnh vực đặt cạnh chữ cái đầu.
- `core/data/PictureWords.kt`: tên các tranh. Tranh có dấu `~` chỉ gợi ý nghĩa, không đem ra đố bé.

Không cần chạy lại để tạo APK, vì kết quả đã có sẵn trong kho mã.

## Chạy lại

```bash
cd scripts/pictures
mkdir -p work && cp package.json work/ && (cd work && npm install)
git clone --depth 1 https://github.com/mulberrysymbols/mulberry-symbols work/mulberry-symbols-master
pip install pillow wordfreq
python3 build_word_pictures.py
python3 ../build_dict_100k_db.py --assets ../../app/src/main/assets
```

Chọn tranh bằng tay trong `words/cur1.txt` … `cur4.txt`, mỗi dòng `từ = tranh`. Chữ đầu cho biết bộ tranh: `f:` Fluent Emoji (không ghi gì cũng là bộ này), `m:` Mulberry, `o:` OpenMoji, `n:` Noto, `c:` Flat Color Icons, `flag:` Circle Flags, `w:` tranh vẽ cũ của ứng dụng. `words/auto.txt` là phần ghép tự động theo tên, do `auto.py` tạo.

Giấy phép của từng bộ tranh: `licenses/Pictures-NOTICE.txt`.
