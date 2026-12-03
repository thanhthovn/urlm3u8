# Bàn giao dự án URL m3u8

Cập nhật ngày 03/12/2026.

## Mở đúng project

| Vị trí trong workspace | Vai trò |
| --- | --- |
| `work/m3u8-android` | Project Android đang phát triển. Mở thư mục này bằng Android Studio để dùng bản có nút **OverThinking**. |
| `urlm3u8-github` | Checkout dùng để cập nhật mã nguồn trên GitHub. Luồng OverThinking mới hiện ở project phát triển bên trên. Khi chuẩn bị phát hành mã, đồng bộ các tệp nguồn đã đổi sang checkout này trước khi commit. [Repo mã nguồn Android](https://github.com/thanhthovn/urlm3u8) |
| `work/iospremium-idkey` | Checkout chứa playlist, danh mục kênh và workflow quét định kỳ. [Repo dữ liệu](https://github.com/thanhthovn/iOSPremium) |

Ứng dụng tên **URL m3u8**, viết bằng Java, package `vn.url24p24.m3u8`. Project dùng Android SDK 35, JDK 17, Android Gradle Plugin 8.7.3 và Gradle Wrapper 8.9. Android tối thiểu là 7.0 (API 24). Chủ dự án tự build APK trong Android Studio. Với APK release, chọn keystore bằng đường dẫn tuyệt đối để Gradle tìm đúng tệp.

Bản Python dùng Streamlink và Playwright là thử nghiệm trước đây trong repo riêng. [Repo Python](https://github.com/thanhthovn/url24p24)

## Luồng OverThinking

1. **OverThinking** tải `TVThanhTho.m3u` trên nhánh `main`, đọc tên kênh, `tvg-id` nếu có và URL hiện tại. Trình quét kiểm tra dữ liệu luồng từng kênh. Kết quả gồm **OK**, **FAILED** và danh sách tên kênh lỗi. App lưu các kênh lỗi vào `balance.json` rồi tự đóng màn hình quét để hiện báo cáo. Nút **Tunning** chỉ khả dụng khi có kênh lỗi. [Playlist đầu vào và đích push](https://github.com/thanhthovn/iOSPremium/blob/main/TVThanhTho.m3u)
2. **Tunning** đọc `balance.json` và tải `idkey.tsv`. Với từng kênh lỗi, app ưu tiên đối chiếu `tvg-id`, sau đó dùng tên kênh nếu cần. Thứ tự nguồn là **`url360` → `urlfpt` → `urlvtv` → `urllocal` → `urlhash`**. App bỏ qua cột trống, thử phát link tìm được và chuyển sang kênh tiếp theo ngay khi có một link đạt. Khi kết thúc, app tự hiện số kênh lỗi, số kênh có link thay thế và danh sách kênh chưa sửa được. Mục **Xem dữ liệu** mở `balance.json`, `idkey.tsv` hoặc `out.json`. [Danh mục kênh](https://github.com/thanhthovn/iOSPremium/blob/main/idkey.tsv)
3. **Thay thế vào file M3U** lưu bản xem trước trên thiết bị và mở toàn bộ playlist để duyệt. App thay URL trên các dòng khớp, giữ nguyên tên kênh, `tvg-id` và metadata gốc. Nút thay thế chỉ khả dụng khi đã tìm được ít nhất một link có thể áp dụng.
4. **Push lên GitHub** mở hộp nhập token hoặc nút **Chọn school.txt**. `school.txt` là tệp trên thiết bị, chứa một dòng token GitHub có quyền **Contents: Read and write** cho repo `thanhthovn/iOSPremium`. Sau khi chọn tệp, app nhớ quyền đọc để điền lại ở những lần sau. App cập nhật `TVThanhTho.m3u` trên `main` sau khi xác nhận và hiện thông báo thành công hoặc lỗi. Nếu playlist trên GitHub đổi kể từ lúc tạo bản xem trước, chạy lại **OverThinking** để làm việc trên phiên bản mới.

### Tệp dữ liệu trên thiết bị

| Tệp | Nội dung |
| --- | --- |
| `balance.json` | Các mục FAILED của lượt kiểm tra hoàn tất, gồm tên, URL hiện tại, `tvg-id` nếu có và thông tin cần cho bước dò. |
| `out.json` | Các mục không đối chiếu được kênh trong `idkey.tsv`. Báo cáo **Tunning** còn liệt kê các kênh đã khớp danh mục nhưng chưa có link thay thế dùng được. |
| `TVThanhTho.m3u` | Bản xem trước được lưu khi bấm **Thay thế vào file M3U**. |
| `forlong-report.json` | Báo cáo đã áp dụng và mã phiên bản playlist nguồn dùng để kiểm tra khi push. Tên tệp được giữ để tương thích với phiên bản trước. |

Tệp trên nằm trong vùng dữ liệu riêng của app. Giữ `school.txt`, token, keystore và `local.properties` trên thiết bị hoặc máy phát triển. Khi chia sẻ log, chỉ dùng thông tin cần chẩn đoán vì URL luồng có thể chứa token phát.

## Danh mục kênh và lịch quét GitHub

- Header của `idkey.tsv` theo thứ tự `name`, `tvg-id`, `url360`, `urlfpt`, `urlvtv`, `urllocal`, `urlhash`. Các cột được phân cách bằng tab. `tvg-id` được lưu bỏ dấu `#`. Danh mục giữ thứ tự dòng hiện có. ID trang nguồn nằm trong URL.
- Workflow **tunning url tv** được cấu hình chạy lúc **23:00 giờ Việt Nam**, có lượt dự phòng **23:35** nếu chưa có lượt tự động thành công trong khung giờ. Chạy tay có thể chọn TV360, VTVgo hoặc cả hai. Tùy chọn **preview** thử ID 1–4 và giữ tệp hiện tại. [Workflow GitHub Actions](https://github.com/thanhthovn/iOSPremium/actions/workflows/update-idkey.yml)
- Lượt đầy đủ quét ID **1–512** để lấy **tên kênh và URL trang kênh**. Kết quả từ TV360 cập nhật `url360` và kết quả từ VTVgo cập nhật `urlvtv`. Script giữ dữ liệu ở `urlfpt`, `urllocal`, `urlhash` và giữ các dòng đã có. Việc tìm URL phát diễn ra trong **Tunning** của app.

## Tính năng ngoài OverThinking

- **m3u Check** kiểm tra một danh sách M3U bất kỳ do người dùng nhập.
- Trình duyệt tích hợp chỉ điền URL mặc định khi khởi động. Người dùng bấm **OK** để mở trang. Nút sau **OK** chuyển giữa chế độ máy tính và điện thoại.
- Danh sách link nằm sát đáy, co theo số dòng và hiển thị tối đa 5 link cùng lúc. Cuộn để xem thêm. Chạm URL để sao chép. Nút **▶** màu tím mở link ở trình duyệt mặc định. Chất lượng video hiện khi xác định được.
- Màn hình kiểm tra M3U dùng foreground service. **Tunning** dùng WebView và dừng khi màn hình chính chuyển sang trạng thái tạm dừng. Khả năng trang web tiếp tục phát khi khóa màn hình phụ thuộc vào thiết bị, WebView và trang nguồn. Nút tên app ở góc trái đóng ứng dụng.

## Điểm vào mã nguồn

| Tệp | Nơi bắt đầu khi sửa |
| --- | --- |
| `MainActivity.java` | Giao diện chính, WebView, báo cáo OverThinking và Tunning, nút thay thế M3U, xem trước và mở hộp nhập token. |
| `M3uCheckActivity.java`, `M3uCheckService.java`, `M3uProbe.java` | Màn hình quét, dịch vụ kiểm tra luồng, đọc danh sách M3U, trả kết quả về màn hình chính sau khi lưu balance. |
| `Tv360Reference.java`, `Tv360ChannelIndex.java` | Đọc `idkey.tsv`, sắp thứ tự nguồn, chuẩn hóa `tvg-id` và đối chiếu tên kênh. |
| `PlaylistMaintenance.java`, `OutReport.java`, `ForLongReport.java` | Tệp báo cáo, chọn dòng cần sửa và ghi bản M3U cục bộ. |
| `GitHubPlaylist.java`, `GitHubTokenFile.java` | Tải dữ liệu, kiểm tra phiên bản trước khi push, chọn và đọc `school.txt`. |
| `scripts/update_idkey.py`, `.github/workflows/update-idkey.yml` | Script và lịch cập nhật danh mục kênh trong repo dữ liệu. |

Mã Java của app nằm trong `work/m3u8-android/src/vn/url24p24/m3u8`. Cấu hình và tài nguyên giao diện nằm ở `build.gradle`, `AndroidManifest.xml` và `res` của cùng project.

## Trạng thái kiểm tra

- Luồng OverThinking đã qua kiểm tra kiểu Java và API với Android SDK 35. Từ thư mục gốc workspace có thể chạy lại lệnh dưới đây. Lệnh phân tích mã nguồn và không tạo APK.

  ```powershell
  $sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platforms/android-35/android.jar'
  java work/AndroidSourceCheck.java work/m3u8-android/src $sdk
  ```

- Lượt thay đổi này chưa được chạy trọn luồng trên thiết bị. Sau khi tự build, cần thử trường hợp toàn bộ kênh OK và trường hợp có kênh lỗi để kiểm tra chuyển báo cáo, thứ tự nguồn dự phòng, giữ tên kênh và bản M3U xem trước.
- Chưa thử push playlist thật bằng phiên bản OverThinking. Mốc kiểm tra tiếp theo là mở hộp token, chọn `school.txt`, xem lại bản M3U và xác nhận push khi sẵn sàng cập nhật playlist trên `main`.
