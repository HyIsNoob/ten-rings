# Ten Rings V17 · Minecraft 1.20.1 và 26.3

## Cài đặt

Chọn đúng **một** tệp JAR theo phiên bản và trình nạp. Gỡ bản Ten Rings cũ khỏi thư mục mods trước khi cài. Máy chủ và các máy chơi cần cùng bản mod. Không cần God Wand.

| Minecraft | Trình nạp | Java | Phụ thuộc |
|---|---|---|---|
| 1.20.1 | Forge 47.4.10 | 17 | Không |
| 1.20.1 | Fabric Loader 0.19.5 | 17 | Fabric API 0.92.2+1.20.1 |
| 26.3 | NeoForge 26.3.0.99 | 25 | OpenGL |
| 26.3 | Fabric Loader 0.19.5 | 25 | Fabric API 0.165.0+26.3 và OpenGL |

Trên 26.3, chọn OpenGL và khởi động lại nếu trước đó đã chọn Vulkan. Hiệu ứng dùng bộ dựng hình OpenGL riêng. Hãy thử trước khi bật shader pack ngoài.

## Âm thanh

Phần âm thanh V17 dùng 25 mẫu CC0. Tiếng gió đã giảm, thêm tiếng bass, tiếng rền dưới đất và tiếng đất đá vỡ. Sáu nhịp đất vỡ ở giây 16,6 đến 24,6 đi cùng sáu lần đất lún trong game. Sau nhịp hút vào và khoảng lặng ngắn, vụ nổ bắt đầu tại khung 769, tiếng đổ vỡ tan hết sau khoảng 4,6 giây. Bass và kèn do `tools/sfx/mix.py` và `tools/sfx/score.py` tổng hợp. Danh sách mẫu và tác giả nằm trong tools/sfx/CREDITS.md.

Âm thanh chạy theo chiêu khi đổi góc nhìn bằng V. Người xem có âm lượng theo khoảng cách tới tâm. Hủy chiêu sẽ dừng tiếng. Thanh âm lượng người chơi trong game điều khiển cả bốn đoạn. Tham số effectVolume nhận giá trị 0 đến 1, mặc định là 0.74. Tệp cấu hình là config/tenrings-client.toml trên Forge và config/tenrings-client.properties trên ba bản còn lại.

## Chuyển động và ánh sáng

Mười điểm tách theo mười hướng. Mỗi điểm hoàn thành vòng quay đầu trong khoảng 0,56 giây rồi tăng tốc tới 2,93 vòng/giây. Các vành nở sát nhau hơn trên nền trời khi máy lướt sang trái theo cung dài 4,22 block. Nhân vật ở khoảng 23% chiều ngang khung hình.

Từ V16, đội hình giữ nguyên kích thước và khoảng cách giữa các vòng suốt cảnh lật dọc ở giây 11,60 đến 13,67. Các tâm chỉ thu lại gần nhau sau khi máy đã chuyển sang người chơi. Bầu trời, mây, sương và chân trời của từng cảnh được chỉnh lại theo phim tham chiếu.

Mod giữ nhịp xoáy riêng của từng vòng ở 2,93 vòng/giây qua toàn bộ cú lật. Máy chuyển sang người chơi ở giây 13,67. Sau đó vòng hãm dần từ giây 13,73. Điểm sáng dẫn đầu, vệt hơi và các lớp tàn ảnh đều dùng quỹ đạo của chính vòng ở thời điểm tương ứng. Khi các vành chịu lực, chỉ dòng năng lượng chạy quanh lõi.

Từ giây 11, đội hình tăng tốc từ trạng thái đứng yên, quay khoảng 201° trong lúc các vòng dựng dần. Máy giữ toàn cảnh suốt cú lật. Vành ở gần máy quét từ phải qua trái, tiếp tục trượt trên mặt biển rồi dừng hẳn khi hành tinh trên chạm vào ở giây 16,55. Vành vẫn sáng khi chịu lực. Các sợi sáng co giãn giữa hai vành trên rồi tan trong sương. Có 29 nhịp điện, tối đa hai vòng lóe cùng lúc.

Máy giữ toàn cảnh từ khi hai hành tinh bật ra cho đến hết phim. Mười vòng thu nhỏ và bay về nhân vật trên hành tinh dưới. Mỗi hành tinh giữ mười vết lún trong lớp mây tại vùng tiếp xúc. Hình ảnh hòa trực tiếp về góc nhìn Minecraft trong 0,9 giây cuối. Các thông báo thành tựu mới được giữ đến khi phim kết thúc. Máy chủ bắt đầu đào từ khung nổ và tiếp tục nếu còn việc khi phim kết thúc.

