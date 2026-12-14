# Tài liệu ghi nhớ dự án BB Dolphin

Đây là điểm bắt đầu cho người và agent tiếp tục dự án trên máy khác hoặc trong một chat mới. Tài liệu đi cùng source qua Git; không phụ thuộc lịch sử hội thoại của một tài khoản.

## Thứ tự đọc

1. `AGENTS.md`: quy tắc thao tác và backup DB.
2. [Quyết định sản phẩm](product-decisions.md): các lộ trình, thời lượng, online/offline và dữ liệu.
3. [Hình ảnh và giao diện](design-system.md): nhận diện, màu, mascot, điều hướng và cấu trúc UI.
4. Cambridge: [Level 1/A1](cambridge-prepare1-roadmap.md), [bài mẫu A1 viết mới](lessons/a1-welcome-card.md), và [Level 2/A2](cambridge-prepare2-roadmap.md); kiểm tra đúng edition của từng sách.
5. [Giáo trình Nghe](listening-curriculum-roadmap.md): 39 gói Original English và chu trình Nghe 5 bước.

## Cách cập nhật để không quên

- Khi người dùng chốt thay đổi, sửa đúng tài liệu sở hữu quyết định đó và ghi ngày cập nhật. Loại nội dung cũ mâu thuẫn trong cùng lần sửa.
- Phân biệt rõ: đã chốt, code hiện có, đề xuất và việc còn chờ nguồn/dịch vụ. Viết trong MD không có nghĩa tính năng đã được triển khai.
- Không lưu mật khẩu, token, bản SQL, file sách/audio đầy đủ hoặc dữ liệu người học trong các tài liệu này.
- Sau khi sửa, người dùng Commit và Push các file tài liệu. Máy khác Pull trước khi làm; cloud cần lấy đúng commit mới.
- Codex đọc `AGENTS.md`; `CLAUDE.md` trỏ về cùng nguồn cho Claude Code. Agent vẫn cần đọc các tài liệu liên quan, không giả định mọi MD tự được nạp vào ngữ cảnh.

## Khi mở chat mới

Có thể dùng yêu cầu:

> Đọc AGENTS.md và docs/README.md, rồi đọc tài liệu sản phẩm, thiết kế và lộ trình liên quan. Giữ các quyết định đã chốt, kiểm tra code thực tế trước khi sửa; chưa triển khai phần chỉ mới đề xuất.

Nguồn PDF và audio nằm ngoài Git cần được cấp lại riêng khi tiếp tục biên tập nội dung. Các MD lưu dấu vết nguồn và cách làm, không chứa lại toàn bộ giáo trình.
