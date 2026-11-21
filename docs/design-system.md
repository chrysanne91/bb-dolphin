# Hình ảnh, màu sắc và cấu trúc giao diện

Cập nhật: 21/11/2026. Người dùng yêu cầu làm đẹp khung roadmap/đường đi và rút thanh dưới còn bốn tab, icon/chữ thẳng hàng.

## 1. Nhận diện và ảnh tham khảo

- Sản phẩm là BB Dolphin, mascot cá heo dẫn dắt như giáo viên. Learna AI là tham khảo cho roadmap và luồng sử dụng.
- Không đưa robot, avatar hoặc thương hiệu Learna thành nhận diện BB Dolphin. Màu hồng/tím của bìa PREPARE không tự thay bảng màu app.
- Chủ đề có icon/ảnh liên quan, cá heo xuất hiện nhất quán ở đầu trang, điểm học, hướng dẫn và phản hồi.
- Chưa chốt một phong cách minh họa mới cho toàn bộ bài. Giữ asset và phong cách hiện có; khi cần bộ ảnh mới phải thống nhất phong cách trước.
- Ảnh bài học phải giúp hiểu tình huống/từ vựng. Nhân vật, bối cảnh và chi tiết phải nhất quán giữa các câu thuộc cùng đoạn.
- Không hiển thị cả trang scan Teacher's Book như một bài giảng trên điện thoại. Ghi nguồn riêng, biên tập hoạt động và dùng ảnh phù hợp từng nhiệm vụ.
- Với bài viết mới dựa trên mục tiêu tham khảo: tạo tranh/nhân vật/bố cục tình huống mới; không đổi màu hoặc sửa vài chi tiết của hình trong sách để làm asset riêng. Duyệt kịch bản trước khi tạo ảnh/audio.

## 2. Bảng màu thực tế

| Vai trò | Màu | Nguồn/ghi chú |
| --- | --- | --- |
| Màu chính, hành động tích cực | `#008476` | `Ui.INDIGO` trong Android và `--bb-primary` trên web; tên INDIGO là tên cũ, giá trị thực là xanh teal |
| Header đậm | `#005744` | Roadmap Android, `--bb-dark` và header guided web |
| Nền sáng | `#F3F8F6` | `Ui.BACKGROUND`, `--bb-canvas` |
| Bề mặt card | `#FFFFFF` | Card Android |
| Bề mặt phụ/tab chọn | `#E5F6EF` | Button phụ/tab hiện tại, `--bb-soft` |
| Chữ phụ | `#64748B` | `Ui.MUTED` |
| Viền card | `#C9E6DD` | Card Android |
| Đường roadmap | dải cát sáng trong nước, cong S mềm | `RoadmapTrack.java`; điểm học lệch luân phiên hai bên, đường nối qua tâm từng điểm |
| Điểm học | viền teal/xanh biển, xám khi chưa có bài | Vòng tròn trắng; nhãn trạng thái thật trong thẻ bên cạnh |
| Nền shell web tối | `#122225` | `study-game.css`, `study-shell.css`, `roadmap.css` |

Android sáng và shell web tối đang là hai giao diện thực tế khác nhau. Không tự đổi global CSS để ép đồng nhất khi nhiệm vụ chỉ sửa một màn hình.

Trạng thái hoàn thành có dấu kiểm/nhãn, trạng thái chưa có bài có nhãn rõ. Không dùng màu làm tín hiệu duy nhất. Màu điểm tốt/xấu phải đi kèm lời phản hồi cụ thể.

## 3. Mascot và media hiện có

Các asset chính trong `public/mascot/`:

- `dolphin-path.gif`: đi đường/lộ trình.
- `dolphin-practice.gif`: luyện tập/hướng dẫn.
- `dolphin-result.gif`: kết quả/phản hồi.
- `dolphin-still.png`: ảnh tĩnh và chế độ giảm chuyển động.

Logo native: `mobile/android/app/src/main/res/drawable-nodpi/bb_dolphin_logo.png`.

Ưu tiên tái sử dụng asset đúng vai trò, giữ tỷ lệ ảnh, tránh kéo méo/cắt mất phần quan trọng. Ảnh minh họa cần có mô tả; mascot trang trí không được làm nhiễu trình đọc màn hình. Không dùng video khi MP3 và ảnh đủ để dạy.

## 4. Cấu trúc màn hình

