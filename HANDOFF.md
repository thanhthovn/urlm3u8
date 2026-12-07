# Bàn giao dự án URL m3u8

Cập nhật ngày 07/12/2026.

## Project và repo

| Thư mục trong workspace | Dùng để làm gì |
| --- | --- |
| `work/m3u8-android` | Project đang phát triển. Mở thư mục này trong Android Studio để build APK có các thay đổi mới nhất. |
| `urlm3u8-github` | Checkout để commit và push mã Android. Mã hiện tại đã được đồng bộ vào thư mục này và còn thay đổi cục bộ chờ commit. [Repo mã Android](https://github.com/thanhthovn/urlm3u8) |
| `work/iospremium-idkey` | Checkout chứa playlist `TVThanhTho.m3u`. Nút **Push lên GitHub** trong APK cập nhật playlist tại repo này. [Repo dữ liệu](https://github.com/thanhthovn/iOSPremium) |

Từ ngày 07/12/2026, danh mục `idkey.tsv`, script `scripts/update_idkey.py`, `scripts/vtvgo.py` và workflow `.github/workflows/update-idkey.yml` nằm trong repo `urlm3u8`. Chỉ `TVThanhTho.m3u` còn ở `iOSPremium`. APK build trước mốc này vẫn đọc `idkey.tsv` từ `iOSPremium` nên cần build lại.

App viết bằng Java, package `vn.url24p24.m3u8`. Công cụ build gồm JDK 17, Android SDK Platform 35, Android Gradle Plugin 8.7.3 và Gradle Wrapper 8.9. App hỗ trợ từ Android 7.0 (API 24). Chủ dự án tự build APK trong Android Studio. Khi ký bản release, chọn keystore bằng đường dẫn tuyệt đối.

## Kiểm tra và sửa playlist bằng OverThinking

1. Bấm **OverThinking** ở góc trên bên phải. App điền sẵn URL `TVThanhTho.m3u`. Có thể nhập URL playlist khác. Bấm **OK** để bắt đầu kiểm tra hoặc bấm **Nhấn để xem kết quả kiểm tra trước đó** để mở lại báo cáo hoàn tất gần nhất. [Playlist mặc định](https://github.com/thanhthovn/iOSPremium/blob/main/TVThanhTho.m3u)
2. App đọc tên kênh, `tvg-id` nếu có và URL hiện tại, rồi kiểm tra từng luồng. Màn hình quét hiện **✓ OK** màu xanh cho link hoạt động và **FAILED** cho kênh lỗi. Chạm URL để sao chép link đầy đủ. Quét xong, app lưu `balance.json`, tự đóng màn hình quét và mở báo cáo có số liệu ở đầu cùng danh sách kênh lỗi cuộn riêng.
3. Bấm **Tunning** khi có kênh lỗi. App đọc `idkey.tsv`, đối chiếu `tvg-id` trước rồi thử tên kênh nếu cần. Thứ tự nguồn là **`url360` → `urlfpt` → `urlvtv` → `urllocal` → `urlhash`**. Nguồn trống hoặc không cho link phát được sẽ nhường sang nguồn kế tiếp. Kênh có link thay thế hợp lệ sẽ dừng dò và chuyển sang kênh khác. [Danh mục `idkey.tsv`](https://github.com/thanhthovn/urlm3u8/blob/main/idkey.tsv)
4. Báo cáo **Tunning** đánh dấu **✓ xanh** cho kênh có link thay thế và **✕ cam** cho kênh chưa sửa được. **Xem dữ liệu** mở `balance.json`, `idkey.tsv` hoặc `out.json`. Danh sách kết quả cuộn riêng để vẫn thấy số liệu và nút xác nhận.
5. Bấm **Thay thế vào file M3U** để lưu và mở toàn bộ bản xem trước trên thiết bị. App chỉ đổi URL tại các mục đã khớp, giữ tên kênh, `tvg-id` và metadata gốc. Với playlist khác nguồn mặc định, app lưu `playlist-da-cap-nhat.m3u`.

## Push playlist và lưu token

- Bản xem trước của `TVThanhTho.m3u` có nút **Push lên GitHub**. Dùng token có quyền **Contents: Read and write** cho `thanhthovn/iOSPremium`. Có thể nhập tay hoặc chọn `school.txt` chứa một dòng token.
- Khi xác nhận, app lưu token dạng mã hóa AES-GCM bằng khóa trong Android Keystore để tự điền lần sau. Nếu lần xác nhận gần nhất dùng `school.txt`, app ưu tiên đọc lại tệp và dùng token đã lưu khi tệp không đọc được. Token được che trong ô nhập.
- Hộp tiến trình hiện lúc lưu token và cập nhật GitHub. Xong, app tự mở lại toàn bộ bản M3U và hiện kết quả ở phía trên. Bản M3U vẫn xem được khi push lỗi. Nếu bản nguồn trên GitHub đã thay đổi kể từ lúc tạo bản xem trước, app báo xung đột phiên bản. Chạy lại **OverThinking** để lấy bản hiện tại.
- Đích cập nhật là `TVThanhTho.m3u` trên nhánh `main`. Giữ `school.txt`, token, keystore và `local.properties` trên thiết bị hoặc máy phát triển.

### Dữ liệu riêng của app

| Tệp | Nội dung |
| --- | --- |
| `balance.json` | URL nguồn, số kênh OK và các mục FAILED của lượt quét hoàn tất gần nhất. Mục lỗi có tên, link, `tvg-id` nếu có và thông tin cần cho Tunning. |
| `out.json` | Các kênh không tìm thấy mục tương ứng trong `idkey.tsv`. Báo cáo **Tunning** còn liệt kê kênh khớp danh mục nhưng chưa tìm được link phát. |
| `TVThanhTho.m3u`, `playlist-da-cap-nhat.m3u` | Bản M3U đã áp dụng thay thế, tùy playlist đầu vào. |
| `forlong-report.json` | Báo cáo đã áp dụng và mã phiên bản playlist nguồn nếu có đích push. |

## Danh mục kênh và lịch GitHub Actions

- `idkey.tsv` nằm ở gốc repo `urlm3u8`. App tải bản trên nhánh `main` qua raw.githubusercontent.com. Tệp ở gốc project không được đóng gói vào APK.
- Header của `idkey.tsv` là `name`, `tvg-id`, `url360`, `urlfpt`, `urlvtv`, `urllocal`, `urlhash`, phân cách bằng tab. `tvg-id` dùng dạng bỏ dấu `#`. Danh mục giữ thứ tự dòng hiện có. ID trang nguồn nằm trong URL.
- Workflow **tunning url tv** được đặt lúc **23:00 giờ Việt Nam**, có lượt dự phòng **23:35** nếu chưa có lượt tự động thành công trong khung giờ. Khi chạy tay, chọn TV360, VTVgo hoặc cả hai. Tùy chọn **preview** thử ID 1–4 và giữ nguyên tệp. [Workflow](https://github.com/thanhthovn/urlm3u8/actions/workflows/update-idkey.yml)
- Lượt đầy đủ rà ID **1–512** để lấy tên và URL trang kênh. TV360 cập nhật `url360`, VTVgo cập nhật `urlvtv`. Script giữ các dòng hiện có và các cột `urlfpt`, `urllocal`, `urlhash`. App tìm và kiểm tra URL phát trong bước **Tunning**.
- Script đọc `TVThanhTho.m3u` từ `iOSPremium` qua raw URL để lấy gợi ý `tvg-id`, và đọc trước khi quét để báo lỗi sớm nếu không tải được. Chạy thử trên máy: `python scripts/update_idkey.py --source tv360 --first-id 1 --last-id 4 --dry-run`. Thêm `--playlist <đường dẫn hoặc URL>` để dùng playlist khác.

## Trình duyệt tích hợp

- App điền URL mặc định nhưng chỉ mở trang khi người dùng bấm **OK**. Nút cạnh **OK** đổi chế độ máy tính hoặc điện thoại. Chế độ máy tính dùng chuỗi User-Agent theo định dạng Edge trên Windows trong Android WebView. Trang có thể vẫn giới hạn phát theo nền tảng hoặc yêu cầu DRM.
- Danh sách M3U8 sát đáy hiện tối đa 5 link cùng lúc và cuộn khi có thêm kết quả. Chạm URL để chép toàn bộ link, hoặc nhấn giữ rồi chọn **Sao chép URL**. Nút **▶** màu tím mở link bằng trình duyệt mặc định. Chất lượng hiện khi app xác định được.
- M3U8 có token có thể hết hạn. Nếu token có trường `exp`, đổi giá trị Unix này sang giờ Việt Nam để đọc mốc hết hạn. Việc kiểm tra link có phát được dựa trên phản hồi thực tế của máy chủ. Giữ URL có token trong phạm vi cần dùng khi chia sẻ log.
- Lượt kiểm tra M3U chạy bằng foreground service. **Tunning** sử dụng WebView và dừng khi màn hình chính tạm dừng. Việc web tiếp tục phát lúc khóa màn hình phụ thuộc thiết bị và trang. Bấm tên app ở góc trái để đóng ứng dụng.

## Điểm vào mã nguồn

Mã Java nằm ở `work/m3u8-android/src/vn/url24p24/m3u8`. Cấu hình build và giao diện nằm ở `build.gradle`, `AndroidManifest.xml` và `res` của project.

| Tệp | Vai trò |
| --- | --- |
| `MainActivity.java` | Thanh công cụ, WebView, báo cáo OverThinking và Tunning, áp dụng M3U, hộp token, tiến trình và kết quả push. |
| `M3uCheckActivity.java`, `M3uCheckService.java`, `M3uProbe.java` | Màn hình quét, kiểm tra luồng, đọc playlist và trả báo cáo sau khi lưu balance. |
| `LinkClipboard.java` | Sao chép URL đầy đủ và hiện phản hồi. |
| `Tv360Reference.java`, `Tv360ChannelIndex.java` | Đọc danh mục, xác định thứ tự nguồn và đối chiếu `tvg-id` hoặc tên. |
| `PlaylistMaintenance.java`, `OutReport.java`, `ForLongReport.java` | Đọc và ghi dữ liệu cục bộ, tìm dòng cần sửa và tạo bản xem trước. |
| `GitHubPlaylist.java`, `GitHubTokenFile.java`, `GitHubTokenStore.java` | Tải và cập nhật playlist, đọc `school.txt` và lưu token mã hóa. |
| `idkey.tsv`, `scripts/update_idkey.py`, `scripts/vtvgo.py`, `.github/workflows/update-idkey.yml` | Danh mục kênh, script quét TV360/VTVgo và lịch chạy GitHub Actions trong repo này. |

## Kiểm tra và phát hành

- Mã Java hiện tại đã qua kiểm tra kiểu và API với Android SDK 35. Lệnh dưới đây chạy từ gốc workspace và chỉ phân tích mã nguồn.

  ```powershell
  $sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platforms/android-35/android.jar'
  java work/AndroidSourceCheck.java work/m3u8-android/src $sdk
  ```

- Sau khi tự build trong Android Studio, kiểm tra quét playlist toàn kênh OK và playlist có kênh lỗi, mở lại báo cáo sau khi thoát app, sao chép một URL dài rồi đối chiếu khi dán, và kiểm tra nhóm ✓/✕ trong báo cáo **Tunning**.
- Luồng lưu token và push mới đã qua kiểm tra mã, còn cần thử trên thiết bị. Khi thử, xác nhận hộp tiến trình xuất hiện, bản M3U mở lại kèm kết quả và lần sau ô token tự điền. Thử phát cùng một kênh trong chế độ máy tính để xác nhận TV360 có chấp nhận môi trường phát này hay không.
- Khi cập nhật repo mã Android, dùng Terminal trong `urlm3u8-github`. Các lệnh dưới đây stage mã nguồn, tài nguyên, cấu hình build và tài liệu.

  ```powershell
  git status --short
  git add -A -- .gitattributes .github .gitignore AndroidManifest.xml HANDOFF.md README.md assets build.gradle gradle gradlew gradlew.bat idkey.tsv res scripts settings.gradle src
  git commit -m "Update URL m3u8 Android app"
  git push origin main
  ```
