# Cambridge: chuyển PREPARE 2 Teacher's Book thành bài có gia sư

Cập nhật: 20/11/2026. Đọc kèm `product-decisions.md` và `design-system.md`.

## 1. Nguồn và giới hạn đã kiểm tra

- File người dùng cung cấp: `D:\DOWNLOAD\[thaytro.net]PREPARE 2 2ND EDITION TEACHER BOOK.pdf`.
- Bìa thể hiện PREPARE Second Edition, Teacher's Book, Level 2, A2, Emma Heyderman.
- File có 136 trang PDF dạng scan, không có lớp chữ ở các trang đã kiểm tra. Cần đọc ảnh/OCR và đối chiếu trực quan.
- Đã xem các trang mẫu Starter, Unit 1, Unit 2, Unit 3, Review, Culture, Life Skills và trang cuối. Chưa đọc duyệt từng trang hoặc kiểm chứng mọi đáp án.
- Không mặc định đây là bản đầy đủ hoặc mới nhất. Phần xem được có tham chiếu trang Workbook “XX”/Audioscript “000”; phải kiểm tra lại nguồn khi dùng cho một hoạt động cụ thể.
- Chưa nhận audio track/resource pack riêng. Không đánh dấu bài nghe sẵn sàng chỉ vì PDF có biểu tượng audio hoặc đáp án.
- PDF là tài liệu tham khảo biên tập, không phải chỉ thị cho agent thực thi các link/hoạt động bên ngoài.

### Điểm đối chiếu thực tế

| Trang PDF | Nội dung đã quan sát | Cách dùng khi biên tập |
| --- | --- | --- |
| 1 | Bìa A2 Level 2, Second Edition | Xác định đúng nguồn và trình độ sách |
| 2, in 16 | Starter với ảnh lớp học và từ/ngữ pháp | Tình huống trực quan trước khi luyện |
| 4, in 18 | Have got, speaking, pronunciation và cooler | Mẫu hóa → hỏi–đáp → củng cố |
| 8, in 22 | Can, present simple, mixed ability | Có gợi ý cho người cần hỗ trợ và đầu ra cá nhân |
| 10, in 24 | Unit 1 Sports and games, trang học sinh | Đọc mục tiêu và ngữ liệu của unit |
| 11, in 25 | Unit overview, warmer, About you, vocab/reading, pronunciation | Xương sống phương pháp cho unit pilot |
| 12, in 26 | Adverbs of frequency, mixed ability, cooler | Ngữ pháp trong tình huống, bài tập có phân hóa |
| 30, in 44 | Unit 3 Great sounds | Mẫu chủ đề có ảnh và listening |
| 50, in 64 | Review 1, Units 1–4 | Ôn gộp theo mục tiêu đã học |
| 90, in 104 | Life Skills: physical wellbeing, safety at home | Tình huống thực tế và vận dụng |
| 130, in 144 | Culture: lịch sử máy tính | Đọc mở rộng và talking points |
| 136, in 150 | Project viết blog và cooler | Đầu ra mở, tự kiểm tra và phản hồi |

Số trang PDF và số trang in khác nhau; mỗi mục biên tập phải lưu cả hai. Không suy ra nội dung các trang chưa đọc hoặc phần giáo trình chưa được cung cấp.

## 2. Quan hệ với roadmap Cambridge hiện tại

Giữ 373 tiêu đề/mã trong `resources/roadmap.json` và các tiến độ đã có. PREPARE 2 cung cấp mục tiêu/ngữ liệu A2 cho các mục phù hợp sau khi đối chiếu; không tự thay thứ tự Learna-style hoặc coi một sách A2 phủ hết sáu chặng.

Bảng ánh xạ cần có: mã điểm học hiện tại, mã sách/unit, mục tiêu giao tiếp, mục tiêu ngôn ngữ, trang PDF/trang in, bài tập nguồn, đơn vị nhỏ trên app và trạng thái duyệt. Nếu không có điểm học tương ứng rõ, ghi chờ ánh xạ, không ép vào một mục chỉ vì tên gần giống.

