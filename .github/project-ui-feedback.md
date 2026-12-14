# Project UI/UX Standards & Feedback Log

## 1. Chuẩn giao diện bắt buộc cho project/màn hình hiện tại

- **Thống nhất toàn màn hình:** Phần trên (header, các tab chế độ như Luyện tập / Nói / Bài mẫu, thanh tiến độ) và phần bản đồ bên dưới phải cùng một ngôn ngữ thiết kế (màu sắc, nút bấm, bo góc, khoảng cách), nhìn liền mạch như cùng một app.
- **Typography:** Dùng đồng nhất font `Inter` (hỗ trợ tiếng Việt đầy đủ, rõ ràng, dễ đọc), không trộn lẫn kiểu chữ rời rạc giữa phần trên và phần dưới.
- **Bản đồ lộ trình khám phá:**
    - Phân bố các icon/node so le hoặc uốn lượn tự nhiên dọc cung đường khám phá từng chặng như game phiêu lưu; không xếp thẳng hàng một cột đơn điệu.
    - **Xóa text nhãn nằm dưới từng icon** (như "Đã hoàn thành", "Học tiếp", "Mở bài").
    - Giữ các icon chặng đồng nhất phong cách và tỷ lệ; tuyệt đối không nhét ảnh thu nhỏ/screenshot lạc tông vào giữa node bản đồ.

## 2. Feedback Log (Cập nhật mỗi khi sửa lỗi)

- **[Phần trên vs Bản đồ]:** Không làm phần đầu lạc tông/khác style với phần bản đồ bên dưới; đồng bộ font `Inter`, màu sắc và nút bấm.
- **[Icon lộ trình]:** Xếp so le uốn lượn theo hành trình khám phá; bỏ text dưới icon; đồng bộ style icon, không dùng hình thu nhỏ lạc quẻ.
- **[Nhãn trạng thái node]:** Không thêm "Đã hoàn thành", "Học tiếp", "Mở bài", "Chưa có bài luyện" hoặc lời nhắc cạnh từng node; trạng thái chỉ thể hiện bằng viền/màu/dấu kiểm/khóa/mascot theo dữ liệu thật.
- **[Đọc truyện]:** Dùng bố cục bài đọc cuộn liền mạch: ảnh minh họa trên cùng, câu dịch tiếng Việt đỏ đậm xen câu tiếng Anh, không chia thành card màn hình khác. Thanh thao tác nghe/dừng nằm gần đáy nhưng không che nội dung.
- **[Checkout/sửa nhầm project]:** Tách rõ worktree cô lập và checkout chính. Yêu cầu Reading không được sửa trong roadmap; yêu cầu roadmap không được sửa trong Reading.
