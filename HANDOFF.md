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
- Khi chu trình chạy, nút tròn ẩn đi và nút **STOP** nhỏ nền vàng, chữ đỏ, viền xanh lá nằm cạnh dòng `Đang chạy chu trình URL m3u8 Scan…`.
- Góc phải trên chỉ còn nút **Cài đặt**. Menu này gồm **Chu trình Scan: Mỗi 5 phút/Mỗi 1 giờ/Mỗi 3 giờ/Mỗi 6 giờ/Mỗi 12 giờ** (mặc định 3 giờ), **Giao diện: MacOS sáng/Xanh quân đội**, **Yêu cầu trang web cho máy tính: Bật/Tắt**, lựa chọn **Trình duyệt: Safari macOS/Chrome PC/Firefox PC**, **Âm thanh Web: Bật/Tắt** và **Nhập token GitHub**. Khi hết giờ, app luôn tạo thông báo; nếu app còn mở và màn hình sáng thì đồng thời tự chạy lượt kế tiếp, còn app đã đóng/ở nền thì chạm thông báo để mở và chạy. Chọn **Giao diện: MacOS sáng** sẽ đổi nền app sang nền sáng, bảng trắng, chữ tối; **Xanh quân đội** là giao diện nền tối mặc định. App tải lại để áp dụng. Không đổi giao diện trong lúc chu trình đang chạy.
- Link M3U8 lấy thủ công ở đáy được ẩn trong chu trình và không tự hiện lại sau khi chu trình kết thúc. Người dùng mở báo cáo bằng nút **Xem kết quả vừa chạy xong**.
- Thanh trạng thái phụ dưới WebView đã bỏ; tiến trình chỉ hiển thị trong khung trạng thái URL m3u8 Scan có viền.

## Kiểm tra và sửa playlist bằng URL m3u8 Scan

