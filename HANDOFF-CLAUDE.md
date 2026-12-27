# Bàn giao Ten Rings V17 cho Claude

Bạn đang tiếp quản mod Minecraft độc lập Ten Rings tại `D:\fileluu\Tools\shang-chi` trên Windows, dùng PowerShell. Trao đổi bằng tiếng Việt. V17 tương ứng 0.17.0, đã đăng CurseForge ngày 26/12/2026. 0.17.1 thêm cách thoát và hủy phim, và sửa crash trên NeoForge 26.3.0.119 (thân hàm `SoundEngine.play` chuyển sang `playWithoutEvent`). 0.17.1 đã đăng CurseForge ngày 26/12/2026. 0.18.0 có hố rộng gấp 3 ở cả bốn bản và luật chơi tắt phá block, đã đăng CurseForge ngày 26/12/2026; mã đào 0.17.1 nằm ở `work/v171-shipped/`. V15 và V16 vẫn được giữ trong outputs để so sánh. `release.bat` đăng bốn JAR lên CurseForge project 1901051 sau khi hỏi Y, token đọc từ God Wand. Chỉ đăng khi chủ dự án yêu cầu. Hãy giữ nguyên mốc này để so sánh và chờ yêu cầu tiếp theo của chủ dự án trước khi thay đổi tính năng.

## Đọc trước

1. Đọc `README.md`, `outputs/Ten-Rings-V17-QA.md` và `tools/sfx/README.md`.
2. Xem `outputs/Ten-Rings-V16.mp4` có tiếng, `outputs/Ten-Rings-V16-Compare.mp4` đặt phim gốc cạnh V16 và `outputs/Ten-Rings-V16-Changes.mp4` đặt V15 cạnh V16.
3. Nếu cần đối chiếu phim, tìm hai video gốc trong Downloads theo ID 7722272044544576776 và 7722775855415545140. Bản đầu rõ hơn nhưng quay dọc. Cắt phần đen để xem ngang, bỏ thoại. `outputs/Ten-Rings-V14-Compare.mp4` hữu ích cho các cảnh trước đoạn kết, lưu ý camera lật của V14 đã bị thay thế.
4. Giữ các tệp `Ten-Rings-V15-*`, `Ten-Rings-V16-*` và `Ten-Rings-V17-*` (source, Mods, AudioKit, SHA256) trong outputs làm mốc khôi phục. Thư mục gốc hiện không có .git. Tách đầu ra phiên bản tiếp theo. Có thể tham khảo God Wand của chủ dự án tại `D:\fileluu\Tools\GodWand\repo`. Ten Rings chạy riêng.

## Trải nghiệm cần giữ

- Chỉ một chiêu lớn. Game dựng hình realtime với skin và hình học người chơi Minecraft. Video MP4 dùng để duyệt. Không tạo nhân vật Shang-Chi riêng, không thêm Aquaman hay thoại.
- Lệnh `/give @s tenrings:ten_rings`. Cúi và nhấn chuột phải để xem thử riêng an toàn. Chuột phải bình thường gây sát thương và phá địa hình vĩnh viễn. V đổi phim và góc tự do ngay giữa chiêu. F5 dùng cùng góc tự do. Từ 0.17.1, Esc trong phim chỉ rời phim: người chơi thôi múa, vòng vẫn chạy, V để quay lại phim. Phím cúi trong phim để hủy, chỉ trước khung 498. Ngoài phim, Esc mở menu như thường và cúi không hủy. Trên Forge, sự kiện phím đến sau khi game đã mở menu tạm dừng.
- Người tung chiêu xem phim nếu bật. Người khác cùng chiều trong phạm vi 320 block quanh tâm thấy vòng, bóng hành tinh và ánh sáng tại thế giới thật. Tắt phim vẫn có âm thanh và tác dụng thật. Khi thử phá địa hình chỉ dùng thế giới QA riêng.
- Ưu tiên cảm giác khổng lồ, quán tính, lực nén và nguyên nhân của từng chuyển động. Lõi trắng đặc, viền vàng cam theo ánh mặt trời, năng lượng xanh dương và xanh ngọc. Giữ độ sáng nền của vòng khi chớp. Hơi lạnh liên tục, gió và tàn ảnh phát triển theo tốc độ. Tránh mây xuyên vòng, các lớp tàn ảnh đều như bản sao và khói che hết cảnh.