## Chơi thử

Lấy **Thập Hoàn** trong tab Chiến đấu ở Creative hoặc dùng lệnh

```mcfunction
/give @s tenrings:ten_rings
```

**Chiêu thật phá địa hình vĩnh viễn.** Nên thử ở bản sao hoặc vùng trống. Không dùng gần công trình cần giữ.

- **Chuột phải vào không trung** để tung chiêu. Tâm đòn nằm cách bạn 110 block theo hướng ngang lúc dùng vật phẩm. Nhìn lên vẫn đánh xuống mặt đất phía trước.
- **V** chuyển qua lại giữa phim và góc chơi tự do, kể cả khi chiêu đang chạy. Chế độ mới giữ nguyên thời điểm hiện tại và được lưu cho lần sau. Tắt phim rồi nhấn **F5** để xem từ sau lưng. Có thể đổi phím trong phần điều khiển.
- **Cúi + chuột phải** để xem thử riêng ở chế độ đang chọn, không phá khối hay gây sát thương. Tắt phim bằng V vẫn giữ nguyên tác dụng của chiêu thật.
- Phần phim dài 34,23 giây ở tốc độ bình thường. Nhấn Esc trong phim để về góc nhìn của mình: nhân vật thôi múa, các vòng vẫn chạy tiếp. Nhấn phím cúi trong phim để hủy, chỉ được trước lúc các vòng bị ép. Ngoài phim, dùng lại vật phẩm sau 9 tick để hủy. Đất bắt đầu vỡ từ lúc các vòng bị ép ở giây 16,6, nên hãy hủy trước mốc này nếu muốn giữ nguyên địa hình. Hủy trước cú nổ ở giây 25,63 thì không gây sát thương, nhưng phần đất đã lún vẫn còn. Khi đã nổ, thoát phim không hoàn tác được gì.
- Chỉ người dùng vật phẩm thấy cảnh phim. Thế giới vẫn chạy và bạn vẫn có thể bị tấn công. Có chớp sáng mạnh lúc nổ. Vật phẩm chưa có công thức chế tạo. Nên thử ở chế độ Fancy, tắt shader pack ngoài.

## Góc chơi tự do và nhiều người chơi

Mỗi máy dựng hình theo thời gian thực. Phần phim có máy quay riêng và sử dụng skin của người tung chiêu. Khi tắt phim, mười vòng hiện ngay trong thế giới tại tâm mà máy chủ đã chọn. Bầu trời và mặt đất tối dần, hành tinh hạ sát vành rồi bật ngược lên. Bóng và quầng sáng là hiệu ứng hình ảnh, không thay đổi giờ, thời tiết hay mức sáng của khối. Đứng ngoài trời và nhìn chếch lên để thấy hết cảnh. Khi hành tinh áp sát, lớp mây hình khối mờ đi rồi trở lại sau vụ nổ. Phần cài đặt mây của trò chơi được giữ nguyên. Khối trước mặt có thể che khuất các vòng.

Người chơi khác trong cùng chiều, cách tâm đòn tối đa 320 block, sẽ thấy hiệu ứng tại chỗ và vẫn tự điều khiển camera. Máy chủ kiểm tra lại phạm vi mỗi giây. Người vừa đến có thể thấy chiêu đang diễn ra. Nếu người tung chiêu xem phim, người xung quanh vẫn xem từ vị trí của họ. Cần cài cùng phiên bản mod trên máy chủ và các máy khách.

Trong cấu hình của máy khách, `cutscene` điều khiển phim của bạn, `nearbyEffects` điều khiển việc nhìn thấy chiêu người khác. Cả hai mặc định bật. Tùy chọn hình ảnh không vô hiệu hóa sát thương hoặc việc phá địa hình.

## Địa hình và sát thương

Máy chủ ấn định tâm hố khi bắt đầu. Lúc nổ, sát thương gốc tối đa 240 điểm, giảm theo khoảng cách, tính cả độ cao. Phạm vi ngang 90 block. Giáp và các quy tắc sát thương của game vẫn áp dụng. Người tung chiêu, đồng minh, người ở chế độ khán giả và người chơi được bảo vệ bởi thiết lập PvP không chịu đòn trực tiếp. Sinh vật trung lập và người chơi khác trong vùng có thể bị trúng đòn. Nhân vật không có quyền xây chỉ xem phim.

