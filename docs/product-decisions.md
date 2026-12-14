# Quyết định sản phẩm BB Dolphin

Cập nhật: 20/11/2026, Asia/Bangkok. Đây là yêu cầu sản phẩm đã thống nhất; trạng thái triển khai được ghi riêng.

## 1. Bốn lộ trình và hai khu vực quản lý

| Khu vực | Quyết định |
| --- | --- |
| Trang chủ Cambridge | Lộ trình tiếng Anh; nội dung theo Teacher's Book; cá heo đóng vai gia sư; học và chấm online |
| Cá nhân · Nói | Người học nhập PDF/TXT/ảnh/văn bản; file giữ trên thiết bị; học online/offline; có chấm online và dự phòng offline |
| Reading | Cách học lấy cảm hứng EWA, người dùng sẽ làm rõ thêm; câu chuyện cá nhân lưu local theo kế hoạch |
| Nghe | Bài theo ngôn ngữ học đã chọn; MP3 + ảnh + phụ đề, không cần video; chu trình 5 bước theo giáo án |
| Tiến trình | Dashboard thời lượng, chuỗi học, từ vựng, kết quả và lịch sử từ dữ liệu thật |
| Hồ sơ | Ngôn ngữ giao diện, ngôn ngữ học, thời lượng ngày và lựa chọn giọng đọc |

Tên và thứ tự điểm học Cambridge giữ theo `resources/roadmap.json`; không tự thay 373 mục bằng danh mục của một cuốn PREPARE. Nội dung sách được gắn qua bảng ánh xạ đã biên tập.

Ngày 21/11/2026: theo yêu cầu mới, thanh điều hướng dưới có bốn tab Trang chủ / Luyện tập / Tiến trình / Hồ sơ. Luyện tập gom lối vào Cá nhân · Nói, Reading và Nghe. Roadmap đổi khung/đường và bố cục điểm bài; giữ dữ liệu/tiến độ và khả năng mở bài đang có.

Ngày 21/11/2026: Cambridge là lộ trình tiếng Anh. Các ngôn ngữ khác cần giáo trình và giáo án riêng, dạy theo nhịp gợi mở → làm mẫu → luyện có hỗ trợ → vận dụng → phản hồi như bài tiếng Anh; khi chưa có nội dung đúng ngôn ngữ thì không thay bằng bài tiếng Anh. MP3 có thể dùng để chép lời làm nguồn biên tập, nhưng bản chép không tự trở thành giáo án hay bài giảng AI hoàn chỉnh. Tên người học lưu trong Hồ sơ trên thiết bị là tên riêng, không bị giới hạn bởi nhân vật trong bài mẫu.

Ngày 21/11/2026: người dùng muốn triển khai các level PREPARE có nguồn đã kiểm tra, không ưu tiên riêng A1 trước. Phải ghép đúng Teacher's Book, edition và audio từng level trước khi biên tập bài gốc; không coi tên ZIP là xác nhận nội dung track. Attachment hiện có Teacher's Book cho Level 1, 2, 3, 5, 6; chưa thấy Level 4 Teacher's Book. ZIP audio Level 5 Second Edition có 89 track Student's Book + 12 Workbook; Level 6 Second Edition có 94 Student's Book + 11 Workbook. Audio Level 1–4 đang ở các RAR, trong đó gói Student's Book Level 2 chưa xác minh edition. Các ZIP/RAR và audio nguồn không đưa vào Git/APK; chưa tạo transcript nguyên văn hay ánh xạ track vào bài.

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
- Ngày 21/11/2026 đã nhận thêm danh sách nguồn PREPARE Level 1–6 tại `D:\AUTOELEXVN\OTHER\ENGLISH`. Có sách/audio thuộc nhiều edition; tên file chưa chứng minh đúng nội dung hoặc đủ track. Cần kiểm tra từng nguồn trước khi biên tập; Level 4 chưa thấy Teacher's Book trong danh sách được gửi.
- Level 1 có pilot Unit 1 “All About Me” viết mới `bb-a1-01` chạy bằng nguồn `resources/lessons/a1-welcome-card.json`: 17 bước khởi động, nghe hội thoại, đại từ, this/that, tháng, giới thiệu, nghe-nói và checkpoint; tham khảo Prepare! Level 1 Second Edition nhưng không sao scan hoặc hướng dẫn giáo viên. Demo nhỏ trên thiết bị dùng 23 audio tổng hợp (~0,73 MiB) và TTS; không đóng gói sách/audio nguồn. Các unit khác vẫn là đề cương.
- Pilot có lựa chọn chấm câu cơ bản trên thiết bị hoặc chấm hiểu ý online qua máy chủ đã cấu hình; mặc định không khẳng định AI đã kết nối, và không chấm âm học/phát âm từ văn bản nhận dạng. Giáo trình chung vẫn hướng tới phát online; bài demo không bổ sung chức năng tải cả khóa offline.
- Dịch vụ `AudioTranscriber` hiện chép MP3 do người học tải lên trong luồng Cá nhân · Nói; chưa trích xuất/biên tập audio Teacher's Book thành chuỗi bài giảng. Muốn dùng audio làm nguồn giáo án cần có đúng MP3/edition, transcript được kiểm tra và hoạt động theo Teacher's Book; không tự đưa audio nguồn vào APK.
- Tính năng yêu cầu API online thực phải ghi rõ cấu hình còn thiếu; kết quả test mock không chứng minh đã kết nối dịch vụ thật.
