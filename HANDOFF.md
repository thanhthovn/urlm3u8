# Bàn giao dự án URL m3u8

Cập nhật ngày 01/12/2026.

## Tổng quan

URL m3u8 là app Android dùng WebView để phát hiện link playlist HLS (`.m3u8`) từ trang livestream. App cũng kiểm tra từng kênh trong danh sách M3U qua URL.

Mã nguồn Android nằm ở thư mục gốc trên nhánh `main` của repo `thanhthovn/urlm3u8`. Commit `80645c4` đưa mã nguồn app lên GitHub. Commit `2a69cfc` là mốc README trước khi thêm tài liệu bàn giao. [README](README.md)

Android là hướng phát triển hiện tại. Bản Python dùng Streamlink và Playwright là thử nghiệm trước đó, nằm trong repo riêng. [Repo Python `thanhthovn/url24p24`](https://github.com/thanhthovn/url24p24)

## Tính năng đang có

- **Trình duyệt tích hợp.** Dán URL và bấm **OK**. App mở trang mặc định được cấu hình ở `DEFAULT_BROWSER_URL` và khởi động ở chế độ máy tính. Nút cạnh **OK** hiển thị biểu tượng của chế độ sẽ chuyển sang. Nút **Dò kênh** đang ẩn.
- **Danh sách kết quả.** Mỗi dòng hiển thị tên kênh, URL và chất lượng video nếu xác định được. Khung nằm sát đáy, co vừa số dòng và hiển thị tối đa **5 link cùng lúc**. Vuốt trong khung để xem thêm. Dòng đếm link và hàng tiêu đề cột đã được bỏ.
- **Sao chép và mở link.** Chạm URL để sao chép. Nút **▶** tím trên nền trong suốt mở URL bằng trình duyệt mặc định của thiết bị.
- **Kiểm tra M3U.** Bấm **m3u Check**, nhập URL danh sách và bấm **Kiểm tra**. App báo **OK** khi đọc được dữ liệu luồng, hoặc **FAILED** kèm lý do. Chức năng dò dung lượng đã được gỡ.
- **Nhận diện app.** Tên hiển thị là **URL m3u8**. Icon hình mắt xích xuất hiện trên launcher và bên trái tiêu đề trong app.

## Tệp cần biết

| Tệp | Vai trò |
| --- | --- |
| [MainActivity.java](src/vn/url24p24/m3u8/MainActivity.java) | Giao diện chính, WebView, phát hiện link, hiển thị kết quả, sao chép và mở URL |
| [M3uCheckActivity.java](src/vn/url24p24/m3u8/M3uCheckActivity.java) | Màn hình kiểm tra danh sách M3U và hiển thị kết quả theo kênh |
| [M3uProbe.java](src/vn/url24p24/m3u8/M3uProbe.java) | Đọc M3U, kiểm tra dữ liệu luồng và phân tích chất lượng từ playlist HLS |
| [NimoTv.java](src/vn/url24p24/m3u8/NimoTv.java) | Xử lý link Nimo TV |
| [AndroidManifest.xml](AndroidManifest.xml), [res/](res/) | Tên app, icon và tài nguyên giao diện |
| [build.gradle](build.gradle), [Gradle Wrapper](gradle/wrapper/gradle-wrapper.properties) | Cấu hình Android và phiên bản Gradle |

## Build và cập nhật GitHub

- App viết bằng Java, có `applicationId` là `vn.url24p24.m3u8` và hỗ trợ Android 7.0 (API 24) trở lên. Công cụ build của project gồm Android SDK Platform 35, JDK 17, Android Gradle Plugin 8.7.3 và Gradle Wrapper 8.9.
- Chủ dự án tự build APK trong Android Studio. Lệnh build debug và thư mục đầu ra có trong [README](README.md#mở-project-và-build-apk).
- Khi tạo APK release, chọn keystore bằng đường dẫn đầy đủ. Nếu gặp `:validateSigningRelease` báo thiếu keystore trong thư mục Gradle daemon, kiểm tra lại đường dẫn trong hộp thoại ký APK. Giữ keystore, `local.properties` và đầu ra build trên máy.
- Trong workspace phát triển trước đây, `work/m3u8-android` là project đã mở trong Android Studio và `urlm3u8-github` là checkout dùng để push. Nếu vẫn dùng hai thư mục này, đồng bộ các tệp đã sửa trước khi commit. Nếu bắt đầu trên máy mới, có thể mở trực tiếp thư mục vừa clone từ repo.

## Kiểm chứng và việc còn mở

- Các thay đổi giao diện gần đây đã qua kiểm tra mã Java và kiểm tra phép tính chiều cao danh sách. Sau khi build, kiểm tra trên thiết bị với 1, 5 và hơn 5 link, thao tác chạm để sao chép và nút mở trình duyệt.
- Link livestream có thể hết hạn hoặc phụ thuộc vào phiên đăng nhập. Việc giữ đăng nhập sau khi thoát và mở lại app cần được thử trên thiết bị với trang đang sử dụng.
- Bản Python từng lấy được playlist trên PC. Các lần chạy GitHub Actions được báo lại đã nhận HTTP 200 từ trang nhưng hết thời gian chờ playlist. Nguyên nhân còn bỏ ngỏ.