1. Màn hình chính có nút **ACTION** nằm giữa tên app và **Cài đặt** trên thanh trên cùng để chạy playlist mặc định `TVThanhTho.m3u`. Góc phải trên là nút **Cài đặt**; trong đó có chọn thời gian, bật/tắt **Yêu cầu trang web cho máy tính**, chọn User-Agent và nhập token. Báo cáo M3U có nút **Mở RAW** để mở playlist RAW bằng trình duyệt mặc định. [Playlist mặc định](https://github.com/thanhthovn/iOSPremium/blob/main/TVThanhTho.m3u)
2. App đọc tên kênh, `tvg-id` nếu có và URL hiện tại, rồi kiểm tra từng luồng. Màn hình quét hiện **✓ OK** màu xanh cho link hoạt động và **FAILED** cho kênh lỗi. Chạm URL để sao chép link đầy đủ. Quét xong, app lưu `balance.json` và hiện báo cáo có số liệu ở đầu cùng danh sách kênh lỗi cuộn riêng. Thời gian trên màn hình quét là thời gian riêng của bước Dò kênh; dòng cuối của URL m3u8 Scan mới là tổng thời gian cả lượt.
3. Bấm **Tunning** khi có kênh lỗi. App đọc `idkey.tsv` từ repo `urlm3u8`, đối chiếu `tvg-id` trước rồi thử tên kênh nếu cần. Thứ tự nguồn là **`url360` → `urlfpt` → `urlvtv` → `urllocal` → `urlhash`**. Nguồn trống hoặc không cho link phát được sẽ nhường sang nguồn kế tiếp. Kênh có link thay thế hợp lệ sẽ dừng dò và chuyển sang kênh khác. [Danh mục `idkey.tsv`](https://github.com/thanhthovn/urlm3u8/blob/main/idkey.tsv)
4. Báo cáo **Tunning** đánh dấu **✓ xanh** cho kênh có link thay thế và **✕ cam** cho kênh chưa sửa được. **Xem dữ liệu** mở `balance.json`, `idkey.tsv` hoặc `out.json`. Danh sách kết quả cuộn riêng để vẫn thấy số liệu và nút xác nhận.
5. Bấm **Thay thế vào file M3U** để lưu và mở toàn bộ bản xem trước trên thiết bị. App chỉ đổi URL tại các mục đã khớp, giữ tên kênh, `tvg-id` và metadata gốc. Với playlist khác nguồn mặc định, app lưu `playlist-da-cap-nhat.m3u`.

### URL m3u8 Scan — lịch tự động

- Không còn bảng riêng. Màn hình chính hiển thị đồng hồ, trạng thái có viền và nút xem kết quả. Khi chưa chạy, **ACTION** nằm giữa tên app và **Cài đặt** trên thanh trên cùng; khi lịch bật hoặc chu trình đang chạy, ACTION ẩn đi và **STOP** nhỏ nền vàng, chữ đỏ, viền xanh lá nằm cạnh dòng trạng thái. Mục **Yêu cầu trang web cho máy tính** tự đóng bảng Cài đặt sau khi bật/tắt để người dùng xem trang đã tải lại. Khi bật, WebView yêu cầu layout desktop và viewport rộng; khi tắt, trang dùng giao diện mobile. User-Agent được lưu trên thiết bị và áp dụng khi mở lại trang Web.
- Nút thời gian có các lựa chọn **Mỗi 5 phút**, **Mỗi 1 giờ**, **Mỗi 3 giờ**, **Mỗi 6 giờ** và **Mỗi 12 giờ**; mặc định là **Mỗi 3 giờ**. Chọn xong bấm **ACTION** để bật lịch và chạy ngay lượt đầu. Có thể dừng lịch bằng STOP; màn hình chính có đồng hồ đếm ngược tới lượt kế tiếp.
- Nếu chưa có token, lần đầu bấm **ACTION** hoặc **Nhập token GitHub** sẽ yêu cầu nhập token GitHub có quyền **Contents: Read and write**. Hộp nhập token có nút **Nhập school.txt** để chọn tệp token từ thiết bị, điền vào ô rồi bấm lưu. Nút **Lưu và START/Lưu token** màu vàng chữ đỏ; **Nhập school.txt** và **Hủy** nằm cùng một hàng bên dưới, có khoảng cách riêng với nút lưu. App lưu token mã hóa bằng Android Keystore rồi mới bắt đầu chu trình tự động; các lần sau không hỏi lại.
- Menu **Cài đặt** có mục **Âm thanh Web: Bật/Tắt**. Lựa chọn được lưu trên thiết bị và áp dụng cho các thẻ audio/video trong WebView hiện tại cũng như các trang mở sau đó. Chạm nút này sẽ áp dụng ngay rồi tự đóng bảng Cài đặt.
- Mỗi lượt chạy khi người dùng bấm **ACTION** hoặc chạm thông báo. Sau khi quét, Tunning và push xong, app đặt một bộ hẹn giờ. Khi tới giờ, app luôn tạo thông báo; nếu MainActivity đang ở trước màn hình và màn hình sáng, app đồng thời tự bắt đầu lượt kế tiếp. Nếu app đã đóng, ở nền hoặc màn hình khóa, người dùng chạm thông báo để mở app và bắt đầu lượt kế tiếp. App không tự chạy chỉ vì được mở lại từ biểu tượng.
- Dòng trạng thái sau khi đặt lịch ghi **“Đã đặt lịch cho lượt kế tiếp…”**. Thông báo Android vẫn được tạo khi tới giờ, kể cả trường hợp app đang tự bắt đầu lượt mới ở màn hình sáng.
- Tiến trình quét và lời nhắc lượt kế tiếp dùng chung một kênh thông báo **URL m3u8 Scan**, nên phần cài đặt Android chỉ còn một mục thông báo cho app. Kênh cũ `m3u_check` được xóa khi app tạo lại kênh mới.
- Lần đầu mở app, ứng dụng tạo kênh này và xin quyền thông báo ngay; nếu người dùng đã cấp hoặc đã chọn trước đó thì không hỏi lặp lại mỗi lần mở. Sau khi bấm **Cho phép**, app mở thẳng trang cài đặt thông báo của URL m3u8 để kiểm tra kênh **URL m3u8 Scan**.
- Bộ hẹn giờ lưu mốc giờ thực tế (`giờ hoàn tất + số phút đã chọn`). Android 12 trở lên có thể hỏi thêm quyền **Alarms & reminders** để dùng `setExactAndAllowWhileIdle`; nếu không cấp, app dùng chế độ cho phép chạy lúc tiết kiệm pin nhưng thông báo có thể trễ. Khi có quyền, app hẹn theo đúng mốc giờ; khi không có quyền, Android có thể dời thông báo.
- Khi lịch đã bật, nút tròn được ẩn và STOP nhỏ nền vàng, chữ đỏ, viền xanh lá xuất hiện. Bấm **STOP** sẽ dừng lượt đang chạy hoặc hủy lượt kế tiếp; đồng hồ đếm ngược hiển thị trực tiếp trên màn hình chính. Mục đổi thời gian bị khóa trong lúc chu trình đang chạy.
- Mỗi lượt tự động dùng `TVThanhTho.m3u`: **Dò kênh** kiểm tra link, Tunning thử các nguồn theo thứ tự trong `idkey.tsv`, lưu bản M3U, rồi dùng token đã lưu để cập nhật `TVThanhTho.m3u` và `undone.json` trên `thanhthovn/iOSPremium`. Nút **Xem kết quả vừa chạy xong** mở hai phần tách biệt: báo cáo ở trên và M3U đã thay thế ở dưới. Báo cáo không còn tiêu đề “Báo cáo lần chạy”; ba ô thống kê giữ cùng chiều ngang cũ, chiều cao gọn hơn khoảng 80% và căn nội dung ở giữa.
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
- Trạng thái được lưu tối đa 80 dòng gần nhất trong bộ nhớ phiên app.

## Push playlist và lưu token

- Bản xem trước của `TVThanhTho.m3u` có nút **Push lên GitHub**. Nút này cập nhật đồng thời `TVThanhTho.m3u` và `undone.json` trên nhánh `main` của `thanhthovn/iOSPremium`; mã Android, `idkey.tsv`, script và workflow không bị ghi vào repo playlist. Dùng token có quyền **Contents: Read and write** cho `thanhthovn/iOSPremium`. Có thể nhập tay hoặc chọn `school.txt` chứa một dòng token.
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
| `BabySharkAlarmReceiver.java` | Nhận mốc hẹn giờ; nếu Cài đặt đang chọn tự chạy và app đang mở với màn hình sáng thì giao lượt mới cho MainActivity, còn lại hiện thông báo URL m3u8 Scan trên màn hình khóa để người dùng chạm vào. |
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
