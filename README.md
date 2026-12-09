# TKB – App thời khóa biểu (Android)

- Xem lịch theo tuần (tuần 1 → 21), mỗi môn một màu riêng
- Giao diện Sáng / Tối / Tự động (nút 🌓)
- Thông báo trước 30 phút mỗi tiết học (nút 🔔 để tắt/bật, gửi thử, mở cài đặt)
- Tiết t bắt đầu lúc (t + 5) giờ, buổi học kết thúc sớm 10 phút

## Cách lấy file APK (không cần cài Android Studio)

1. Tạo repo mới trên GitHub (private cũng được), upload TOÀN BỘ nội dung thư mục này
   (nhớ cả thư mục ẩn `.github`).
2. Vào tab **Actions** → workflow **Build APK** → chờ chạy xong (~3-5 phút).
   (Nếu không tự chạy: chọn **Run workflow**.)
3. Mở lần chạy đó → mục **Artifacts** → tải `TKB-apk` → giải nén ra `app-debug.apk`.
4. Chép APK sang điện thoại, mở lên và cho phép "Cài đặt ứng dụng không rõ nguồn".

## Hoặc build bằng Android Studio

Mở thư mục này bằng Android Studio (Hedgehog trở lên, JDK 17) → Run trên điện thoại / Build APK.

## Để thông báo chạy chắc chắn trên Poco (HyperOS)

- Cho phép Thông báo khi app hỏi.
- Cài đặt → Ứng dụng → Thời khóa biểu → **Tự khởi động: Bật**, **Tiết kiệm pin: Không hạn chế**.
- Khóa app trong màn hình đa nhiệm (kéo xuống / biểu tượng khóa) để HyperOS không dọn mất.

## Chỉnh dữ liệu

Toàn bộ môn học, giờ, phòng, tuần học nằm trong
`app/src/main/java/com/tkb/timetable/Schedule.kt`.
Ngày bắt đầu học kỳ: `FIRST_DAY` (hiện là 11/02/2027).
Tuần được tính theo Thứ 2 → Chủ nhật; các ngày trước `FIRST_DAY` không có lịch.
