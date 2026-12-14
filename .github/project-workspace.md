# Project Workspace Guard

## Checkout đang làm việc

Phiên hiện tại dùng worktree cô lập của repository `chrysanne91/bb-dolphin`.

Mọi thay đổi nguồn phải nằm trong thư mục:

`C:\Users\yssb2\.copilot\repos\copilot-worktrees\bb-dolphin\chrysanne91-probable-journey`

Không đọc hoặc ghi checkout chính khi chưa có chỉ dẫn rõ ràng và quyền chuyển checkout.

## Module Android cần xác định trước khi sửa

| Yêu cầu | File trực tiếp chịu trách nhiệm |
| --- | --- |
| Bản đồ lộ trình Cambridge | `mobile/android/app/src/main/java/vn/bbdolphin/offline/CurriculumPath.java` |
| Đường đi, node và huy hiệu roadmap | `mobile/android/app/src/main/java/vn/bbdolphin/offline/RoadmapTrack.java` |
| Đọc câu chuyện | `mobile/android/app/src/main/java/vn/bbdolphin/offline/ReadingActivity.java` |
| Lọc truyện theo ngôn ngữ | `mobile/android/app/src/main/java/vn/bbdolphin/offline/ListeningLesson.java` |
| Thanh điều hướng 4 tab | `mobile/android/app/src/main/java/vn/bbdolphin/offline/AppTabs.java` |

## Quy tắc tránh sửa nhầm

- `ReadingActivity` là phần đọc truyện. Không sửa `RoadmapTrack` cho yêu cầu Reading.
- `CurriculumPath` và `RoadmapTrack` là phần lộ trình Cambridge.
- Khi checkout chính và worktree khác nhau, thay đổi chưa commit trong worktree sẽ không xuất hiện trong Git Changes của checkout chính.
- Chỉ ghi “đã áp dụng” sau khi thay đổi xuất hiện trong checkout/repository mà người dùng đang xem.
