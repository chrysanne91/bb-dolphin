# Quyết định sản phẩm BB Dolphin

Cập nhật: 20/11/2026, Asia/Bangkok. Đây là yêu cầu sản phẩm đã thống nhất; trạng thái triển khai được ghi riêng.

## 1. Bốn lộ trình và hai khu vực quản lý

| Khu vực | Quyết định |
| --- | --- |
| Trang chủ Cambridge | Roadmap kiểu Learna AI; nội dung Cambridge theo Teacher's Book; cá heo đóng vai giáo viên; học và chấm online |
| Cá nhân · Nói | Người học nhập PDF/TXT/ảnh/văn bản; file giữ trên thiết bị; học online/offline; có chấm online và dự phòng offline |
| Reading | Cách học lấy cảm hứng EWA, người dùng sẽ làm rõ thêm; câu chuyện cá nhân lưu local theo kế hoạch |
| Nghe | Bài giáo trình chung phát online; MP3 + ảnh + phụ đề, không cần video; chu trình 5 bước |
| Tiến trình | Dashboard thời lượng, chuỗi học, từ vựng, kết quả và lịch sử từ dữ liệu thật |
| Hồ sơ | Ngôn ngữ giao diện, ngôn ngữ học, thời lượng ngày và lựa chọn giọng đọc |

Tên và thứ tự điểm học Cambridge giữ theo `resources/roadmap.json`; không tự thay 373 mục bằng danh mục của một cuốn PREPARE. Nội dung sách được gắn qua bảng ánh xạ đã biên tập.

## 2. Thời lượng và hoàn thành

- Các mức 5/10/15/30 phút, mặc định 5 phút. Lựa chọn được lưu cho các ngày sau.
- Cộng dồn thời gian học trong ngày qua các phiên; có thể học nhiều hơn. Chỉ đạt mục tiêu ngày khi đủ mức đã chọn.
- Một câu nói là hoạt động nhỏ trong phiên, không được tính thay cho mục tiêu tối thiểu.
- Hoàn thành bài, hoàn thành chu trình và đạt mục tiêu ngày là các trạng thái riêng.
- Giữ chỗ dừng khi thoát; không ép học cả một unit dài trong một phiên ngắn.

## 3. Online, file và DB

- Giáo trình chung của Cambridge/Nghe hướng tới online. Không bổ sung chế độ tải cả bộ giáo trình để học offline khi chưa có yêu cầu mới.
- Audio/ảnh chung ở kho file hoặc CDN. DB giữ metadata, URL, phụ đề, mốc audio và tiến độ; không nhét MP3/PDF vào DB.
- Phát đoạn đang học; buffer/cache tạm phải có giới hạn. Cache tạm không phải thư viện tải offline và không được tự tích lũy cả khóa học.
- Không nhúng cả bộ ZIP giáo trình vào APK hoặc đẩy media nguồn lên GitHub. Thử bài pilot nhỏ qua server local trước khi mở rộng.
- Tài liệu người học tự nhập giữ trên thiết bị, không tự upload file gốc lên server. Khi dùng chấm online, chỉ gửi dữ liệu cần cho lượt chấm theo cấu hình đã công bố.
- DB vẫn backup local ở `bk/database/`. Kết nối server/provider mới cần đủ hợp đồng API và thông tin môi trường trước khi code.

## 4. Chấm bài và gia sư

- Cá nhân · Nói offline: mức khớp từ từ 70/100, giữ đúng số và phủ định; chỉ là cách đánh giá gần đúng, không gọi là AI hiểu ngữ nghĩa đầy đủ.
- Cá nhân online dùng dịch vụ đã cấu hình; lỗi mạng/dịch vụ có dự phòng local. Kết quả online hợp lệ là chưa đạt phải được giữ, không đổi sang local để làm thành đạt.
- Nghe hiện có ngưỡng khớp từ 80%; không tự áp ngưỡng 70 của Cá nhân sang Nghe hoặc Cambridge.
- Chấm Cambridge theo mục tiêu hoạt động: đáp án đóng, diễn đạt chấp nhận, luyện có hướng dẫn hoặc nói mở. Không dùng một phép khớp từ cho mọi loại hoạt động.
- Giọng gia sư dùng lựa chọn thật có nghe thử và lưu. Giọng TTS, audio thu sẵn và dịch vụ AI online phải được thể hiện đúng khả năng; không tạo danh sách giọng online giả.

## 5. Trạng thái triển khai cần nhớ

- Android đã có các tab/lộ trình, cài đặt, dashboard, nhập tài liệu Cá nhân, bộ chọn giọng và hai bài Nghe mẫu đóng gói để demo.
- Hai bài mẫu đóng gói là trạng thái demo hiện tại; kiến trúc giáo trình Nghe chung được chốt là phát online.
- Roadmap có nhiều mục chưa có bài luyện. Không tuyên bố toàn bộ 373 bài đã được biên soạn/chấm online.
- Chưa nhập bộ Original English, chưa biên soạn PREPARE thành các unit hoàn chỉnh, chưa chọn và kết nối kho media online chung.
- Đã nhận PREPARE Level 1/A1 (bản xuất bản đầu 2015) và PREPARE 2 Second Edition/A2. Chưa có đủ nguồn cho mọi trình độ; không mặc định hai sách cùng edition.
- Level 1 có đề cương nội dung mới và một kịch bản pilot trong `docs/cambridge-prepare1-roadmap.md`; chưa có media/bài chạy thật. Nội dung mới giữ mục tiêu và cách tổ chức thực hành, không chỉ đổi tên trong bài sách.
- Tính năng yêu cầu API online thực phải ghi rõ cấu hình còn thiếu; kết quả test mock không chứng minh đã kết nối dịch vụ thật.
