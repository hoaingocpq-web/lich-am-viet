# Lịch Âm Việt

Ứng dụng lịch âm cho Android: âm lịch, can chi, giờ hoàng đạo, đếm ngược Tết, ngày lễ tết, tuần trăng, xem ngày tốt theo tuổi, kết nối Google Lịch và Outlook, cùng 6 tiện ích (widget) nền trong suốt cho màn hình chính.

## Tải và cài

1. Vào mục **Releases** của repo này (cột bên phải), mở bản mới nhất.
2. Tải file **LichAmViet.apk** về điện thoại Android (Android 8.0 trở lên).
3. Mở file vừa tải. Nếu máy hỏi, cho phép "Cài ứng dụng không rõ nguồn gốc".

Mỗi lần có thay đổi đẩy lên nhánh `main`, GitHub Actions tự build và tạo bản Release mới. Bản mới cài đè lên bản cũ, không mất dữ liệu.

## Chức năng

**Hôm nay**: lời chào theo giờ, slogan, ngày dương và âm, can chi ngày tháng năm, hoàng đạo hoặc hắc đạo, trực, tiết khí, giờ hoàng đạo, tuổi xung, đánh giá ngày theo tuổi của bạn, đếm ngược Tết theo từng giây.

**Lịch**: lịch tháng có ngày âm dưới mỗi ngày, chấm vàng cho ngày lễ và sự kiện, chấm xanh cho sự kiện Google hoặc Outlook. Vuốt ngang để đổi tháng, chạm một ngày để xem chi tiết.

**Lễ tết**: 43 ngày lễ dương và âm (có ghi chú, đánh dấu ngày nghỉ), mùng 1 và rằm sắp tới, sự kiện riêng của bạn theo ngày dương hoặc âm, lặp hằng năm, hằng tháng hoặc một lần.

**Tiện ích**
- Tuần trăng: hình trăng theo vị trí thật của Mặt Trăng, phần trăm sáng, tuổi trăng, giờ mọc lặn ước tính, thanh kéo và nút chạy qua cả tháng.
- Google · Outlook: hiện sự kiện của các tài khoản Google, Outlook (Microsoft 365, Exchange) đã đăng nhập trên máy; ghi lễ tết âm, mùng 1, rằm, ngày giỗ vào Google hoặc Outlook, có nhắc trước.
- Đổi ngày dương ↔ âm, có tháng nhuận.
- Tuổi & ngày tốt: con giáp, mệnh, chấm điểm 7 ngày tới, tìm ngày tốt cho cưới hỏi, khai trương, xuất hành, động thổ, mua xe nhà (tham khảo).
- Tiện ích màn hình: xem trước và thêm nhanh 6 widget, chỉnh độ mờ nền, màu chữ, màu nền.
- Cài đặt: slogan riêng, giờ nhắc mỗi ngày.

## Mới trong 1.0.3

- Lời chào kèm tên (Tiện ích → Cài đặt → Tên trong lời chào).
- Widget ghi rõ Dương lịch và Âm lịch dd/mm/yyyy, ngày tô đỏ.
- Lịch tháng kiểu vạn niên: nền sáng, chấm xanh ngày hoàng đạo, tên ngày lễ.
- Lịch họp MS Teams, Outlook hiện trong widget và app, có nút Vào họp (cần app Outlook bật Đồng bộ lịch).
- Nguồn ngày lễ: có sẵn trong app hoặc Google Lịch "Ngày lễ ở Việt Nam".
- Thẻ Đồng hồ, thời tiết 4×2: thời tiết theo vị trí (Open-Meteo, miễn phí).
- Hình nền màn hình khóa có lịch: chọn ảnh, app vẽ thẻ ngày, thời tiết, lịch tháng; tự cập nhật mỗi giờ.

## Widget

| Tiện ích | Kích thước |
|---|---|
| Lịch tháng | 4 × 5 |
| Hôm nay | 4 × 2 |
| Đếm ngược (chọn ngày) | 2 × 2 |
| Toàn màn hình | 4 × 6 |
| Đồng hồ, thời tiết | 4 × 2 |
| Tuần trăng | 2 × 2 |
| Slogan | 4 × 1 |

Thêm widget: giữ lâu màn hình chính → Tiện ích (Widget) → Lịch Âm Việt, hoặc trong app vào **Tiện ích → Tiện ích màn hình → Thêm vào màn hình**. Khi thêm sẽ hiện màn hình tùy chỉnh độ trong suốt.

## Ghi chú kỹ thuật

- Viết bằng Java, không dùng thư viện ngoài. Âm lịch tính theo thuật toán thiên văn của Hồ Ngọc Đức, múi giờ UTC+7, chạy hoàn toàn trên máy.
- Bản demo chạy trên trình duyệt: `docs/demo.html`.
- File ký `app/lichamviet.jks` được để sẵn trong repo để bản build nào cũng cài đè được. Nếu muốn giữ riêng khóa ký, tạo khóa mới và đặt mật khẩu qua biến `KEYSTORE_PASSWORD` trong GitHub Secrets.
