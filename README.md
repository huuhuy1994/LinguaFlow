# LinguaFlow Kids v9.0.0 — Robot Lingua 3D Sứ Bóng Giao Tiếp · Toàn Bộ Giao Diện Nổi Khối 3D · Bộ Hát LPC Khóa Cao Độ Khớp 100% Nhịp Nhạc

Phiên bản flagship **v9.0.0** (`versionCode = 90000`), giữ nguyên `applicationId = com.linguaflow.app` và khóa ký cố định `app/linguaflow-signing.jks` để cài đè trực tiếp không mất sao vàng hay tiến độ của bé.

## Toàn bộ nâng cấp trong v9.0.0
1. **Bộ Hát Khóa Cao Độ LPC (`PitchLockedVocalVocoder` + `KidsSingEngine v9.0`):**
   - Đồng bộ 1–1 từng âm tiết với từng nốt nhạc MIDI và trường độ phách trên cả 10 bài hát thiếu nhi.
   - Tách bỏ ngữ điệu đọc phẳng bằng **Levinson–Durbin LPC bậc 14** và phát lại bằng xung thanh quản Rosenberg khóa chính xác vào tần số nốt nhạc (có lướt nốt `portamento 28ms`, rung ngân `vibrato 5,4 Hz` và kéo ngân nguyên âm cuối câu), trộn chung vào 1 luồng `AudioTrack` duy nhất với nhạc đệm (`0 ms` lệch nhịp) và dựng sẵn câu kế tiếp chạy song song.
2. **Robot Lingua 3D Sứ Bóng & Giao Tiếp Tương Tác (`RobotMascotView v9.0` + `linguaflow_art_25d_v90.zip`):**
   - Gồm **6 tư thế Robot 3D sứ bóng** tách nền trong suốt (`robot_3d_happy/star/singing/listening/tickle/sleepy`) đứng trên bục xanh nổi khối 3D có bóng tiếp xúc, nghiêng theo cảm biến cầm máy, hỗ trợ chạm **Cù lét 😄 · Đập tay ✋ · Đố vui 🎲**, **Nhại giọng Robot vui (`Voice Echo Buddy`)** và **4 màu vỏ sứ 3D + Cánh Thiên Thần 3D**.
3. **Hệ Thống Nổi Khối 3D Toàn Ứng Dụng (`ToyCardDrawable` + `GlassTouchHelper`):**
   - Đế khối đúc dày `6.5–7.5dp`, viền sáng phản quang trên, bóng đổ mềm, nhấn lún vật lý `4.5dp` kèm lò xo đàn hồi, hình minh họa nhô khỏi khung và phân tầng nổi–chìm khi chọn đáp án.
4. **4 Tính Năng Mới:** **`Lingua Says!`** (24 lệnh vận động giọng nói), **`Voice Echo Buddy`**, **`Vòng Quay Kho Báu 3D Hằng Ngày`** (`LuckyWheelActivity`) và **`Xưởng Đổi Màu Robot 3D`**.