Đất vỡ theo tám đợt. Sáu đợt đầu ở giây 16,6 đến 24,6 đi cùng lực ép, mỗi đợt rộng và sâu hơn đợt trước. Cú nổ xé phần còn lại rồi khoét hố tới độ sâu cuối. Mười khe tỏa ra từ một tâm chung, mỗi lần dùng có độ cong, mép lở, bề rộng và chiều dài riêng. Tám khe chính dài tối đa 150 block, hai khe hướng về người tung chiêu dài tối đa 87 block. Tâm sâu 60 block trên nền đặc đủ sâu. Từ 0.18.0, cả vùng bán kính khoảng 90 block sụt thành các mảng so le, tổng cộng khoảng 950 nghìn khối. Luật chơi `tenringsBreakBlocks` (1.20.1) hoặc `tenrings:break_blocks` (26.3) đặt `false` thì chiêu không phá block, vẫn diễn và gây sát thương. Quanh khe có các mảng đất bị bẩy lên tối đa 21 block và một số khối văng ra. Sau cú nổ, bụi và khói xám tan dần tại chỗ. Không có dung nham.

Máy chủ đào từ tâm ra ngoài và có thể ngắt giữa một cột để chia việc qua nhiều tick. Sau mỗi 8 bước, máy chủ kiểm tra thời gian. Mục tiêu tối đa là 16 ms mỗi tick lúc vòng bị ép, 20 ms lúc nổ và 11 ms sau đó. Mod trừ phần đào của chính nó khỏi tick trung bình, rồi chỉ dùng phần còn trống tới 35 ms, ít nhất 0,75 ms. Một nhóm bước tốn nhiều thời gian vẫn có thể vượt mốc. Việc cập nhật ánh sáng, chất lỏng, mạng và dựng hình chunk còn phát sinh tải riêng. Nếu máy chậm, địa hình có thể tiếp tục sụt sau khi kết phim. Việc đào còn lại dừng nếu người dùng chết, thoát, chuyển chiều, mất quyền xây hoặc máy chủ tắt.

Khi phim đang chiếu, Minecraft tạm ngừng vẽ thế giới phía sau. Nếu máy không giữ được khoảng 28 FPS, phim tự hạ bề ngang từ 1920 xuống 1600 rồi 1280 pixel. Lần dùng sau bắt đầu lại từ 1920.

Không rơi vật phẩm từ các khối được chiêu xóa trực tiếp. Đại dương và các góc máy dựng riêng chỉ xuất hiện trong phim.

Chỉ xử lý chunk đã nạp. Mép xa có thể cách người dùng 230 block. Tầm tải thấp sẽ cắt bớt phần cuối khe. Bản mod không ép nạp chunk. Từng cột dừng ở đá nền, khối không thể phá, khối có block entity như rương hoặc điểm bị chặn bởi quyền tương tác và sự kiện phá khối Forge. Dòng nước, sỏi, lửa, khối liền kề và công trình vẫn có thể chịu ảnh hưởng gián tiếp. Địa hình dốc, hang, nước và vùng bảo vệ có thể khiến hình hố không đều. Không có chức năng hoàn tác tự động.

## Kiểm tra địa hình V14

Thử nghiệm bằng Java 17 trên máy chủ tích hợp của Forge 47.4.10, Minecraft 1.20.1. Thế giới thử riêng có nền đá phủ cỏ, rương, đá nền và sinh vật để kiểm tra. Vùng tác động được nạp sẵn bằng lệnh trong bộ thử. Tốc độ xử lý thực tế thay đổi tùy cấu hình, chunk đã tải và các mod khác.

Ở lượt thử V14 với 50.265 khối bị xóa, công việc được chia qua 103 tick. Trung vị thời gian đào là 4,79 ms mỗi tick, cao nhất 31,03 ms. Đây là thời gian của riêng vòng lặp đào trên một máy. Độ sâu 60 block tại tâm, nền đá tự nhiên bên dưới, sát thương, rương, đá nền và chế độ xem thử đã được kiểm tra trong thế giới thử.

