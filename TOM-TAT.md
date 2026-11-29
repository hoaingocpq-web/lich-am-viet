# Tóm tắt dự án Lịch Âm Việt (để chuyển máy)

## Đã làm xong
- Bản demo chạy trên trình duyệt: https://claude.ai/artifact/WrvkHz7jBQv6hdpzFQ7xoa (bản sao: `docs/demo.html`)
- Toàn bộ mã nguồn app Android trong thư mục này (Java, không thư viện ngoài, Android 8.0 trở lên).
- Đã kiểm tra: thuật toán âm lịch cho kết quả đúng; toàn bộ code Java biên dịch được.
- Chưa kiểm tra: build ra file APK (sẽ chạy trên GitHub Actions ở lần đẩy code đầu tiên).

## Chức năng
- 4 tab: Hôm nay, Lịch, Lễ tết, Tiện ích.
- Âm lịch, can chi, hoàng đạo, trực, tiết khí, giờ tốt, chấm ngày theo tuổi.
- Đếm ngược Tết theo giây, 43 ngày lễ, mùng 1 và rằm, sự kiện riêng (dương hoặc âm).
- Tuần trăng (tròn khuyết), đổi ngày dương ↔ âm, tìm ngày tốt.
- Đọc và ghi Google Lịch, Outlook qua tài khoản trên điện thoại.
- 6 widget trong suốt: Lịch tháng 4×5, Hôm nay 4×2, Đếm ngược Tết 2×2, Ngày tế lễ 2×2, Tuần trăng 2×2, Slogan 4×1. Có màn hình tùy chỉnh độ mờ, màu chữ, màu nền.
- Thông báo nhắc mùng 1, rằm, lễ, sự kiện.

## Việc còn lại
1. Tạo repo trống `lich-am-viet` trên GitHub (https://github.com/new, Public, không tích README).
2. Đẩy code lên, chọn một trong hai cách:
   - Cách A (nhờ Claude): cho Claude quyền vào repo tại https://github.com/settings/installations → Claude → Configure → thêm `lich-am-viet`. Mở phiên Claude mới, gửi file zip này và nói: "Đẩy code này lên hoaingocpq-web/lich-am-viet".
   - Cách B (tự làm trên máy tính có git): giải nén, mở terminal trong thư mục `lich-am-viet` rồi chạy:
     git remote add origin https://github.com/hoaingocpq-web/lich-am-viet.git
     git push -u origin main
   - Cách C (không cần git): trên trang repo vừa tạo, bấm "uploading an existing file", kéo thả toàn bộ nội dung thư mục (kể cả thư mục `.github`, `gradle`, `app`) rồi Commit.
3. Đợi khoảng 5 phút, vào tab Actions xem build. Nếu thành công, vào Releases tải `LichAmViet.apk` về điện thoại và cài.
4. Nếu build lỗi: chụp màn hình trang Actions (phần lỗi màu đỏ) gửi Claude để sửa.

## Ghi chú
- File ký `app/lichamviet.jks` (mật khẩu `lichamviet`) để sẵn, giúp bản mới cài đè bản cũ. Repo Public thì người khác cũng thấy khóa này.
- Năm sinh mặc định 1982 (Nhâm Tuất), đổi trong app: Tiện ích → Tuổi & ngày tốt.