- Trang chủ mở Cambridge. Tiêu đề, chọn chặng, tiến độ và lộ trình cùng nằm trên một nền đại dương liền mạch; không tách thành header/card và bản đồ rời nhau. Header gọn có cá heo và ba lối vào Luyện tập / Nói / Bài mẫu. Luyện tập mở trang chọn Cá nhân · Nói / Reading / Nghe; Nói dẫn thẳng đến Cá nhân · Nói; Bài mẫu mở Chiếc thẻ đầu tiên.
- Theo ảnh tham khảo mới nhất 21/11/2026: dùng nền minh họa đại dương chi tiết (ánh nắng, san hô, sinh vật biển), bỏ nền phẳng và trang trí vector sơ sài. Asset `ocean_map.jpg` tạo bằng imagegen, tối ưu khoảng 250 KiB; không chứa chữ/nút/tiến độ.
- Điểm bài luân phiên lệch trái/phải theo đường S, không hiện nhãn chữ trạng thái bên dưới vì icon và dấu trạng thái đã đủ; điểm đang học có cá heo trong bong bóng sáng. Chỉ dùng icon riêng nền trong suốt (VectorDrawable trong `res/drawable/roadmap_*.xml`), không đặt ảnh badge/huy hiệu hoàn chỉnh lên điểm học. Dấu hoàn thành vẽ riêng theo tiến độ thật; khóa chỉ minh họa bài chưa có nội dung.
- Đường cát dưới nước cong S ra hai bên giữa các điểm, theo ảnh mới thay yêu cầu nét đứt đơn trước đó. Tiến độ lấy dữ liệu thật; không sao số 35% hay streak 7 ngày trong ảnh mẫu.
- Nền neo theo khung nhìn và vẽ lại khi cuộn để không nối lặp mặt nước/đáy biển trên chặng dài; phần ảnh, đường và nút là các lớp riêng. Giữ thứ tự/trạng thái thật, bài chưa có nội dung ghi rõ và không giả khóa do trình độ.
- Thanh điều hướng cố định ở dưới; vùng nội dung cuộn phía trên và chừa system insets.
- Thanh dưới Android có bốn tab: Trang chủ, Luyện tập, Tiến trình, Hồ sơ. Luyện tập mở lựa chọn Cá nhân · Nói / Reading / Nghe; các màn hình này cùng đánh dấu tab Luyện tập. Không bỏ lộ trình hiện có.
- Icon vector nét đồng nhất trong ô 26dp; nhãn một dòng trong ô cao 24dp. Bốn vùng bấm chia đều chiều rộng và cùng baseline; không dùng emoji làm icon điều hướng.
- Bài giảng chia từng nhiệm vụ ngắn: mục tiêu → cá heo gợi mở/làm mẫu → tương tác → phản hồi → tiếp tục/ôn.
- Mỗi thời điểm có một hành động chính rõ; nút nghe, micro, nghe lại và tiếp tục phải có trạng thái đang chạy/khóa/lỗi đúng.
- Dashboard chỉ dùng dữ liệu thật; phần chưa có dữ liệu ghi rõ, không gán số giả để giống ảnh mẫu.

## 5. Thông số và nơi sở hữu

Android hiện dùng sans mặc định, nút cao tối thiểu 48dp, card bo 22dp, padding card 20dp; nội dung trang thường 14–20dp. Lấy giá trị từ component liên quan khi sửa, không tạo thêm bộ spacing gần giống.

| Phần | Nguồn chính |
| --- | --- |
| Native token/component | `mobile/android/app/src/main/java/vn/bbdolphin/offline/Ui.java` |
| Native roadmap | `mobile/android/app/src/main/java/vn/bbdolphin/offline/CurriculumPath.java` |
| Khung/đường và thẻ bài | `mobile/android/app/src/main/java/vn/bbdolphin/offline/RoadmapTrack.java` |
| Điểm bong bóng/icon bài | `mobile/android/app/src/main/java/vn/bbdolphin/offline/LessonBubble.java` |
| Nền minh họa đại dương | `mobile/android/app/src/main/res/drawable-nodpi/ocean_map.jpg` |
| Native tab bar | `mobile/android/app/src/main/java/vn/bbdolphin/offline/AppTabs.java` |
| Icon thanh dưới | `mobile/android/app/src/main/java/vn/bbdolphin/offline/NavigationIcon.java` |
| Web lesson chung | `public/css/study-game.css` |
| Web giáo viên hướng dẫn | `public/css/study-guided.css` |
| Web shell/tab | `public/css/study-shell.css` |
| Web roadmap | `public/css/roadmap.css` |

Mỗi feature có CSS sở hữu chính. Trước khi sửa phải lần đúng loader/template và cascade, không thêm file override hoặc `!important` để ép kết quả. Kiểm tra điện thoại nhỏ, cỡ chữ lớn, desktop và tương tác khi công việc có sửa UI.
