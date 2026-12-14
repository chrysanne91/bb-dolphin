# Copilot Instructions (Project Scope)

## 1. Cách hiểu ý & giao tiếp

- Đọc kỹ yêu cầu, bối cảnh sản phẩm và các ảnh đánh dấu trước khi sửa code.
- Khi thiếu thông tin quan trọng làm thay đổi hướng làm, hỏi ngắn gọn 2-3 ý trọng tâm; nếu đã rõ ý thì triển khai thẳng.
- Luôn giữ tính nhất quán tổng thể của sản phẩm, không làm kiểu chắp vá từng đoạn rời rạc.

## 2. Cách tiếp nhận & xử lý feedback

- Khi nhận ảnh có khoanh đỏ hoặc gạch chéo:
    1. Xác nhận chính xác vùng bị khoanh/gạch và lỗi thị giác hoặc bố cục tương ứng.
    2. Sửa dứt điểm đúng lỗi đó, đồng thời kiểm tra sự đồng bộ với phần còn lại của màn hình.
    3. Ghi ngắn gọn lỗi vừa sửa vào mục **Feedback Log** trong `.github/project-ui-feedback.md` để lần sau trong project không lặp lại.

## 3. Tài liệu tham chiếu của project đang làm

- Luôn áp dụng quy chuẩn giao diện và nhật ký lỗi tại `.github/project-ui-feedback.md`.
- Trước khi sửa code, xác nhận đúng project/worktree đang hiển thị. Không so sánh hoặc ghi đè giữa checkout chính và worktree cô lập.
- Các yêu cầu khác nhau phải sửa đúng module sở hữu:
    - Roadmap Cambridge/native Android: `mobile/android/app/src/main/java/vn/bbdolphin/offline/CurriculumPath.java` và `RoadmapTrack.java`.
    - Phần đọc truyện/native Android: `mobile/android/app/src/main/java/vn/bbdolphin/offline/ReadingActivity.java`.
    - Thanh điều hướng chung: `mobile/android/app/src/main/java/vn/bbdolphin/offline/AppTabs.java`.
- Không báo đã sửa UI khi thay đổi chỉ nằm trong worktree/chưa hiển thị ở checkout project người dùng đang xem. Kể rõ checkout/worktree chứa thay đổi.
