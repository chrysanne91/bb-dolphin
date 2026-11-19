# Backup database trên máy local

- Khi backup/export DB, luôn lưu file SQL tại `bk/database/` trên máy này.
- Dùng `C:\xampp\php\php.exe tools/backup-db.php` khi MySQL local đang chạy.
- Mỗi bản có ngày giờ Asia/Bangkok; không ghi đè hoặc tự xóa backup cũ.
- Trước khi thay đổi dữ liệu/cấu trúc DB, tạo backup local tại thư mục này.
- Không đưa SQL backup, `.env`, mật khẩu hoặc khóa ký lên GitHub.
- Không tự chuyển DB ra dịch vụ bên ngoài hoặc import/khôi phục khi chưa được yêu cầu.