V17 đào nhiều hơn. Trên nền cỏ phẳng ở máy phát triển, việc đào chia qua 214 tick, trung bình 8,9 ms và cao nhất 20 ms mỗi tick. So với một lượt tắt đào, khung hình chậm nhất trong đoạn ép tăng từ khoảng 37 lên 45 ms, phim hạ một nấc độ phân giải. Mỗi bên chỉ đo một lượt.

Thời gian dựng hình, mạng và các cập nhật phát sinh có thể làm máy khác chậm hơn. Trên máy bận hoặc ở tầm tải thấp, địa hình có thể chưa hiện đủ lúc trả camera.

Để đo trên máy chủ thử, thêm tham số JVM `-Dtenrings.profile=true`. Mỗi dòng `TR_DIG` ghi lần lượt số tick, ngân sách bước đã cấp, số block thay đổi, số micro giây dành cho vòng lặp đào và thời gian tick trung bình của máy chủ tính bằng ms. Tính năng ghi này mặc định tắt.

## Nhân vật

Trên 1.20.1, mod lấy hình học từ PlayerRenderer. Trên 26.3, mod dùng PlayerModel của Minecraft theo loại tay của skin. Cả hai dùng texture người chơi đang hiển thị. Khi đổi skin, Minecraft cần tải xong texture để hiển thị bản mới. Không đóng gói skin trong JAR. Với kiểu tay thường và tay mảnh, hình học được lấy từ model tương ứng.

Cutscene hiển thị skin và lớp trang phục đang bật. Giáp, áo choàng, vật phẩm cầm tay và lớp phụ do mod khác cung cấp được ẩn trong cảnh. Nhân vật gập khuỷu và gối bằng cách chia lưới ở khớp và giữ liền tọa độ texture. Hai bàn tay nhận ánh sáng động từ các điểm phát năng lượng.

## Nhịp chuyển động

Bản tham chiếu dọc có 948 khung ở 30 fps. Khung 83–202 là đoạn đối thoại và chuyển cảnh. Khung 889 trở đi là bảng tên. Phim của mod dùng 769 khung cho hành động rồi thêm 258 khung cho cảnh kết. Các số dưới đây là khung của phim và đánh số từ 0.

| Khung hình | Chuyển động |
|---|---|
| 0–82 | Toàn cảnh khe giữa hai hành tinh |
| 83–117 | Vung tay, gom năm vòng từ mỗi cánh tay thành một điểm sáng |
| 118–154 | Điểm sáng bay lên, tách thẳng theo 10 hướng cách nhau 36° đến bán kính 90 block |
| 155–215 | Mỗi điểm sáng xoay nhanh tại chỗ, đường kính tăng chậm |
| 216–310 | Máy lướt sang trái khi nhân vật hạ tấn, chuyển hông và đổi tay. Từng vòng tiếp tục mở rộng tại chỗ |
| 311–329 | Nhìn từ trên xuống, mở hai tay để chuyển thế |
| 330–347 | Mốc 11,00 giây. Đội hình bắt đầu quay chậm |
| 348–409 | Máy quay đứng yên, giữ nguyên hướng và tiêu cự. Đội hình tăng tốc. Mười vành lật dần, để lại khói và vệt sáng trên các quỹ đạo vừa đi qua |
| 410–462 | Góc chính diện trên nền tuyết, người chơi vặn vai, gạt tay qua trán, đổi bên rồi đẩy lên. Vành dựng xong, đội hình bắt đầu giảm tốc |
| 463–496 | Cận chân một vành. Các vòng trượt trên mặt nước, kéo bọt và giảm tốc |
| 497–533 | Hành tinh trên chạm vành. Vòng dừng quay, máy rung ngắn, nước bắn lần hai và hai mặt cầu tiếp tục ép chậm |
| 534–670 | Máy quay ngước lên giữa các vòng đang chịu lực, hai hành tinh tiếp tục tiến lại gần nhau và chậm dần |
| 671–697 | Cận cảnh gồng tay |
| 698–768 | Toàn cảnh hai hành tinh dồn sát, vành bị ép dẹt |
| 769–800 | Sóng nổ bung ra, các vòng hồi tròn |
| 801–837 | Vành rời hai mặt cầu và bắt đầu thu nhỏ trong cùng cú máy rộng |
| 838–921 | Các vòng bay về bề mặt hành tinh dưới, vẫn thấy cả hai hành tinh |
| 922–999 | Ánh mặt trời giữa hai hành tinh và dấu lún ở hai mặt cầu |
| 1000–1026 | Khi chơi, hòa trực tiếp về góc nhìn hiện tại của người chơi |