## Timeline đã chốt

Phim dài 1.027 khung ở 30 fps, khoảng 34,23 giây. Số dưới đây là khung xuất, bắt đầu từ 0. `Orbit.playhead` đổi sang đồng hồ nội bộ 1.410 khung. Dùng `Orbit.seconds` để đổi ngược. Đặc biệt, khung nổ trên video là 769, trong shader là 1152.

| Khung | Chuyển động cần bảo toàn |
|---|---|
| 0–154 | Hai hành tinh áp sát. Người chơi tung một điểm sáng nhỏ, tách thẳng thành 10 hướng cách nhau 36°. Không vẽ mũi tên. |
| 155–329 | Mỗi vòng xoáy tại chỗ rồi nở dần theo mặt ngang. Vòng đầu mất khoảng 0,56 giây, sau đó đạt 2,93 vòng/giây. Chưa quay cả đội hình. Máy lướt sang trái ở 216–310, rồi nhìn từ trên xuống nền tuyết. |
| 330–409 | Từ đúng giây 11 cả đội hình mới tăng tốc quay và lật dọc. Vành gần máy đi từ phải sang trái. Giữ cao độ tâm. **Khóa vị trí, hướng nhìn và tiêu cự từ 348 đến hết 409**. Các vòng giữ nguyên kích thước và khoảng cách rộng suốt cú lật, `Orbit.gather` chỉ thu tâm lại sau cú cắt sang người chơi. Giữ xoáy riêng qua cả cú máy. Không thêm góc nhìn thứ nhất. |
| 410–496 | Cắt về người chơi vặn vai, đổi tay và đẩy lên. Vòng mới hãm sau cú cắt. Ở 463 chuyển sang cận mặt biển, vành trượt ngang làm nước bắn tung, có bụi và khói. |
| 497–768 | Hành tinh trên chạm vòng, rung ngắn và nước bắn lần hai. Dừng chuyển động cơ học, chỉ năng lượng chảy quanh lõi. Hai mặt cầu vẫn tiến vào chậm dần, ép dẹt các vòng. 29 nhịp điện lóe ngẫu nhiên, tối đa hai vành cùng sáng. |
| 769–1026 | Impact frame, nổ và sóng xung kích đẩy hai hành tinh ra. Giữ máy xa khi thu 10 vòng về. Mỗi mặt cầu có 10 dấu lún nhẹ. Flare mặt trời, hòa thẳng về gameplay trong 0,9 giây cuối. Không chèn cảnh cận thu vào tay hay màn khói kéo dài. |

## Bản đồ mã nguồn

