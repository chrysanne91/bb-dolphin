# Hình ảnh, màu sắc và cấu trúc giao diện

Cập nhật: 20/11/2026. Tài liệu ghi nhận UI đang có và các nguyên tắc phải giữ; chưa phải yêu cầu redesign.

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
| Đường nối roadmap | `#A1CCC2` | `CurriculumPath.PathColumn` |
| Điểm học khả dụng phụ | `#835933` | Màu nâu đang dùng xen kẽ trong roadmap Android |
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

- Trang chủ mở Cambridge. Header có cá heo; Gia sư ở bên trái và Nói ở bên phải. Nói dẫn đến Cá nhân · Nói.
- Roadmap chạy theo thứ tự có đường nối và điểm lệch giữa/phải/giữa/trái trong Android hiện tại. Giữ tiêu đề bài và trạng thái thật; không cho điểm chưa có nội dung trông như đã học được.
- Thanh điều hướng cố định ở dưới; vùng nội dung cuộn phía trên và chừa system insets.
- Android hiện có sáu tab: Trang chủ, Cá nhân, Reading, Nghe, Tiến trình, Hồ sơ. Ảnh Learna bốn tab là tham khảo ban đầu; không tự đổi lại cấu trúc đã triển khai.
- Bài giảng chia từng nhiệm vụ ngắn: mục tiêu → cá heo gợi mở/làm mẫu → tương tác → phản hồi → tiếp tục/ôn.
- Mỗi thời điểm có một hành động chính rõ; nút nghe, micro, nghe lại và tiếp tục phải có trạng thái đang chạy/khóa/lỗi đúng.
- Dashboard chỉ dùng dữ liệu thật; phần chưa có dữ liệu ghi rõ, không gán số giả để giống ảnh mẫu.

## 5. Thông số và nơi sở hữu

Android hiện dùng sans mặc định, nút cao tối thiểu 48dp, card bo 22dp, padding card 20dp; nội dung trang thường 14–20dp. Lấy giá trị từ component liên quan khi sửa, không tạo thêm bộ spacing gần giống.

| Phần | Nguồn chính |
| --- | --- |
| Native token/component | `mobile/android/app/src/main/java/vn/bbdolphin/offline/Ui.java` |
| Native roadmap | `mobile/android/app/src/main/java/vn/bbdolphin/offline/CurriculumPath.java` |
| Native tab bar | `mobile/android/app/src/main/java/vn/bbdolphin/offline/AppTabs.java` |
| Web lesson chung | `public/css/study-game.css` |
| Web giáo viên hướng dẫn | `public/css/study-guided.css` |
| Web shell/tab | `public/css/study-shell.css` |
| Web roadmap | `public/css/roadmap.css` |

Mỗi feature có CSS sở hữu chính. Trước khi sửa phải lần đúng loader/template và cascade, không thêm file override hoặc `!important` để ép kết quả. Kiểm tra điện thoại nhỏ, cỡ chữ lớn, desktop và tương tác khi công việc có sửa UI.
