# BB Dolphin Offline — Android

App Android native, Android 8 trở lên, chạy độc lập với Laravel/MySQL/máy tính.
Không khai báo quyền Internet. Dữ liệu và file người dùng nằm trong bộ nhớ riêng của app.

## Chức năng

- Đóng sẵn 2 tài liệu, 689 mục luyện, cùng audio mẫu cho nội dung có sẵn.
- Chọn ngày để mở ngay nội dung. Luyện câu, nhớ từ và kiểm tra theo từng mục. Tiến độ từng mục lưu trên máy, ngày hoàn thành đồng bộ vào SQLite.
- Nghe mẫu, chọn tốc độ, thu giọng và nghe lại bản ghi.
- Nhận dạng tiếng Anh bằng Vosk có mô hình đi kèm; điểm là độ khớp từ/thứ tự,
  không phải đánh giá chất lượng phát âm hoặc trình độ ngôn ngữ.
- Tự chọn nguyên file PDF/TXT/ảnh từ điện thoại, hoặc dán văn bản.
- OCR PDF và ảnh bằng ML Kit Latin đóng sẵn; tự đọc từng trang trong tác vụ nền,
  có thông báo tiến độ. Không yêu cầu người dùng tách sách.
- Giữ nghĩa Việt có sẵn trong tài liệu; không gọi dịch vụ dịch. OCR và ghép câu
  có thể sai với bản scan mờ hoặc bố cục phức tạp.
- Nút quốc kỳ lọc tài liệu theo 7 ngôn ngữ. Chọn ngôn ngữ trước khi thêm PDF, ảnh hoặc văn bản.
- App ưu tiên giọng offline đã cài có chất lượng cao nhất cho ngôn ngữ đang học. Các bài tiếng Anh đóng sẵn có audio dự phòng.
- Nhật, Hàn, Trung, Pháp, Đức và Tây Ban Nha dùng nhận dạng trên thiết bị từ Android 12, cần bộ nhận dạng offline tương ứng. Tiếng Anh có sẵn mô hình Vosk.
- Bài ôn theo tuần, tháng và quý lịch, dựa vào ngày đã hoàn thành. Kiểm tra quý tiếng Anh có đề nói tự do và bảng tự đánh giá tham khảo Cambridge.

## Cài APK

Mở `output/apk/BB-Dolphin-Offline-1.2.0.apk` trên điện thoại và cho phép ứng dụng
đang mở file cài APK khi Android hỏi. App chỉ hỏi quyền micro khi bấm luyện nói;
quyền thông báo dùng để theo dõi đọc tài liệu. Có thể thử bằng chế độ máy bay.

## Build local

`./mobile/android/build.ps1` tạo APK release đã ký, chạy unit test và Android Lint.
Bộ JDK/Android SDK/Gradle cài riêng trong `.toolchain/`, không thay đổi website.
Keystore và cấu hình mật khẩu nằm trong `.toolchain/`, được bỏ qua bởi Git;
giữ chúng ở nơi riêng an toàn để ký bản cập nhật, không đưa vào gói chia sẻ.
Không commit hoặc gửi file ký/mật khẩu. Dùng `generate-audio.ps1` để tạo lại audio
các câu trong `app/src/main/assets/lessons.json` trên máy có giọng Microsoft Zira.

## Thư viện

- Android SDK / Gradle: công cụ build.
- Google ML Kit Text Recognition 16.0.1: mô hình Latin kèm app.
- Vosk Android 0.3.75 và mô hình small-en-us-0.15: Apache 2.0.
- JNA 5.18.1: Apache 2.0 / LGPL; dùng theo lựa chọn Apache 2.0.
- Audio mẫu được tổng hợp local từ nội dung bài học bằng Microsoft Zira.

Các bài học gốc do người dùng cung cấp; bản APK này dành cho việc học cá nhân.
