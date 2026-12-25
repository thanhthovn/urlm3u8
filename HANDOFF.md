# Bàn giao dự án URL m3u8

Cập nhật ngày 25/12/2026.

## Project và repo

| Thư mục trong workspace | Dùng để làm gì |
| --- | --- |
| `work/m3u8-android` | Project đang phát triển. Mở thư mục này trong Android Studio để build APK có các thay đổi mới nhất. |
| `urlm3u8-github` | Checkout chính để commit/push mã Android, `idkey.tsv`, script và workflow cập nhật danh mục. [Repo `urlm3u8`](https://github.com/thanhthovn/urlm3u8) |
| `work/iospremium-idkey` | Checkout cũ để tham khảo dữ liệu. `TVThanhTho.m3u` và `undone.json` được sử dụng ở repo `iOSPremium`; danh mục và workflow đã chuyển sang `urlm3u8`. [Repo playlist](https://github.com/thanhthovn/iOSPremium) |

Từ ngày 07/12/2026, danh mục `idkey.tsv`, script `scripts/update_idkey.py`, `scripts/vtvgo.py` và workflow `.github/workflows/update-idkey.yml` nằm trong repo `urlm3u8`. `TVThanhTho.m3u` và báo cáo `undone.json` nằm ở `iOSPremium`. APK build trước mốc này vẫn đọc `idkey.tsv` từ `iOSPremium` nên cần build lại.

App viết bằng Java, package `vn.url24p24.m3u8`. Công cụ build gồm JDK 17, Android SDK Platform 35, Android Gradle Plugin 8.7.3 và Gradle Wrapper 8.9. App hỗ trợ từ Android 7.0 (API 24). Chủ dự án tự build APK trong Android Studio. Khi ký bản release, chọn keystore bằng đường dẫn tuyệt đối.

## Giao diện hiện tại

- Màn hình chính không còn bảng **URL m3u8 Scan** riêng. Khu vực URL m3u8 Scan nằm trực tiếp giữa ô URL và WebView.
- Khi chưa chạy lần nào, hai khung trạng thái được ẩn; nút **ACTION** nằm giữa nút tên app và nút **Cài đặt** trên thanh trên cùng, nền vàng, viền xanh lá và chữ đỏ.
- Khi đang chạy hoặc chờ lượt mới, ACTION ẩn đi. STOP có kích thước 76 × 44 dp, chữ đỏ 16 sp, nền vàng và viền xanh lá.
- Góc phải trên chỉ còn nút **Cài đặt**. Menu này gồm **Chu trình Scan: Mỗi 5 phút/Mỗi 1 giờ/Mỗi 3 giờ/Mỗi 6 giờ/Mỗi 12 giờ** (mặc định 3 giờ), **Giao diện: MacOS sáng/Xanh quân đội**, **Yêu cầu trang web cho máy tính: Bật/Tắt**, lựa chọn **Trình duyệt: Safari macOS/Chrome PC/Firefox PC**, **Âm thanh Web: Bật/Tắt** và **Nhập token GitHub**. Khi hết giờ, app gửi thông báo nếu được cấp quyền; nếu app còn mở và màn hình sáng thì đồng thời tự chạy lượt kế tiếp, còn app đã đóng/ở nền thì chạm thông báo để mở và chạy. Chọn **Giao diện: MacOS sáng** sẽ đổi nền app sang nền sáng, bảng trắng, chữ tối; **Xanh quân đội** là giao diện nền tối mặc định. App tải lại để áp dụng. Không đổi giao diện trong lúc chu trình đang chạy.
- Link M3U8 lấy thủ công ở đáy được ẩn trong chu trình và không tự hiện lại sau khi chu trình kết thúc. Người dùng mở báo cáo bằng nút **Xem kết quả vừa chạy xong**.
- Thanh trạng thái phụ dưới WebView đã bỏ; tiến trình chỉ hiển thị trong khung trạng thái URL m3u8 Scan có viền.

## Kiểm tra và sửa playlist bằng URL m3u8 Scan

Bấm **ACTION** để chạy trọn quy trình. Các bước Tunning và thay URL được thực hiện tự động. Chức năng nhập URL trang web và chép link thủ công vẫn hoạt động độc lập. Đã bỏ luồng nhập playlist thủ công cũ và nút dò ẩn. Giữ `M3uCheckActivity` vì thông báo tiến trình của dịch vụ vẫn mở màn hình này.

### URL m3u8 Scan — lịch tự động

- Nút thời gian có các lựa chọn **Mỗi 5 phút**, **Mỗi 1 giờ**, **Mỗi 3 giờ**, **Mỗi 6 giờ** và **Mỗi 12 giờ**; mặc định là **Mỗi 3 giờ**. Chọn xong bấm **ACTION** để bật lịch và chạy ngay lượt đầu. Có thể dừng lịch bằng STOP; màn hình chính có đồng hồ đếm ngược tới lượt kế tiếp.
- Nếu chưa có token, lần đầu bấm **ACTION** hoặc **Nhập token GitHub** sẽ yêu cầu nhập token GitHub có quyền **Contents: Read and write**. Hộp nhập token có nút **Nhập school.txt** để chọn tệp token từ thiết bị, điền vào ô rồi bấm lưu. Nút **Lưu và START/Lưu token** màu vàng chữ đỏ; **Nhập school.txt** và **Hủy** nằm cùng một hàng bên dưới, có khoảng cách riêng với nút lưu. App lưu token mã hóa bằng Android Keystore rồi mới bắt đầu chu trình tự động; các lần sau không hỏi lại.
- Menu **Cài đặt** có mục **Âm thanh Web: Bật/Tắt**. Lựa chọn được lưu trên thiết bị và áp dụng cho các thẻ audio/video trong WebView hiện tại cũng như các trang mở sau đó. Chạm nút này sẽ áp dụng ngay rồi tự đóng bảng Cài đặt.
- Android phát báo thức theo mốc `next_alarm_at`. Receiver kiểm tra lịch đang bật, đúng mốc và đã đến hạn. Nếu app đang hiển thị và màn hình sáng, app nhận lượt ngay. Thông báo khi đó chỉ mở app. Nếu chưa chạy, thông báo mang mốc của lượt đang chờ. Chạm thông báo cũ không được hủy hoặc chạy lịch mới.
- Tiến trình quét và lời nhắc lượt kế tiếp dùng chung một kênh thông báo **URL m3u8 Scan**, nên phần cài đặt Android chỉ còn một mục thông báo cho app. Kênh cũ `m3u_check` được xóa khi app tạo lại kênh mới.
- Lần đầu mở app, ứng dụng tạo kênh này và xin quyền thông báo ngay; nếu người dùng đã cấp hoặc đã chọn trước đó thì không hỏi lặp lại mỗi lần mở. Sau khi bấm **Cho phép**, app mở thẳng trang cài đặt thông báo của URL m3u8 để kiểm tra kênh **URL m3u8 Scan**.
- Bộ hẹn giờ lưu mốc giờ thực tế (`giờ hoàn tất + số phút đã chọn`). Android 12 trở lên có thể hỏi thêm quyền **Alarms & reminders** để dùng `setExactAndAllowWhileIdle`; nếu không cấp, app dùng chế độ cho phép chạy lúc tiết kiệm pin nhưng thông báo có thể trễ. Khi có quyền, app hẹn theo đúng mốc giờ; khi không có quyền, Android có thể dời thông báo.
- STOP hủy lịch và vô hiệu hóa lượt hiện tại. Worker kiểm tra `activeRun` trước khi cập nhật giao diện và gửi yêu cầu GitHub. Lỗi tổng hợp kết thúc lượt, đóng WebView và đặt lại lịch nếu lịch còn bật. Khi STOP sau lúc đã gửi yêu cầu cập nhật nhánh, GitHub vẫn có thể hoàn tất yêu cầu đó.
- Báo cáo gồm ba ô cao 60 dp chia đều chiều ngang. Chỉ hiện M3U khi có thay đổi. Nút **Mở RAW** mở bản trên GitHub. Chỉ cho thử push lại khi có thay đổi và lần push tự động gặp lỗi.
- Nếu khóa màn hình khi đang quét, lượt đang chạy sẽ STOP an toàn; không có quét nền. Nếu đã quét xong và đang đếm giờ, bộ hẹn giờ hệ thống vẫn giữ. Khi màn hình sáng và app đang hiển thị, lượt mới tự chạy đồng thời với thông báo; khi app nền/màn hình khóa hoặc đã đóng, lượt mới chạy sau khi chạm thông báo. Bấm nút tên app để đóng hẳn sẽ hủy lịch và thông báo chờ. Nếu Android trì hoãn tác vụ nền/Doze, thông báo có thể trễ một chút.
- Trong lúc Tunning, mỗi nguồn bắt đầu bằng dòng `Đang dò nguồn … · Đang kiểm tra`; sau đó hiện `Tên kênh : ✓ OK` màu xanh hoặc `Tên kênh : ✕ NO` màu đỏ. Dòng `Có link X/Y nguồn dò` chỉ xuất hiện sau khi toàn bộ nguồn đã hoàn tất.
- Bản M3U sau khi cập nhật hiển thị trong khung có viền; toàn bộ block của kênh đã thay link (tên kênh và URL mới) được tô xanh lá. Danh sách link M3U8 thủ công không tự hiện lại sau chu trình.

### Chuỗi xử lý của một lượt URL m3u8 Scan

1. **Tải playlist**: lấy `TVThanhTho.m3u` từ raw GitHub của `iOSPremium`.
2. **Dò kênh**: đọc tên kênh, `tvg-id` và URL hiện tại; thử phát từng kênh; lưu kênh lỗi vào `balance.json`.
3. **Đọc danh mục**: tải `idkey.tsv` từ raw GitHub của repo `urlm3u8`. Cột `url360` chấp nhận cả URL số (`/tv/151?ch=151`) và URL slug (`/tv/an-vien-hd?ch=151`), nên slug hợp lệ không bị loại khỏi lượt dò.
4. **Đối chiếu**: ưu tiên `tvg-id`, sau đó mới dùng tên kênh đã chuẩn hóa. Tên có nhiều phần ngăn bằng dấu `|` cũng được tách để nhận diện bí danh, ví dụ `On Golf | VTVcab 23` được đối chiếu với mục `VTVcab 23 - Golf Channel`/key `ongolf`. Với TV360, khi tiêu đề trang khác tên bí danh trong `idkey.tsv` (ví dụ HTV5 hiển thị An Viên HD), app ưu tiên mã `ch` trên URL để xác nhận đúng kênh. Không thay đổi tên trong playlist gốc.
5. **Tunning nguồn**: thử `url360`, rồi `urlfpt`, `urlvtv`, `urllocal`, `urlhash`. Nguồn trống hoặc không phát được sẽ chuyển sang nguồn kế tiếp.
6. **Ghi nhận**: mỗi nguồn có kết quả `✓ OK` hoặc `✕ NO`; tổng `Có link X/Y nguồn dò` chỉ ghi sau khi hết lượt dò.
7. **Rewrite**: thay URL cho các kênh có replacement, giữ nguyên metadata M3U.
8. **Push**: chu trình ACTION hoặc nút Push thủ công dùng token để cập nhật `TVThanhTho.m3u` và `undone.json` trên nhánh `main` của `iOSPremium`; nếu không có URL M3U mới, ACTION vẫn cập nhật `undone.json` để xóa danh sách lỗi cũ hoặc ghi các kênh chưa sửa.
9. **Kết thúc**: lưu báo cáo, đóng WebView, ẩn các link thủ công và để nút **Xem kết quả vừa chạy xong** cho người dùng mở khi cần.

### Quy tắc hiển thị trạng thái

- Ở bước **Dò kênh** ban đầu, mỗi kênh được ghi một dòng `Tên kênh : ✓ OK` hoặc `Tên kênh : ✕ NO`; sau khi hết danh sách mới ghi dòng tổng kết `Dò kênh hoàn tất`. Khi cả lượt Scan kết thúc, dòng cuối có dạng `Scan hoàn tất. Thời gian thực hiện Xs. Sửa được Y kênh.`; X tính từ lúc bắt đầu Dò kênh đến khi Tunning, lưu M3U và cập nhật GitHub xong.
- `Đang dò nguồn N/T · Tên kênh · Đang kiểm tra`: đang mở/kiểm tra nguồn hiện tại.
- `Tên kênh : ✓ OK`: nguồn vừa kiểm tra có link phát được; màu xanh.
- `Tên kênh : ✕ NO`: nguồn vừa kiểm tra không dùng được; màu đỏ.
- Nếu một nguồn trả về nhiều link phát được, app chọn link có độ phân giải cao nhất trong các ứng viên đã kiểm tra (tối đa 3); nếu không đọc được chất lượng thì giữ link phát được xuất hiện trước.
- `Có link X/Y nguồn dò`: tổng số replacement tìm được trên tổng nguồn sau khi lượt Tunning kết thúc.
- Nhật ký trong bộ nhớ giữ tối đa 600 dòng và được xóa ở đầu lượt tiếp theo.

## Push playlist và lưu token

- `GitHubPlaylist.publish` đọc HEAD và cây thư mục gốc của `main`, kiểm tra phiên bản playlist rồi tạo một cây và một commit chứa các tệp thay đổi. Chỉ lần PATCH cuối cùng mới cập nhật nhánh, với `force=false`. Nếu nhánh đã tiến lên, quét lại. Không tự ghi đè. Nếu mất kết nối khi gửi PATCH, kiểm tra commit trên GitHub trước khi thử lại.
- Token chỉ cần quyền **Contents: Read and write** cho repo `thanhthovn/iOSPremium`. Không đưa token hoặc `school.txt` lên Git.
- `undone.json` ghi `last_push_at` ở đầu, theo định dạng `dd/MM/yyyy · HH:mm:ss`, kèm `timezone: Asia/Ho_Chi_Minh (UTC+07:00)` và `undone_count` là tổng số kênh chưa sửa. `channels-in` nằm trên, gồm kênh có trong `idkey.tsv` với đúng STT; `channels-out` nằm dưới, gồm kênh ngoài `idkey.tsv` và không đánh STT.
- Khi xác nhận, app lưu token dạng mã hóa AES-GCM bằng khóa trong Android Keystore để tự điền lần sau. Trong hộp Push hoặc hộp token URL m3u8 Scan, nút **Nhập school.txt/Chọn school.txt** mở trình chọn tệp; token được đọc rồi điền vào ô để người dùng xác nhận. Nếu lần xác nhận gần nhất dùng `school.txt`, app ưu tiên đọc lại tệp và dùng token đã lưu khi tệp không đọc được. Token được che trong ô nhập.
- Hộp tiến trình hiện lúc lưu token và cập nhật GitHub. Xong, app tự mở lại toàn bộ bản M3U và hiện kết quả ở phía trên. Bản M3U vẫn xem được khi push lỗi. Nếu bản nguồn trên GitHub đã thay đổi kể từ lúc tạo bản xem trước, app báo xung đột phiên bản. Chạy lại **Dò kênh** để lấy bản hiện tại.
- Đích cập nhật là `TVThanhTho.m3u` và `undone.json` trên nhánh `main`. Giữ `school.txt`, token, keystore và `local.properties` trên thiết bị hoặc máy phát triển.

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
- Workflow **tunning url tv** chạy mỗi ngày lúc **13:00 giờ Việt Nam (Asia/Ho_Chi_Minh)**. Khi chạy tay, chọn TV360, VTVgo hoặc cả hai. Tùy chọn **preview** thử ID 1–4 và giữ nguyên tệp. [Workflow](https://github.com/thanhthovn/urlm3u8/actions/workflows/update-idkey.yml)
- Lượt đầy đủ rà ID **1–512** để lấy tên và URL trang kênh. TV360 cập nhật `url360`, VTVgo cập nhật `urlvtv`. Script giữ các dòng hiện có và các cột `urlfpt`, `urllocal`, `urlhash`. App tìm và kiểm tra URL phát trong bước **Tunning**.
- Script đọc `TVThanhTho.m3u` từ `iOSPremium` qua raw URL để lấy gợi ý `tvg-id`, và đọc trước khi quét để báo lỗi sớm nếu không tải được. Chạy thử trên máy: `python scripts/update_idkey.py --source tv360 --first-id 1 --last-id 4 --dry-run`. Thêm `--playlist <đường dẫn hoặc URL>` để dùng playlist khác.

## Trình duyệt tích hợp

- App điền URL mặc định nhưng chỉ mở trang khi người dùng bấm **OK**. Mục **Yêu cầu trang web cho máy tính** trong menu **Cài đặt** bật/tắt layout desktop tương tự “Request Desktop Website” của Safari; khi bật sẽ dùng viewport rộng và User-Agent desktop đã chọn. Trang có thể vẫn nhận ra Android WebView, giới hạn phát theo nền tảng hoặc yêu cầu DRM.
- Danh sách M3U8 sát đáy hiện tối đa 5 link cùng lúc và cuộn khi có thêm kết quả. Thanh gạch ngang ở mép trên danh sách có thể kéo lên/xuống để mở rộng hoặc thu gọn bảng; kéo xuống hết mức hoặc chạm thanh khi đang thu gọn sẽ chỉ còn thanh gạch, không hiện dòng link. Chạm URL để chép toàn bộ link, hoặc nhấn giữ rồi chọn **Sao chép URL**. Nút **▶** màu tím mở link bằng trình duyệt mặc định. Chất lượng hiện khi app xác định được.
- M3U8 có token có thể hết hạn. Nếu token có trường `exp`, đổi giá trị Unix này sang giờ Việt Nam để đọc mốc hết hạn. Việc kiểm tra link có phát được dựa trên phản hồi thực tế của máy chủ. Giữ URL có token trong phạm vi cần dùng khi chia sẻ log.
- Lượt kiểm tra M3U chạy bằng foreground service. **Tunning** sử dụng WebView và dừng khi màn hình chính tạm dừng. Việc web tiếp tục phát lúc khóa màn hình phụ thuộc thiết bị và trang. Bấm tên app ở góc trái để đóng ứng dụng. Danh sách kết quả thủ công tối đa 5 dòng và bị ẩn trong/sau chu trình URL m3u8 Scan cho đến khi người dùng lấy link thủ công mới.

## Điểm vào mã nguồn

Mã Java nằm ở `work/m3u8-android/src/vn/url24p24/m3u8`. Cấu hình build và giao diện nằm ở `build.gradle`, `AndroidManifest.xml` và `res` của project.

| Tệp | Vai trò |
| --- | --- |
| `MainActivity.java` | Thanh công cụ, WebView, báo cáo Dò kênh và Tunning, áp dụng M3U, hộp token, tiến trình và kết quả push. |
| `BabySharkAlarmReceiver.java` | Kiểm tra mốc báo thức, chuyển lượt cho MainActivity khi có thể và gửi thông báo nếu được phép. |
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

- Kiểm thử thiết bị sau khi build: STOP khi đang tải danh mục, tổng hợp hoặc chờ, bấm ACTION lại và kiểm tra lượt cũ không ghi đè. Thử cả màn hình sáng lẫn khóa và chạm thông báo cũ. Kiểm tra báo cáo với 0 và nhiều kênh sửa được.
- Kiểm thử GitHub trên môi trường thử nghiệm có quyền ghi: một commit cho hai tệp, chỉ undone khi không có thay đổi và từ chối nếu nhánh đã thay đổi. Kiểm tra ngoại tuyến không xác nhận quyền token hay kết nối thực tế.
- Khi cập nhật repo mã Android, dùng Terminal trong `urlm3u8-github`. Các lệnh dưới đây stage mã nguồn, tài nguyên, cấu hình build và tài liệu.

  ```powershell
  git status --short
  git add -A -- .gitattributes .github .gitignore AndroidManifest.xml HANDOFF.md README.md assets build.gradle gradle gradlew gradlew.bat idkey.tsv res scripts settings.gradle src
  git commit -m "Update URL m3u8 Android app"
  git pull --rebase origin main
  git push origin main
  ```

- Nếu `git pull --rebase` báo file đang conflict, chạy `git status`, mở từng file có dấu conflict để chọn nội dung đúng, sau đó:

  ```powershell
  git add <file-da-giai-quyet>
  git rebase --continue
  git push origin main
  ```

- Không dùng `git reset --hard` nếu chưa sao lưu vì có thể xóa thay đổi giao diện hoặc mã nguồn đang làm.
