# Ten Rings V17 · Dựng lại phần âm thanh

Bản JAR đã chứa đủ bốn đoạn OGG. Các tệp dưới đây chỉ dành cho người muốn phối lại.

Giải nén Ten-Rings-V17-AudioKit.zip tại thư mục gốc dự án. Chạy Python 3 có NumPy và SciPy, FFmpeg trong PATH, cùng skill add-sound tại ~/.claude/skills/add-sound. Đứng ở thư mục có build.gradle.

1. Chạy `python tools/sfx/mix.py` để dựng bản thô và danh sách thời điểm ở work/audio17.
2. Chạy `python tools/sfx/master.py` để tạo WAV và cập nhật bốn OGG trước khi build. Nếu thay đổi phối âm, kiểm tra lại mức đỉnh, độ dài và đồng bộ trước khi đóng gói.
3. Chạy `gradlew.bat --offline build` nếu đã có bộ nhớ đệm ForgeGradle. Lần đầu có thể bỏ --offline.

Cues dùng giây theo video 30 fps, không dùng số khung nội bộ của shader. Cột db là mức RMS của cửa sổ 40 ms mạnh nhất trong từng lớp trước khi cộng các lớp. Bass, kèn và bốn nốt ở đoạn nổ nằm trong score.py, tự tổng hợp nên không có mẫu kèm theo. Mỗi sự kiện điện lấy nhịp từ rings.frag. Nhịp quét dựa trên Orbit.roll. Danh sách nguồn và dấu SHA-256 nằm trong bank.json.

Các mốc đổi đoạn là khung 348, 463 và 769. Hai lần đầu có 80 ms hòa âm. Nhịp nổ tách riêng để máy người xem đợi tín hiệu máy chủ. Bản WAV xuất riêng có tốc độ mẫu 48 kHz, stereo 24 bit.

Để bổ sung công cụ kiểm tra trực quan tùy chọn của skill, có thể dùng `pip install "earshot[listen,images] @ git+https://github.com/Leonxlnx/earshot"`. Không cần cài công cụ này để chơi.