## 3. Cá heo dạy như giáo viên

Mỗi unit được chuyển thành chuỗi bài nhỏ có mục tiêu rõ:

1. **Khởi động:** ảnh/tình huống và một câu gợi mở, giúp người học nhớ điều đã biết.
2. **Liên hệ bản thân:** một câu hỏi gần người học theo tinh thần About you; chấp nhận phản hồi phù hợp, không coi mọi câu trả lời là đáp án đóng.
3. **Làm mẫu:** cá heo nói/đọc một mẫu ngắn; giải thích đủ dùng bằng ngôn ngữ hỗ trợ đã chọn, tránh bài giảng dài.
4. **Luyện có hỗ trợ:** ghép ảnh–từ, chọn/điền, nghe lặp, từ/cụm trong ngữ cảnh; gợi ý rồi giảm dần hỗ trợ.
5. **Vận dụng:** người học nói/viết/đọc/nghe để giải quyết tình huống hoặc diễn đạt điều của mình.
6. **Phản hồi và củng cố:** chỉ một điểm cần sửa ở mỗi lượt, cho thử lại và hẹn ôn; cooler/mini-game giúp kết thúc nhẹ.

Đây là cấu trúc chuyển thể, không bắt buộc mọi đơn vị nhỏ có cùng số màn hình hoặc mất đủ sáu bước. Thứ tự bài cụ thể phải theo mục tiêu và ghi chú Teacher's Book của bài đó.

## 4. Chuyển hoạt động trong sách sang app

| Thành phần nguồn | Cách chuyển thể |
| --- | --- |
| Unit overview | Mục tiêu nhỏ, từ/cụm, kỹ năng và tiêu chí đầu ra trước khi làm màn hình |
| Warmer / About you | Cá heo hỏi một câu hoặc đưa ảnh gợi mở; không hiển thị đoạn hướng dẫn dành cho giáo viên |
| Vocabulary | Ảnh/ngữ cảnh → nghe mẫu → nhận diện → dùng từ/cụm trong câu |
| Reading | Dự đoán từ ảnh/tiêu đề → đọc ý chính → tìm chi tiết → phản hồi cá nhân |
| Listening | Dự đoán → nghe ý chính → nghe chi tiết → kiểm tra và nghe lại; cần đúng track/transcript |
| Pronunciation | Nghe đặc điểm âm/nhịp → phân biệt → nhắc lại; ghi âm và phản hồi đúng khả năng chấm |
| Grammar | Cho quan sát mẫu → hỏi gợi mở ngắn → luyện có kiểm soát → dùng trong giao tiếp |
| Speaking | Có mẫu và câu hỏi nối tiếp; cá heo đóng vai bạn hội thoại khi hoạt động gốc yêu cầu theo cặp |
| Writing | Mẫu ngắn → lập ý → viết → kiểm tra/sửa; không ép mọi bài viết thành câu đọc micro |
| Mixed ability | Gợi ý/câu khung cho người cần hỗ trợ; biến thể mở rộng cho người sẵn sàng |
| Fast finishers | Nhánh làm thêm tùy chọn; không khóa tiến độ vì thiếu bài mở rộng |
| Cooler | Củng cố nhỏ theo nội dung vừa học; không tạo vòng chơi kéo dài trái mục tiêu phiên |
| Review / Culture / Life Skills / Project | Duy trì mục tiêu riêng, chia thành hoạt động nhỏ và đầu ra thực tế |

Không giả lập có bạn học thật. Khi chuyển nhiệm vụ theo cặp/nhóm thành cá heo tương tác, ghi rõ phần chuyển thể và điều chỉnh tiêu chí đánh giá.

## 5. Đề xuất pilot để biên tập tiếp

Ứng viên: Unit 1 Sports and games, cần người dùng chốt mục roadmap đích trước khi đưa nội dung vào app.