Năm cặp vòng đối diện tạo các điểm tì cân xứng quanh tâm. Sau khi tách, mỗi vòng tự tăng tốc tới 2,93 vòng/giây trên mặt phẳng ngang. Vệt vàng đứt quãng xuất hiện khi từng vòng đã quay đủ nhanh. Năm lớp gió cuộn lên có thời gian lưu và độ trễ riêng. Khi dựng vòng, sáu mẫu vị trí và hướng từ các khung trước tạo vệt sáng bám theo vành. Vị trí tâm không đổi trước giây 11 và độ cao của tâm được giữ nguyên trong cả pha dựng vòng. Đội hình chuyển góc tổng cộng khoảng 231° từ giây 11 đến 16,55. Tốc độ góc tăng tới giây 12,96 và giữ tới giây 14,35, sau đó giảm dần cho đến cú chạm hành tinh trên. Khi đỡ, tâm giữ nguyên tọa độ ngang, hoa văn kim loại dừng quay và ánh sáng tiếp tục chảy dọc vành. Khi vành ngập dần, điểm phát bọt và hơi nước chạy ra phía ngoài theo giao tuyến của vành với mặt nước. Đội hình bị khóa trong lúc chịu lực. Xung sáng chạy qua từng vòng ở các thời điểm khác nhau. Từ lúc cả hai mặt cầu chạm vành, khoảng trống giảm liên tục từ 52,94 xuống 9,22 block với tốc độ khép giảm dần theo thời gian phim. Trục đứng giảm từ 52 xuống 8,22 block trong khi trục ngang giữ nguyên 52 block.

Cảnh kết được thêm sau đoạn tham chiếu. Ở khung 769–770, độ sáng nền giảm mạnh, chỉ còn bóng viền xanh và ánh cam ở tâm. Tiếp đó một mặt sóng làm lệch ảnh khi đi qua. Quầng sáng và vệt lóe ngang bám theo hình chiếu của tâm vụ nổ rồi tắt dần. Vòng đẩy hai hành tinh ra tới khi khe giữa đạt 52,94 block, sau đó hai hành tinh trôi xa nhau tới khoảng 165,36 block trong bản xem thử. Năm cặp vòng khép vào hai tay từ khung 868 đến 888, mỗi nhịp lệch 5 khung, máy tiếp tục lùi ra xa. Đây là chuyển động được biên đạo, các phép tính hình học dùng để giữ tiếp xúc giữa vành và hai mặt cầu.

## Phát triển

Forge 1.20.1 dùng dự án ở thư mục gốc. Hai dự án Gradle trong ports dùng JDK 25 để chạy Gradle. Build ở ports/fabric-1.20.1 cho Fabric 1.20.1 với toolchain Java 17. Build ở ports/mc-26.3 cho Fabric và NeoForge 26.3. Mỗi bản dùng chung Stage, Orbit, Form, Footprint và tài nguyên từ src/main. Giữ nguyên bố cục thư mục khi giải nén. Bốn đoạn âm đã dựng sẵn nên không cần bộ mẫu để build.


Chạy `gradlew.bat build` với JDK 17. Tác vụ `checkOrbit` kiểm tra thời gian hoàn tất vòng quay đầu, liên kết giữa điểm sáng và vành, góc lật ở giây 13, pha tăng và giảm tốc, vị trí ngang của nhân vật trong khung khi camera chạy sang trái, chiều quay, khóa đội hình, vị trí đón vòng trên tay, khoảng cách hai hành tinh và tiếp xúc hình học mỗi nửa khung từ lúc đáp xuống biển cho tới lúc tách ra. JAR nằm trong `build/libs`.

