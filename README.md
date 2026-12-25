# URL m3u8

![Biểu tượng URL m3u8](res/mipmap-xhdpi/ic_launcher.png)

Ứng dụng Android tìm link playlist HLS (`.m3u8`) khi mở trang livestream trong trình duyệt tích hợp. App cũng kiểm tra từng kênh trong danh sách M3U qua URL.

## Cách dùng

### Lấy link M3U8

1. Dán URL trang livestream vào thanh địa chỉ, rồi bấm **OK**.
2. Chọn kênh hoặc bấm phát trong trang. Link tìm được hiện phía dưới cùng tên kênh và chất lượng video nếu xác định được.
3. Chạm vào URL để sao chép. Bấm **▶** màu tím để mở URL trong trình duyệt mặc định của thiết bị.

Danh sách hiển thị tối đa 5 dòng. Kéo thanh ngang để thu gọn hoặc mở rộng. Đổi chế độ PC/Mobile trong **Cài đặt → Yêu cầu trang web cho máy tính**.

Một số link livestream có thời hạn hoặc cần phiên đăng nhập của trang nguồn.

### Sửa playlist với URL m3u8 Scan

1. Bấm **ACTION** để quét `TVThanhTho.m3u`. Lần đầu, nhập token GitHub có quyền **Contents: Read and write** cho repo `iOSPremium` hoặc chọn **Nhập school.txt**, rồi bấm **Lưu và START**. Giữ tệp token riêng trên thiết bị.
2. App kiểm tra các kênh rồi tự tìm link thay thế cho kênh lỗi. Nếu có thay đổi, app cập nhật playlist và `undone.json` trong cùng một commit. Nếu không có link mới, app chỉ cập nhật `undone.json`.
3. Bấm **Xem kết quả vừa chạy xong** để xem số kênh lỗi, đã sửa và chưa sửa. Khung M3U chỉ hiện khi có thay thế. **Mở RAW** mở bản trên GitHub, có thể khác bản xem trước nếu push lỗi.
4. Bấm **STOP** để dừng quét và hủy lịch. Yêu cầu cập nhật nhánh đã gửi tới GitHub trước khi dừng vẫn có thể hoàn tất.

### URL m3u8 Scan tự động

App tính giờ từ lúc kết thúc lượt quét. Khi đến hạn, nếu app đang ở phía trước và màn hình sáng, app tự chạy lượt mới. Nếu app ở nền hoặc màn hình khóa, chạm thông báo đúng lượt để chạy tiếp. Thông báo của lượt đã tự chạy chỉ mở app. Mở app từ biểu tượng không tự chạy. Bấm tên app để đóng và hủy lịch.

Lần đầu mở app, Android sẽ hỏi quyền thông báo. Sau khi cấp quyền, app mở thẳng trang cài đặt thông báo của URL m3u8 để kiểm tra mục **URL m3u8 Scan**. Android 12 trở lên có thể hỏi thêm quyền **Alarms & reminders**; nên bật quyền này để thông báo theo đúng mốc giờ khi màn hình khóa. Nếu không bật, Android có thể trì hoãn thông báo do chế độ tiết kiệm pin.

### Cài đặt

- **Chu trình Scan** có các mức 5 phút, 1 giờ, 3 giờ (mặc định), 6 giờ và 12 giờ. Trong lúc quét, app khóa mục đổi thời gian và giao diện. Rời màn hình quét sẽ dừng lượt đang chạy.
- **Giao diện** gồm Xanh quân đội (mặc định) và MacOS sáng.
- **Yêu cầu trang web cho máy tính**, **Trình duyệt** và **Âm thanh Web** điều chỉnh WebView. Trang nguồn vẫn có thể giới hạn thiết bị hỗ trợ.
- **Nhập token GitHub** cho phép thay token. Bấm **Lưu token** để lưu mã hóa trên thiết bị.

Trong bản M3U xem trước, block của kênh đã thay link được tô xanh lá để dễ nhận biết.

### Nguồn GitHub

- `TVThanhTho.m3u` và `undone.json` được đọc/push tại repo [iOSPremium](https://github.com/thanhthovn/iOSPremium). `undone.json` chứa thời gian push gần nhất theo giờ Việt Nam, tên múi giờ `Asia/Ho_Chi_Minh` và `UTC+07:00`, tổng số kênh chưa sửa, cùng hai nhóm `channels-in` (có STT theo `idkey.tsv`) và `channels-out` (ngoài danh mục, không STT).
- `idkey.tsv`, script quét và workflow chạy hằng ngày nằm tại repo [urlm3u8](https://github.com/thanhthovn/urlm3u8). App đọc danh mục từ [idkey.tsv](https://raw.githubusercontent.com/thanhthovn/urlm3u8/main/idkey.tsv), nên cập nhật danh mục không làm thay đổi playlist ở iOSPremium.

Bước **Tunning** dùng danh mục kênh [`idkey.tsv`](idkey.tsv) trong repo này. App ưu tiên `tvg-id`; nếu phải dò theo tên, các nhãn ghép bằng dấu `|` được nhận diện theo từng phần để xử lý bí danh như `On Golf | VTVcab 23` và `VTVcab 23 - Golf Channel` là cùng một kênh. Workflow [**tunning url tv**](.github/workflows/update-idkey.yml) chạy mỗi ngày lúc **13:00 giờ Việt Nam** để cập nhật danh mục từ TV360 và VTVgo. Playlist `TVThanhTho.m3u` vẫn nằm ở [iOSPremium](https://github.com/thanhthovn/iOSPremium).

URL TV360 ở cột `url360` chấp nhận cả dạng số (`/tv/151?ch=151`) và dạng slug (`/tv/an-vien-hd?ch=151`). Khi tiêu đề trang khác bí danh trong danh mục, ví dụ HTV5 hiển thị là An Viên HD, app đối chiếu theo mã `ch` để vẫn bắt đúng playlist và giữ nguyên tên HTV5 trong playlist gốc.

Quy trình đầy đủ và cấu hình nguồn kênh có trong [tài liệu bàn giao](HANDOFF.md).

## Mở project và build APK

Thiết bị chạy Android 7.0 (API 24) trở lên. Để build, dùng Android SDK Platform 35 và JDK 17. Project dùng Android Gradle Plugin 8.7.3 và Gradle Wrapper 8.9. [Bảng tương thích của Android Developers](https://developer.android.com/build/releases/agp-8-7-0-release-notes)

```sh
git clone https://github.com/thanhthovn/urlm3u8.git
```

Trong Android Studio, chọn **File → Open**, mở thư mục `urlm3u8` vừa clone và chờ Gradle Sync hoàn tất.

Để build APK debug, chạy lệnh tương ứng từ thư mục project.

**Windows**

```powershell
.\gradlew.bat assembleDebug
```

**macOS hoặc Linux**

```sh
./gradlew assembleDebug
```

APK debug nằm trong `build/outputs/apk/debug/`. Để tạo APK release, dùng **Build → Generate Signed App Bundle or APK** trong Android Studio và chọn keystore bằng đường dẫn đầy đủ trên máy của bạn. [Hướng dẫn ký ứng dụng Android](https://developer.android.com/studio/publish/app-signing)
