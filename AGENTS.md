# Backup database trên máy local

- Khi backup/export DB, luôn lưu file SQL tại `bk/database/` trên máy này.
- Dùng `C:\xampp\php\php.exe tools/backup-db.php` khi MySQL local đang chạy.
- Mỗi bản có ngày giờ Asia/Bangkok; không ghi đè hoặc tự xóa backup cũ.
- Trước khi thay đổi dữ liệu/cấu trúc DB, tạo backup local tại thư mục này.
- Không đưa SQL backup, `.env`, mật khẩu hoặc khóa ký lên GitHub.
- Không tự chuyển DB ra dịch vụ bên ngoài hoặc import/khôi phục khi chưa được yêu cầu.

# Đọc tài liệu dự án trước khi tiếp tục

- Đọc `docs/README.md`, sau đó `docs/product-decisions.md` và `docs/design-system.md` trước khi sửa luồng học hoặc UI.
- Cambridge: đọc thêm `docs/cambridge-prepare1-roadmap.md`, bài mẫu `docs/lessons/a1-welcome-card.md` và `docs/cambridge-prepare2-roadmap.md`; kiểm tra edition của từng nguồn. Nghe: đọc thêm `docs/listening-curriculum-roadmap.md`.
- Các tài liệu này lưu quyết định đã chốt và trạng thái triển khai; không suy đoán tính năng đã xong chỉ vì có trong kế hoạch.
- Khi người dùng đổi quyết định, backup rồi cập nhật đúng tài liệu sở hữu, bỏ nội dung cũ mâu thuẫn; không tự thay đổi quyết định còn hiệu lực.
- Giáo trình Cambridge/Nghe chung hướng tới online; media ở kho file/CDN, DB giữ metadata/URL. File cá nhân giữ trên thiết bị. Không tự thêm tải offline giáo trình chung.
