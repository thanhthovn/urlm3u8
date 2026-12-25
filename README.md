# URL m3u8

![Biểu tượng URL m3u8](res/mipmap-xhdpi/ic_launcher.png)

Ứng dụng Android tìm link playlist HLS (`.m3u8`) khi mở trang livestream trong trình duyệt tích hợp. App cũng kiểm tra từng kênh trong danh sách M3U qua URL.

## Cách dùng

### Lấy link M3U8

1. Dán URL trang livestream vào thanh địa chỉ, rồi bấm **OK**.
2. Chọn kênh hoặc bấm phát trong trang. Link tìm được hiện phía dưới cùng tên kênh và chất lượng video nếu xác định được.
3. Chạm vào URL để sao chép. Bấm **▶** màu tím để mở URL trong trình duyệt mặc định của thiết bị.

Danh sách hiện tối đa 5 dòng cùng lúc. Vuốt trong danh sách để xem thêm. Bấm biểu tượng cạnh nút **OK** để đổi giữa chế độ máy tính và điện thoại.

Một số link livestream có thời hạn hoặc cần phiên đăng nhập của trang nguồn.

### Sửa playlist với URL m3u8 Scan

1. Màn hình chính có nút ngang **ACTION** ở giữa để kiểm tra `TVThanhTho.m3u`; góc phải trên là nút **Cài đặt** để chọn thời gian, giao diện Web, User-Agent, âm thanh và token.
2. App tự đọc balance, Tunning các kênh lỗi và cập nhật bản M3U. Khi Dò kênh xong, tiến trình hiển thị thời gian thực hiện theo giây.
3. Với playlist `TVThanhTho.m3u`, app dùng token đã lưu để Push đồng thời `TVThanhTho.m3u` và `undone.json` lên GitHub rồi báo kết quả. Nếu không có URL M3U mới, chu trình tự động vẫn cập nhật `undone.json` để danh sách lỗi không bị cũ. Khi cần, có thể mở lại bản M3U hoàn chỉnh từ báo cáo.

### URL m3u8 Scan tự động

Sau khi một lượt quét, Tunning và push hoàn tất, app hẹn giờ cho lượt kế tiếp nhưng không quét nền. Trong **Cài đặt**, mục thứ hai là **Chế độ thông báo: Bật/Tắt** (mặc định **Tắt**). Khi tắt, nếu app vẫn mở trước màn hình và màn hình đang sáng thì hết giờ app tự chạy lượt mới; trạng thái hiển thị **“Đã đặt lịch cho lượt kế tiếp…”**. Khi bật, app gửi thông báo và hiển thị **“Đã đặt thông báo cho lượt kế tiếp…”**, chờ người dùng chạm vào. Khi app ở nền hoặc màn hình khóa, app gửi thông báo; chạm vào thông báo để mở app và bắt đầu lượt kế tiếp. Nếu đổi chế độ trong lúc lịch hoặc lượt quét đang chạy, app sẽ tự STOP, hủy lịch chờ và yêu cầu bấm **ACTION** lại. Mở app từ biểu tượng không tự chạy. Bấm nút tên app để đóng hẳn sẽ hủy lịch đang chờ.

Lần đầu mở app, Android sẽ hỏi quyền thông báo. Sau khi cấp quyền, app mở thẳng trang cài đặt thông báo của URL m3u8 để kiểm tra mục **URL m3u8 Scan**. Android 12 trở lên có thể hỏi thêm quyền **Alarms & reminders**; nên bật quyền này để thông báo theo đúng mốc giờ khi màn hình khóa. Nếu không bật, Android có thể trì hoãn thông báo do chế độ tiết kiệm pin.

Nút **ACTION** nằm giữa tên app và **Cài đặt** trên thanh trên cùng, nền vàng, chữ đỏ và viền xanh lá. Khi lịch bật, ACTION ẩn đi và **STOP** nhỏ màu đỏ nằm cạnh dòng trạng thái để dừng. Nút **Cài đặt** mở các mục **Chu trình Scan: Mỗi 5 phút/Mỗi 1 giờ/Mỗi 3 giờ/Mỗi 6 giờ/Mỗi 12 giờ** (mặc định 3 giờ), **Chế độ thông báo: Bật/Tắt** (đứng thứ hai), **Giao diện: MacOS sáng/Tối**, **Yêu cầu trang web cho máy tính: Bật/Tắt**, **Trình duyệt: Safari macOS/Chrome PC/Firefox PC**, **Âm thanh Web: Bật/Tắt** và **Nhập token GitHub**. Chế độ thông báo **Tắt** nghĩa là app tự chạy khi đang mở và màn hình sáng; **Bật** nghĩa là chờ người dùng chạm thông báo. Chạm nút này sẽ lưu lựa chọn rồi tự đóng bảng Cài đặt. **Giao diện: MacOS sáng** đổi nền app sang nền sáng, bảng trắng, chữ tối và thanh hệ thống sáng; lựa chọn được lưu trên thiết bị và áp dụng sau khi app tải lại. Không đổi giao diện trong lúc chu trình đang chạy. Khi bật yêu cầu trang web cho máy tính, WebView dùng viewport rộng và User-Agent desktop để yêu cầu layout PC tương tự “Request Desktop Website” của Safari; khi tắt, trang dùng giao diện mobile. Nút này tự đóng bảng Cài đặt rồi tải lại trang. Nút âm thanh cũng áp dụng trạng thái rồi tự đóng bảng. User-Agent được lưu trên thiết bị; khi chọn lại, trang Web đang mở sẽ tải lại để nhận diện theo lựa chọn mới. Trạng thái có viền và đồng hồ đếm ngược hiển thị trực tiếp trên màn hình chính, kèm số lượt đã chạy dạng `[N] Lượt tiếp theo...`; mục đổi thời gian bị khóa trong lúc chu trình đang chạy. Kết thúc lượt, nút xem kết quả mở một cửa sổ gồm báo cáo ở trên và bản M3U đã thay thế ở dưới. Token được yêu cầu khi chạy chu trình ACTION tự động hoặc khi người dùng mở mục Nhập token GitHub, rồi được lưu mã hóa trên thiết bị. Mỗi lượt sẽ kiểm tra `TVThanhTho.m3u`, tự Tunning link lỗi và push bản cập nhật lên `iOSPremium`. Khi khóa màn hình sau khi hoàn tất, bộ hẹn giờ vẫn giữ và chỉ hiện thông báo; người dùng phải chạm thông báo để chạy lượt mới. Nếu đang quét mà rời màn hình, lượt đang chạy sẽ STOP an toàn. Bấm tên app để đóng hẳn sẽ hủy lịch đang chờ.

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