- `src/main/java/dev/tenrings/` là bản Forge. `Orbit.java` quản lý thời gian, quỹ đạo, tiếp xúc và camera. `Form.java` chứa thế võ. `PlayerCast.java` biến đổi lưới skin, tách khớp tay chân. `Stage.java` dựng HDR nhiều lượt bằng OpenGL. `RingsClient.java` quản lý từng lượt cast, HUD, camera và render. `RingsAudio.java` phát theo từng lượt. `TenRings.java` đăng ký vật phẩm, âm và gói mạng.
- `Collapse.java` chốt tâm cách người chơi 110 block theo hướng ngang. Máy chủ kiểm tra lượt cast, quyền xây và thời điểm trước khi gây sát thương tối đa 240 trong bán kính 90. `Footprint.java` tạo 10 khe có mép lở, sâu tối đa 60, dài tới 150 block. Hai khe phía người chơi ngắn hơn. Đất vỡ theo tám lượt: sáu lượt ở tick 332–492 khi vòng bị ép (máy khách báo ở khung 498), lượt BURST và FULL sau cú nổ ở khung 769. Có mảng đất bẩy lên và khối văng ra. Chủ dự án không muốn khối trông như dung nham. Chia tải qua nhiều tick, giữ block entity và khối không thể phá. Hủy sau nổ không hoàn tác. Từ 0.18.0, `Footprint.basin()` làm sụt vùng bán kính 90 (khoảng 950 nghìn khối), chủ dự án đã chốt. Khối bị vây kín bởi các cột cùng đợt được xóa không báo khối bên cạnh (`quiet()`), khối giáp đất còn lại vẫn báo.
- `src/main/resources/assets/tenrings/shaders/` có rings, cosmos, atmosphere, ocean, spindrift, spray, ejecta, nova, finish. Các shader ground, scar, smoulder, kata và world cho góc tự do. `Scar.java` giữ hố và khói sau chiêu. Texture có sẵn. `tools/materials.py` và `tools/weather.py` dùng khi cần tạo lại.
- Cả bốn dùng chung Stage, Orbit, Form, Footprint và phần lớn tài nguyên. **Sửa ở Forge chưa chắc đã cập nhật các port.** Xem `ports/shared/java` cho Settings và RingsAudio, `ports/fabric-1.20.1/src/main` cho bản Fabric cũ, `ports/mc-26.3/shared` cho hai bản mới. Entry, ClientEntry và StreamMixin của 26.3 tách theo loader. Có các bản sao Collapse, RingsClient, TenRings và PlayerCast cần đối chiếu khi thay đổi.
- 26.3 hỗ trợ OpenGL. `Surface.java` lưu và khôi phục trạng thái GL, `RenderMixin.java` chạy ở đầu render3dHud trước khi game xóa depth. Hai build.gradle 26.3 biến đổi shader ground và scar để đảo depth và player để lấy pixel skin sắc nét. Tránh đảo ảnh lần nữa. NeoForge lấy stream qua SoundInstance, Fabric qua SoundBufferLibrary. Nếu đổi phiên bản game, kiểm tra lại mixin đích. Bản không có event của Forge dùng ArmMixin (giấu vật phẩm trên tay), PlayerMixin (dáng múa ngoài thế giới) và CameraMixin (rung, nhìn lên trời khi chiếu phim để game khỏi vẽ thế giới). 26.3 không đưa độ nhún khi đi vào ma trận camera, nên RenderMixin tự cộng lại, nếu bỏ thì khói sẽ trôi theo người chơi. Thẻ `BlockTags.DIRT` của 26.3 không còn gồm cỏ, dùng `SUBSTRATE_OVERWORLD`.

## Âm thanh

25 mẫu CC0 trong 140 lượt âm, thêm 68 lượt bass, tiếng rền và kèn tự tổng hợp trong `mix.py` và `score.py`. Chủ dự án không thích tiếng gió ồn, muốn bass và tiếng đất đá vỡ, tiếng vỡ sau cú nổ phải ngắn. Nguồn gốc bộ mẫu: Chín mẫu từ `G:\Filmora\SFX-CC0`, 15 từ thư viện add-sound và 9 từ Freesound. Dùng skill `C:\Users\khang\.claude\skills\add-sound\SKILL.md` khi cần bổ sung. Giữ bản gốc, lưu nguồn và kiểm tra giấy phép CC0. Chủ dự án yêu cầu SFX riêng, không thêm tiếng mặc định Minecraft hay audio phim. Không dùng lại tiếng kim loại ting ting trong trẻo, chủ dự án thấy nó giống âm mặc định của agent. Riêng đoạn nổ có vài nốt và bass theo yêu cầu.

Xem `tools/sfx/bank.json`, `cues.json`, `CREDITS.md`, `mix.py`, `master.py`. Giải nén AudioKit vào bản sao dự án khi cần phối lại. Bộ mẫu không cần cho build JAR. Bốn OGG ascent, orbit, pressure, release bắt đầu ở khung 0, 348, 463, 769. Hai chỗ nối đầu hòa 80 ms. Người xem chờ xác nhận nổ từ máy chủ. Khi chỉnh thời gian, đồng bộ cả Java, shader, mix và kiểm thử. Chỉnh âm lượng qua Players hoặc effectVolume, mặc định 0.74. Forge dùng config/tenrings-client.toml, các port dùng config/tenrings-client.properties.