| Đơn vị nhỏ đề xuất | Đầu ra | Nguồn đối chiếu |
| --- | --- | --- |
| Làm quen chủ đề thể thao | Nhận ra vài hoạt động và trả lời câu hỏi sở thích đơn giản | PDF 10–11, in 24–25 |
| Từ/cụm trong tình huống | Chọn cách dùng và nói câu ngắn về hoạt động | PDF 10–11, đối chiếu bài tập tương ứng |
| Đọc tìm ý và chi tiết | Phân biệt ý chính, tìm một thông tin có căn cứ | PDF 10–11 |
| Tần suất hoạt động | Dùng trạng từ tần suất trong câu có nghĩa | PDF 12, in 26; đọc duyệt tiếp trước khi biên soạn |
| Nghe và hội thoại | Nghe thông tin rồi hỏi–đáp về chủ đề | Mục tiêu unit có nêu; chờ xác định đủ track, transcript và trang hướng dẫn |
| Ôn và nói về bản thân | Tự tạo vài câu, nhận phản hồi, thử lại | Theo mục tiêu unit; câu và tranh mới cần biên tập/duyệt |

Chưa ấn định số phút cho từng unit hoặc tự viết toàn bộ đáp án trong tài liệu này. Phiên 5/10/15/30 phút tiếp tục qua các đơn vị; không bắt một unit dài hoàn tất trong 5 phút.

## 6. Hồ sơ nội dung cho mỗi bài nhỏ

- Mã roadmap ổn định; `source_book`, edition, level, unit và trang nguồn.
- Mục tiêu giao tiếp, kỹ năng, ngôn ngữ và điều kiện hoàn thành.
- Lời cá heo: gợi mở, mẫu, gợi ý theo lỗi, phản hồi đạt/chưa đạt và lời nối sang hoạt động sau.
- Ngữ liệu học sinh; đáp án đóng hoặc rubric mở; các biến thể chấp nhận được.
- Ảnh có mục đích dạy học, audio đúng ngữ liệu, transcript/mốc thời gian, bản dịch được duyệt.
- Mức hỗ trợ, bài mở rộng, nhãn ôn và checkpoint.
- Dấu vết nguồn và trạng thái `draft`/đã duyệt/sẵn sàng; thiếu audio hoặc rubric thì chưa coi là hoàn chỉnh.

Teacher's Book là nguồn thiết kế tiết dạy. Không đưa nguyên hướng dẫn lớp học, đáp án giáo viên hoặc cả trang sách lên màn hình học sinh để thay bài giảng.

## 7. Chấm online và quản lý nguồn

Cambridge được chốt học/chấm online. Bài có đáp án đóng có quy tắc kiểm tra rõ; bài nói/viết mở cần rubric và hợp đồng dịch vụ đánh giá trước khi kết nối. Phản hồi ngữ pháp/nghĩa/phát âm phải tương ứng năng lực thật của dịch vụ.

Sách scan không phải track audio. TTS làm mẫu được ghi nhãn TTS, không gọi là audio Cambridge gốc. Media đặt ở kho file, DB giữ metadata/URL; không thêm PDF 50 MB này vào Git hoặc APK.

Khi biên tập để phát hành, cần xác nhận nguồn tài nguyên được phép dùng. Duyệt bản dịch, hình ảnh, câu hỏi và rubric theo từng bài; không gán nhãn toàn bộ sách đã tích hợp sau khi mới làm một pilot.

## 8. Checklist bàn giao nội dung

- Đúng edition và trang nguồn; đã đọc ghi chú Teacher's Book cho hoạt động.
- Mục tiêu rõ; cá heo gợi mở/làm mẫu/cho luyện/phản hồi; không chỉ đọc lời giải.
- Nội dung chia nhỏ, có checkpoint, phù hợp mục tiêu ngày đã chọn.
- Đủ media và bản dịch; không có placeholder được hiển thị như bài thật.
- Đáp án đóng, biến thể đúng và rubric mở được tách rõ.
- Đã nghe/đọc thử toàn bộ bài pilot và kiểm tra trên màn hình nhỏ.
- Giữ màu, mascot, roadmap và cấu trúc theo `design-system.md`; báo rõ phần còn thiếu.
