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

### Sửa playlist với OverThinking

1. Bấm **OverThinking** ở góc trên bên phải. Giữ URL `TVThanhTho.m3u` mặc định hoặc nhập URL playlist khác, rồi bấm **OK** để kiểm tra. Dòng **Nhấn để xem kết quả kiểm tra trước đó** mở báo cáo đã lưu.
2. Bấm **Tunning** để tìm link thay thế cho các kênh lỗi.
3. Bấm **Thay thế vào file M3U** để xem bản playlist hoàn chỉnh. App giữ nguyên tên kênh gốc.
4. Với playlist `TVThanhTho.m3u`, bấm **Push lên GitHub**, nhập token hoặc chọn `school.txt`, rồi xác nhận cập nhật. App nhớ token và mở lại bản M3U kèm kết quả sau khi push. Với playlist khác, app lưu bản cập nhật trên thiết bị.

### BabyShark tự động

Bấm **BabyShark**, chọn **Khi mở app** hoặc chu kỳ 1, 2, 3, 6, 9 hay 12 giờ, rồi bấm **START** để lưu lịch và chạy ngay lượt đầu. App chỉ cho bật sau khi đã push thủ công một lần để lưu token. Mỗi lượt sẽ kiểm tra `TVThanhTho.m3u`, tự Tunning link lỗi và push bản cập nhật lên `iOSPremium`. Lịch hoạt động khi app đang mở trên màn hình; nếu app bị đưa xuống nền, lượt sẽ dừng và tiếp tục khi mở lại.

### Nguồn GitHub

- `TVThanhTho.m3u` được đọc và push tại repo [iOSPremium](https://github.com/thanhthovn/iOSPremium).
- `idkey.tsv`, script quét và workflow chạy hằng ngày nằm tại repo [urlm3u8](https://github.com/thanhthovn/urlm3u8). App đọc danh mục từ [idkey.tsv](https://raw.githubusercontent.com/thanhthovn/urlm3u8/main/idkey.tsv), nên cập nhật danh mục không làm thay đổi playlist ở iOSPremium.

Bước **Tunning** dùng danh mục kênh [`idkey.tsv`](idkey.tsv) trong repo này. Workflow [**tunning url tv**](.github/workflows/update-idkey.yml) chạy [`scripts/update_idkey.py`](scripts/update_idkey.py) mỗi đêm để cập nhật danh mục từ TV360 và VTVgo. Playlist `TVThanhTho.m3u` vẫn nằm ở [iOSPremium](https://github.com/thanhthovn/iOSPremium).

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