## Build và kiểm thử

Chạy từ thư mục gốc. Các lệnh sau dùng cache Gradle của máy này.

```powershell
$env:JAVA_HOME='C:/Program Files/Microsoft/jdk-17.0.21.21-hotspot'
.\gradlew.bat --offline build
if ($LASTEXITCODE) { throw 'Forge build failed' }
$env:JAVA_HOME='C:/Program Files/Microsoft/jdk-25.0.5.21-hotspot'
foreach ($dir in 'ports/fabric-1.20.1','ports/mc-26.3') {
    Push-Location $dir
    try {
        .\gradlew.bat --offline build
        if ($LASTEXITCODE) { throw "Build failed in $dir" }
    } finally { Pop-Location }
}
```

- Bản chơi ở build/libs của từng module. Forge chạy Java 17, Fabric 1.20.1 chạy Java 17 nhưng Gradle port dùng JDK 25. Hai bản 26.3 chạy Java 25. Fabric cần Fabric API tương ứng. Phiên bản loader đã thử nằm ở README.
- `src/test/java/dev/tenrings/OrbitChecks.java` kiểm tra hình học và camera, chạy qua checkOrbit của Forge. Đã qua 28.200 mẫu vòng. Để dựng phim có nhân vật dùng JDK 17 và `gradlew.bat --offline -PtenringsLab build`. Không phát hành JAR có hậu tố lab. Đọc hướng dẫn xuất phim trong README.
- Các script QA cục bộ ở `work/` tham chiếu cache và fixture God Wand riêng trên máy, không nằm trong ZIP mã nguồn. `game16.py` ghi phim lab (`film`) và thử Forge (`game`), `portTest16.py` thử ba port, tên thư mục có `slow` sẽ ghìm máy chủ dưới 15 TPS, `deliver16.py` ghép video, `livecheck15.py` so tín hiệu thu OpenAL, `qaSheet15.py` ghép ảnh. Ví dụ `python work/portTest16.py fabric-26.3 worldCheck01` tạo thư mục QA mới có chữ world để tắt phim. Chọn tên chưa tồn tại. Các script có đường dẫn và số bản cố định, kiểm tra trước khi tái dùng. Không chạy lại các script sinh mã cũ trong work vì có thể ghi đè bản đã sửa.
- V17 đã chạy trong thế giới thử ở cả bốn bản, chi tiết ở `outputs/Ten-Rings-V17-QA.md`. Bộ thử là `work/qa17.py` (Forge, tên chứa `check` để kiểm tra đủ luật) và `work/portTest17.py` (ba port, tên chứa `world` để tắt phim). Trước đó V15 đã chạy trong thế giới thử với máy chủ tích hợp ở cả bốn loader, ghi âm OpenAL riêng và kiểm tra ảnh. Ba port có thêm lượt thử tắt phim. Đã kiểm tra phá block, không dùng thế giới cá nhân. Độ dao động giữa các mốc âm đo được 12–272 ms tùy lượt khi máy chịu tải. MP4 ghép từ WAV có độ lệch đo được 0 ms. Đây là hai phép đo khác nhau.
- Chưa kiểm chứng multiplayer hai máy trên V15, V16 và V17, server chuyên dụng, shader pack ngoài, chất lượng âm qua loa thực hoặc FPS ổn định. Vulkan chưa hỗ trợ. Nếu tiếp tục QA, ưu tiên người xem vào giữa chiêu, chuyển V giữa cảnh, hủy trước nổ, đồng bộ âm khi khựng và tải đào khi nhiều người dùng cùng lúc.
- Chủ dự án thích xem video thực tế, so sánh trước và sau. Không cần gọi subagent review. Dùng QA chạy ẩn khi người dùng đang dùng máy. Nêu rõ những gì đã thử và các giới hạn còn lại.
