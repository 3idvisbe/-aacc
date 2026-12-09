# ID Manager Root Edition (Android 10–13)

Ứng dụng Java/Android tối giản để thử nghiệm chỉnh sửa các mục SSAID hiện có trong tệp SettingsProvider trên thiết bị đã root.

## Chức năng
- Hiển thị Android ID mà chính ID Manager đọc được qua `Settings.Secure.ANDROID_ID`.
- Kiểm tra quyền `su`.
- Quét `/data/system/users/*/settings_ssaid.xml`.
- Nhập ID thủ công (đúng 16 ký tự hexadecimal).
- Sao lưu từng tệp gốc trước khi ghi.
- Gán giá trị nhập vào thuộc tính `value` của các phần tử `setting` có `name` và `value` trong những tệp tìm thấy.
- Khôi phục các bản sao lưu ID Manager gần nhất.
- Ghi nhật ký số tệp và mục được xử lý.

## Cảnh báo quan trọng

Đây là thao tác không chính thức trên dữ liệu riêng của Android SettingsProvider, không phải API Android được hỗ trợ. SSAID trên Android 8+ được quản lý theo phạm vi ứng dụng/người dùng và có liên hệ với khóa ký ứng dụng. Vì vậy, gán cùng một giá trị vào các mục đang tồn tại **không đảm bảo** tất cả ứng dụng sẽ đọc được cùng một Android ID; ứng dụng mới cài, hồ sơ người dùng phụ, bản ROM/OEM tùy biến hoặc cơ chế bảo vệ bổ sung có thể hoạt động khác.

Ứng dụng không tự động khởi động lại thiết bị. Sau khi áp dụng hoặc khôi phục, người dùng cần tự khởi động lại và kiểm tra. Hãy tạo bản sao lưu toàn bộ thiết bị trước khi thử. Không dùng trên thiết bị quan trọng nếu chưa hiểu rủi ro. Nhà phát triển không chịu trách nhiệm cho lỗi hệ thống hoặc mất dữ liệu do thao tác root.

## Build APK bằng GitHub Actions
1. Tải và giải nén mã nguồn.
2. Đưa toàn bộ nội dung thư mục `IDManagerRoot` lên repository GitHub (nhánh `main`).
3. Mở tab **Actions** → **Build ID Manager Root APK** → **Run workflow**.
4. Khi workflow xanh, mở lần chạy đó → mục **Artifacts** → tải `IDManager-Root-debug-apk.zip`.
5. Giải nén để lấy `app-debug.apk`.

## Build bằng Android Studio
- JDK 17
- Android SDK Platform 35 và Build Tools 35.0.0
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- Mở thư mục này trong Android Studio và chạy `assembleDebug`.

APK debug đầu ra: `app/build/outputs/apk/debug/app-debug.apk`.
