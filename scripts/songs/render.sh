#!/bin/bash
# Hát mỗi bài vài lần, export.py sẽ chọn lần rõ lời và đúng nốt nhất cho từng câu.
# Hát thấp hơn 3 nửa cung và chậm hơn tương ứng, rồi phát nhanh lại: giọng thành giọng trẻ em mà lời vẫn rõ.
set -e
CLI="${CHIAKI:-chiaki}/OpenUtau.Cli"; mkdir -p work takes
for k in ${*:-twinkle abc head_shoulders macdonald bingo lamb this_way old_man boat rain sheep jingle}; do
  python3 score.py $k 0 3; "$CLI" ustx work/$k.json --out work/$k.ustx
  for seed in 1 2 3; do
    python3 sing.py work/$k.ustx takes/${k}_$seed.r.wav takes/${k}_$seed.json $seed
    python3 vocal.py takes/${k}_$seed.r.wav takes/${k}_$seed.json takes/${k}_$seed.m.wav 3
  done
done
