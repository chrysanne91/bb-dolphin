# Đọc nguyên sách PDF trên máy local

Upload PDF ở form hiện tại. Website lưu bản gốc trong `storage/app/pdf-imports/`,
khởi chạy tác vụ nền và mở trang tiến độ. Từng trang được đọc/OCR tự động;
người dùng không phải tách PDF. Sau khi đọc đủ trang, tác vụ tạo tài liệu và
chia 10 mục luyện/ngày trong một transaction. Không gọi OCR.space hoặc dịch API.
Các cặp Anh–Việt được ghép từ nội dung sách; OCR có thể sai chữ nên cần rà soát.

## Cài lại trên máy khác

1. Cài Node.js 22 trở lên, chạy `npm ci --prefix tools/pdf-import --ignore-scripts`.
2. Đặt `LOCAL_OCR_NODE` trong `.env` nếu Node không ở đường dẫn mặc định trong
   `config/documents.php`.
3. Tạo `storage/app/ocr-models/` và tải hai mô hình LSTM chính thức:
   - https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/eng.traineddata
   - https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/vie.traineddata
4. PHP phải được phép chạy tiến trình local. Node khởi chạy tác vụ ẩn,
   độc lập với request HTTP; không cần chạy queue worker riêng.

Mô hình và thư viện chỉ tải lúc cài đặt; nội dung PDF được xử lý trên máy.
Giới hạn upload vẫn theo form và PHP; sách mẫu khoảng 11 MB nằm trong giới hạn.

## Theo dõi và tiếp tục

Tiến độ, trang OCR và log nằm trong thư mục riêng của mỗi tác vụ, ngoài `public`.
Trang tiến độ chỉ đọc được bằng phiên đã upload. Có thể chạy lại tác vụ bị gián đoạn:
`php artisan pdf:import ID_TAC_VU`. Trang đã OCR được dùng lại; tác vụ hoàn thành
không tạo trùng khi chạy lại. Giữ máy và dịch vụ database hoạt động đến khi hoàn tất.