- `Orbit.java` đổi thời gian phát sang 1.410 khung nội bộ qua `playhead`, định nghĩa các mốc, quỹ đạo, hai trục elip và điểm tiếp xúc. Đường cong nén được thiết kế theo thời gian. Phần vành kim loại cũng được tính vào khoảng cách tiếp xúc. Hai bán kính hành tinh là 1.152 và 1.280 block để giảm độ cong nhìn thấy từ khe giữa hai bề mặt.
- `Form.java` định nghĩa chuyển động quanh các khớp. `PlayerCast.java` vẽ model người chơi trong các cảnh có nhân vật theo chuyển động của các khớp vai, tay và chân.
- `ground.frag` dùng chiều sâu Minecraft để vẽ bầu trời có hành tinh áp sát và bóng phủ trên địa hình. `world.frag` ghép quầng sáng. `Stage.java` cùng thư mục `assets/tenrings/shaders` vẽ bề mặt, kim loại, quầng sáng, bụi và vệt chuyển động. Mỗi điểm sáng được lấy mẫu 49 lần dọc quỹ đạo để dựng đuôi xanh lam, xanh ngọc và cam. Kết xuất HDR được giới hạn theo chiều ngang ở 1920 pixel.
- `Footprint.java` tính đường nứt, độ sâu và giới hạn vùng đào theo hướng nhìn. `Collapse.java` chốt mục tiêu, kiểm tra quyền và xử lý hố trên server. Máy khách chỉ gửi tín hiệu đến khung nổ và kết thúc, không gửi tọa độ hoặc lượng sát thương. `RingsClient.java` điều khiển thời gian phim, ẩn tay và giao diện, kết xuất ở AFTER_LEVEL rồi trả lại giao diện khi kết thúc.
- `spindrift.frag` tích phân bụi nước sát máy theo chiều sâu tới bề mặt gần nhất trong 54 bước. Lượt vẽ nền mây diễn ra trước khi vẽ kim loại ở cảnh chịu lực. Vành có lõi trắng liên tục, các luồng năng lượng xoắn quanh lõi và ánh cam từ phía bên phải. `finish.frag` dựng quầng sáng và tia theo vùng sáng HDR. `cosmos.frag` tính khoảng cách cung trên hai mặt cầu để truyền sóng xung kích quanh hành tinh. `ocean.frag` lấy ảnh phản chiếu từ một lượt vẽ các vòng đối xứng qua mặt nước. `spray.vert` dùng lịch sử 64 khung của điểm tì để tính chuyển động giọt bắn và các dải nước. `nova.frag` dựng mặt sóng lan từ tâm giữa hai hành tinh.
- `tools/weather.py` dùng NumPy và SciPy để dựng trường nhiễu 3D tuần hoàn. Shader `atmosphere.frag` lấy mẫu 52 lần theo tia nhìn, giới hạn tới bề mặt gần nhất. `ejecta.vert` và `ejecta.frag` dựng khói, bụi và các tia lửa theo hướng lực ép.
- `tools/materials.py` dùng NumPy, OpenCV và Pillow để tạo lại texture. Dữ liệu đã có sẵn trong dự án.
- `tools/preview.ps1 960 '100,150,444,539,1120'` dựng nhanh các khung nội bộ bằng LWJGL trong cửa sổ ẩn, không có model người chơi. Dùng cache Gradle của JDK 17 trên máy phát triển.

## Xuất video có nhân vật trong Forge

Video xem thử của V16 lấy 1.027 khung hình từ bản lab rồi ghép WAV theo cùng mốc thời gian. V17 có các video nháp cùng cách làm, mang tên Ten-Rings-V17-Draft. Trong game, hình được dựng trực tiếp, không phát video.

Bản JAR thông thường không chứa bộ ghi hình. Để dựng lại bản xem trước, build riêng bằng `gradlew.bat -PtenringsLab build`. Trong profile thử nghiệm Forge 1.20.1 chỉ cài bản có hậu tố `-lab.jar`, thêm tham số JVM `-Dtenrings.lab=D:/ThuMucXuatMoi`, để FFmpeg trong PATH rồi vào thế giới thử. Dùng một thư mục trống, video trùng tên trong đó sẽ bị ghi đè. Có thể thêm `-Dtenrings.stills=true` để chỉ xuất các khung mẫu.

Lớp `tools/capture/dev/tenrings/Lab.java` gọi cùng `Stage` và `PlayerCast` với bản chơi. Dữ liệu được đọc từ framebuffer riêng, không ghi desktop, âm thanh hay HUD. Video có 1.027 khung ở 30 fps. Để quay riêng phần trở về thế giới Minecraft, thêm `-Dtenrings.live=true` cùng tham số thư mục xuất và dùng chiêu thật trong thế giới thử. Đoạn này ghi trực tiếp từ framebuffer trò chơi ở độ phân giải cửa sổ. Cần giữ nguyên kích thước trong khi quay.

Để ghi cả lượt dùng ở góc tự do, thêm `-Dtenrings.captureStart=0` khi quay trực tiếp bằng bản lab.
