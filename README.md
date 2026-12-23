# DHCN Thái Nguyên – Ứng dụng thông báo TNUT

Ứng dụng Android viết bằng **Kotlin + Jetpack Compose** (Material 3), đăng nhập bằng tài khoản cổng
[portal.tnut.edu.vn](https://portal.tnut.edu.vn/#/home), có màn hình **Trang chủ** tổng hợp, tải danh
sách thông báo (tin nhắn từ nhà trường), gửi thông báo đẩy (notification) khi có thông báo mới và cung
cấp các tiện ích sinh viên: thời khóa biểu, lịch thi, học phí, hóa đơn điện tử, xem điểm, đăng ký môn
học, đăng ký cấp giấy chứng nhận, ký túc xá, điểm danh, rèn luyện sinh viên, kết quả tốt nghiệp, chương
trình đào tạo, môn tiên quyết, đăng ký môn nguyện vọng, các khoản đóng nộp, gửi ý kiến, cập nhật BHYT,
cập nhật lý lịch và khảo sát đánh giá.

- **Tên ứng dụng:** DHCN Thái Nguyên
- **Package / applicationId:** `vn.edu.dhcnthainguyen`
- **Ngôn ngữ / UI:** Kotlin, Jetpack Compose, Material 3 (sáng + tối)
- **minSdk:** 26 (Android 8.0) – **targetSdk:** 37 – **compileSdk:** 37.1
- **Phiên bản:** 1.7.0 (`versionCode = 8`)

> Tên package không thể chứa dấu gạch nối hay dấu tiếng Việt theo quy định của Java/Android, nên
> “DHCN-Thái Nguyên” được chuẩn hoá thành `vn.edu.dhcnthainguyen`; tên hiển thị ngoài màn hình giữ
> nguyên “DHCN Thái Nguyên”.

---

## 1. Tính năng

- **Đăng nhập** bằng tài khoản TNUT (mã sinh viên / tên đăng nhập + mật khẩu). Mật khẩu **không được lưu**;
  chỉ token được lưu trong `EncryptedSharedPreferences` (mã hoá bằng Android Keystore).
- **Xác thực OTP** khi portal yêu cầu: nhập mã 6 chữ số, gửi lại mã, quay lại đăng nhập.
- **Danh sách thông báo**:
  - Kéo để làm mới (`PullToRefreshBox`), nút làm mới trên thanh tiêu đề.
  - Lọc **Tất cả / Chưa đọc**, đếm số chưa đọc.
  - Tải thêm theo trang (50 thông báo/lần), phân trang tới khi hết.
  - Cache danh sách gần nhất để mở app hiển thị ngay và xem được khi mất mạng.
- **Chi tiết thông báo**: mở dạng hộp thoại, chuyển nội dung HTML của portal thành văn bản thuần, nút
  “Mở trên portal” mở trình duyệt, tự đánh dấu đã đọc khi mở.
- **Thông báo đẩy cho thông báo mới**:
  - `WorkManager` kiểm tra định kỳ **15 phút** (chu kỳ tối thiểu của WorkManager), chỉ khi có mạng.
  - Lần chạy đầu tiên chỉ “đánh dấu đã thấy” các thông báo hiện có, **không bắn loạt thông báo cũ**.
  - Lần sau, id nào chưa từng thấy sẽ bắn notification; nhiều thông báo được nhóm lại (tối đa 5
    notification lẻ + 1 notification tổng hợp).
  - Bấm vào notification sẽ mở app và đi thẳng tới đúng thông báo đó.
  - Android 13+ xin quyền `POST_NOTIFICATIONS`; ứng dụng có banner nhắc bật thông báo nếu đang tắt.
- **Nhắc lịch tự động**: đọc mốc “từ ngày … đến ngày …” trong nội dung thông báo, thêm sự kiện cả ngày
  vào lịch của thiết bị kèm nhắc trước **1 ngày** so với ngày kết thúc. Áp dụng cho cả thông báo cũ còn
  hạn, tự chống trùng khi làm mới/poll định kỳ. Bật/tắt trong màn Thông báo (biểu tượng lịch trên thanh
  tiêu đề).
- **Tự động gia hạn phiên**: gặp lỗi 401 (HTTP hoặc `code: 401` trong body) sẽ refresh token **một lần**
  có `Mutex`, tránh nhiều request cùng refresh làm hỏng refresh token; refresh thất bại thì xoá phiên và
  yêu cầu đăng nhập lại.
- **Đăng xuất**: xoá token, cache và job định kỳ trên thiết bị.

### Tiện ích sinh viên

Ứng dụng **không có thanh điều hướng dưới cùng**; **Trang chủ** là màn hình gốc. Các chức năng mở dạng
toàn màn hình từ phím tắt trên Trang chủ, quay lại Trang chủ bằng nút back trên thanh tiêu đề hoặc thao
tác back hệ thống. Chỉ màn hình đang mở mới được compose nên dữ liệu từng tính năng chỉ tải khi người
dùng mở màn hình đó lần đầu.

- **Trang chủ**: dashboard gọn gồm lời chào + tên sinh viên + số thông báo chưa đọc, lưới **20 phím tắt**
  (Thông báo, Thời khóa biểu, Lịch thi, Học phí, Hóa đơn, Xem điểm, Đăng ký môn học, Giấy chứng nhận,
  Ký túc xá, Điểm danh, Rèn luyện, Tốt nghiệp, Chương trình ĐT, Môn tiên quyết, Môn nguyện vọng,
  Các khoản nộp, Gửi ý kiến, BHYT sinh viên, Lý lịch sinh viên, Khảo sát đánh giá) nhảy thẳng tới đúng
  màn hình tương ứng (không còn danh sách “Thông báo mới nhất” trên Trang chủ; bấm phím tắt
  **Thông báo** để xem danh sách đầy đủ). Thanh tiêu đề có nút làm mới (gọi `refresh()` danh sách
  thông báo) và nút **đăng xuất**.
- **Thông báo**: chính là mục "Tin nhắn từ nhà trường" trên portal (cùng endpoint `web/w-locdsthongbao`);
  chi tiết về danh sách, lọc, đánh dấu đã đọc và nhắc lịch xem ở phần **Danh sách thông báo** phía trên.

- **Thời khóa biểu**: chọn học kỳ, chế độ xem **Theo tuần** hoặc **Cả học kỳ** (tải lazy danh sách buổi
  học phẳng khi chọn chế độ học kỳ), chuyển tuần bằng nút trái/phải hoặc chip tuần, tô sáng buổi học
  hôm nay, hiển thị thứ/tiết/giờ/phòng/giảng viên/ghi chú/cơ sở. TKB được lưu cache mã hoá trên máy để
  xem khi không có mạng; cache gắn với ngày thứ 2 đầu tuần — **mỗi thứ 2 sang tuần mới**, dữ liệu tuần
  trước tự bị xoá và app (worker nền hoặc khi mở app) tự tải lại TKB tuần này.
- **Lịch thi**: chọn học kỳ, chuyển giữa **Thi cuối kỳ** và **Thi giữa kỳ**, nhóm theo ngày thi, hiển thị
  phòng, địa điểm, giờ, số phút, hình thức thi, số báo danh, ghi chú dự thi, cảnh báo cấm thi, lịch hoàn
  thi và thông báo nợ học phí. Lịch thi cũng được lưu cache để xem offline; khi bật đồng bộ lịch, mỗi
  môn thi được thêm sự kiện vào lịch thiết bị kèm nhắc trước **1 ngày**.
- **Học phí**: xem **tổng hợp** (tất cả học kỳ) hoặc **chi tiết** theo học kỳ (phải thu / đã thu /
  miễn giảm / học bổng / nợ cũ); mở hộp thoại **Thanh toán học phí** để chọn phiếu báo, ngân hàng và
  nhập số tiền nếu trường cho phép; chặn thanh toán ngoài thời gian hoặc khi portal báo lỗi; hỗ trợ nút
  thanh toán **EduBill** khi trường cấu hình `URL_EduBill`.
- **Hóa đơn điện tử**: chọn học kỳ (hoặc tất cả), tìm kiếm theo số hóa đơn/mã tra cứu/ghi chú, phân trang
  10 hóa đơn/lần. Hỗ trợ 5 nhà cung cấp: **Viettel**, **VNPT**, **DreamSoft** tải PDF base64 và lưu vào
  `cacheDir/invoices` để mở bằng ứng dụng đọc PDF qua `FileProvider`; **Wintech** mở liên kết tải;
  **MISA** mở trang tra cứu `meinvoice.vn` theo mã hóa đơn.
- **Xem điểm**: chọn học kỳ, xem điểm trung bình học kỳ/tích lũy (hệ 10 và hệ 4), điểm rèn luyện, xếp
  loại, danh sách môn với điểm thi/tổng kết/điểm chữ/điểm thành phần. Tôn trọng cấu hình ẩn điểm của
  trường khi sinh viên chưa hoàn thành đánh giá rèn luyện (chế độ 1–4, xem mục API bên dưới).
- **Đăng ký môn học**: xem nhóm tổ học phần và môn đã đăng ký, lọc theo mã/tên môn/giảng viên, đăng ký
  hoặc huỷ đăng ký, xử lý hộp thoại xác nhận `is_choose` của server, cảnh báo tiên quyết/lỗi và tự tải
  lại danh sách sau khi thay đổi.
- **Giấy chứng nhận** (mở từ phím tắt trên Trang chủ): kiểm tra điều kiện đăng ký, chọn loại giấy chứng nhận theo danh mục
  của trường, nhập lý do, trả lời câu hỏi bổ sung, chọn số lượng bảng điểm 1–10 và khoảng học kỳ (khi loại
  GCN yêu cầu), nhập thông tin ngân hàng khi loại GCN là loại 2 (nộp trực tiếp/chuyển khoản), đính kèm file
  minh chứng/thanh toán (chọn từ thiết bị, gửi base64, tối đa 5 MB/tệp), xem phí dự kiến, gửi đăng ký, xem
  danh sách đã đăng ký kèm trạng thái/ngày/phản hồi/tiến độ xử lý và xoá đăng ký đang chờ xử lý. Nút làm mới
  tải lại điều kiện + danh mục + danh sách; đổi loại GCN sẽ nạp tài liệu hướng dẫn/mẫu đơn (`w-filehuongdangcn`)
  nếu có. Chưa hỗ trợ sửa đăng ký, in GCN, ký số và thanh toán trực tuyến EduBill.
- **Ký túc xá** (mở từ phím tắt trên Trang chủ): 4 tab trạng thái đăng ký lưu trú, danh sách phòng theo
  dãy/tầng, chọn phòng và gửi đăng ký, danh sách đã đăng ký (hiển thị mã đơn, sinh viên, dãy/phòng/tầng,
  thời gian ở, ngày đăng ký, trạng thái đơn, lý do hủy). Portal có thêm endpoint gia hạn/xóa nhưng
  giao diện phiên bản này chưa hỗ trợ. Endpoint: `mds/w-kiemtrasinhviendangluutru` (query `MaSV`, body
  `""`), `mds/w-locthongtindanhmucktx`, `mds/w-locthongtinphongdayphong`, `mds/w-themdondangkyluutru`,
  `mds/w-locdsdondangkytheomadoituong` (query `MaDTKTX=<mã sinh viên>`, body `""`, đọc `ds_don_dang_ky[]`).
- **Điểm danh** (mở từ phím tắt trên Trang chủ): chọn học kỳ, xem danh sách buổi học đã điểm danh kèm
  trạng thái (Có mặt, Vắng không phép, Vắng có phép, Vào trễ, Về sớm, Chưa điểm danh), ngày học, tiết,
  phòng, giảng viên, ghi chú và thời gian điểm danh. Tên trạng thái lấy từ danh mục
  `sch/w-locthongtintrangthaidiemdanh`, nếu endpoint này lỗi thì dùng bảng tên mặc định.
- **Rèn luyện sinh viên** (mở từ phím tắt trên Trang chủ): chọn học kỳ, xem điểm rèn luyện, xếp loại,
  nhóm câu hỏi và điểm tối đa/tự đánh giá/CVHT/khoa/trường; nhập điểm tự đánh giá (kiểm tra không âm và
  không vượt điểm tối đa), nhập ghi chú và lưu kết quả lên portal. Tôn trọng `is_ReadOnly` và cờ ẩn cột
  `ds_cot_diem_khong_hieu_chinh`; chưa hỗ trợ upload file minh chứng.
- **Kết quả tốt nghiệp** (mở từ phím tắt trên Trang chủ): 2 tab **Kết quả tốt nghiệp**
  (`is_tot_nghiep = true`) và **Xét tiền tốt nghiệp** (`false`), hiển thị thông báo, thông tin tổng hợp
  (ngành, khoá học, hệ, lớp, ngày xét, điểm/tín chỉ điều kiện, điểm trung bình, tổng tín chỉ, kết quả,
  xếp loại), danh sách môn chưa đạt, hồ sơ còn thiếu/đã nộp và nhóm tự chọn.
- **Chương trình đào tạo** (mở từ phím tắt trên Trang chủ): chọn chương trình theo danh mục nhà trường, xem
  các học kỳ, môn học, số tín chỉ, môn bắt buộc/đã học và thông tin ngành sinh viên.
- **Môn học tiên quyết** (mở từ phím tắt trên Trang chủ): chọn loại tiên quyết/song hành, xem danh sách môn
  đăng ký kèm môn yêu cầu, hệ đào tạo, ngành, khối và tổng số bản ghi.
- **Đăng ký môn nguyện vọng** (mở từ phím tắt trên Trang chủ): xem thông báo thời gian đăng ký, danh sách môn
  nguyện vọng đã đăng ký (nhóm tổ, lý do, trạng thái xử lý, ngày yêu cầu), chọn môn/nhóm tổ/thứ/tiết/lý do để
  gửi đăng ký và xoá môn còn được phép xoá.
- **Các khoản đóng nộp** (mở từ phím tắt trên Trang chủ): xem danh sách phiếu nộp tiền theo học kỳ (số phiếu,
  ngày thu chi, số tiền phiếu thu/phải thu), tải PDF chi tiết phiếu và in phiếu nộp tiền theo 4 ngân hàng
  (BIDV, Đông Á, Nam Á, Nông nghiệp) để mở bằng ứng dụng đọc PDF qua `FileProvider`.
- **Gửi ý kiến** (mở từ phím tắt trên Trang chủ): chọn phân loại, nhập chủ đề/nội dung và gửi ý kiến đến nhà
  trường; xem lại danh sách ý kiến đã gửi kèm phản hồi và ngày trả lời.
- **BHYT sinh viên** (mở từ phím tắt trên Trang chủ): xem và cập nhật mã BHYT, bệnh viện đăng ký, mã hộ gia đình,
  số hộ khẩu, mức hưởng; thêm/xoá thành viên gia đình (CMND/CCCD, họ tên, ngày sinh, giới tính, mối quan hệ,
  số BHXH) và lưu lên portal.
- **Lý lịch sinh viên** (mở từ phím tắt trên Trang chủ): lưu cache thông tin sinh viên trên máy để xem lại khi không có mạng; xem và cập nhật lý lịch theo từng nhóm thông tin; ẩn
  field trường không hiển thị, tôn trọng field chỉ đọc/bắt buộc/khoá sau khi lưu của portal, hiển thị ghi chú
  và banner khi ngoài thời gian nhập lý lịch.
- **Khảo sát đánh giá** (mở từ phím tắt trên Trang chủ): xem danh sách phiếu khảo sát và đối tượng đánh giá
  (đã đánh giá/tự chọn), mở phiếu theo nhóm câu hỏi, chọn đáp án thang đo hoặc nhập trả lời tự luận/email,
  nhập ý kiến khác và gửi đánh giá.
- **Logo**: huy hiệu tròn TNUT lấy từ `https://tnut.edu.vn/img/logo.png` (PNG 1280×1280, nền trong
  suốt), lưu ở `res/drawable-nodpi/logo_tnut_badge.png` (512×512) dùng ở màn đăng nhập/OTP và Trang chủ;
  icon launcher adaptive dùng `res/drawable-nodpi/ic_launcher_foreground.png` (432×432) trên nền xanh
  `#1447A6`.

---

## 2. Cấu trúc thư mục

```
.
├── build.gradle.kts                 # Root build script
├── settings.gradle.kts
├── gradle.properties                # android.overridePathCheck cho đường dẫn có dấu
├── gradle/libs.versions.toml        # Version catalog
├── gradle/wrapper/                  # Gradle Wrapper 9.9.4
├── local.properties                 # SDK path của máy hiện tại (không commit)
├── README.md
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro           # Giữ model Gson / Retrofit / Worker khi R8
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml     # FileProvider cho tệp PDF hóa đơn
        │   ├── java/vn/edu/dhcnthainguyen/
        │   │   ├── DhcnApp.kt              # Application: khởi tạo session, API, kênh thông báo, job
        │   │   ├── MainActivity.kt         # Single activity Compose, quyền thông báo, deep-link,
        │   │   │                           # mở PDF/URL hóa đơn, cổng thanh toán, xử lý hết phiên
        │   │   ├── data/
        │   │   │   ├── Models.kt           # Model JSON thông báo, request/response
        │   │   │   ├── FeatureModels.kt    # Model + parser cho TKB, lịch thi, học phí, hóa đơn,
        │   │   │   │                       # điểm, ĐKMH, GCN, KTX, điểm danh, rèn luyện, tốt nghiệp,
        │   │   │   │                       # CTĐT, tiên quyết, nguyện vọng, phiếu nộp tiền, góp ý,
        │   │   │   │                       # BHYT, lý lịch, khảo sát (đọc JSON chịu lỗi kiểu field)
        │   │   │   ├── PortalJson.kt       # Gson + deserializer chịu được kiểu field thay đổi
        │   │   │   ├── CalendarReminders.kt# Đọc mốc ngày trong thông báo + lập nhắc lịch thông báo/lịch thi (thuần JVM)
        │   │   │   ├── PortalApi.kt        # Retrofit interface các endpoint thật
        │   │   │   ├── Network.kt          # OkHttp, AuthInterceptor, log debug, Gson
        │   │   │   ├── SessionStore.kt     # Interface lưu phiên + logic seen/seed
        │   │   │   ├── SessionManager.kt   # Cài đặt bằng EncryptedSharedPreferences
        │   │   │   └── PortalRepository.kt # Nghiệp vụ: login, OTP, refresh, thông báo, cache,
        │   │   │                           # TKB, lịch thi, học phí, hóa đơn, điểm, ĐKMH, GCN, KTX, điểm danh,
        │   │   │                           # rèn luyện, tốt nghiệp, cache offline TKB/lịch thi/lý lịch
        │   │   ├── calendar/CalendarReminderSync.kt # Ghi/xoá sự kiện + nhắc lịch thông báo/lịch thi, chống trùng
        │   │   ├── notify/NotificationHelper.kt   # Kênh + dựng notification, nhóm, deep-link
        │   │   ├── work/NotificationWorker.kt     # CoroutineWorker poll 15 phút + đồng bộ lịch
        │   │   ├── work/WeeklyTimetableWorker.kt  # Worker nền sang tuần mới xoá/tải lại TKB + lịch thi
        │   │   └── ui/
        │   │       ├── MainViewModel.kt
        │   │       ├── FeaturesViewModel.kt # StateFlow + nghiệp vụ các tính năng sinh viên
        │   │       ├── MainScaffold.kt      # Trang chủ là màn gốc; điều hướng phím tắt + nút back
        │   │       ├── HomeScreen.kt        # Trang chủ: lời chào, lưới phím tắt
        │   │       ├── LoginScreen.kt      # LoginScreen + OtpScreen
        │   │       ├── NotificationsScreen.kt
        │   │       ├── TimetableScreen.kt   # TKB theo tuần / học kỳ
        │   │       ├── ExamsScreen.kt
        │   │       ├── TuitionScreen.kt
        │   │       ├── InvoicesScreen.kt
        │   │       ├── GradesScreen.kt
        │   │       ├── RegistrationScreen.kt
        │   │       ├── CertificateScreen.kt  # Đăng ký cấp giấy chứng nhận + danh sách đã đăng ký
        │   │       ├── KtxScreen.kt         # Ký túc xá: trạng thái, phòng, đăng ký, đã đăng ký
        │   │       ├── AttendanceScreen.kt  # Điểm danh theo học kỳ
        │   │       ├── TrainingScreen.kt    # Đánh giá rèn luyện sinh viên
        │   │       ├── GraduationScreen.kt  # Kết quả tốt nghiệp + xét tiền tốt nghiệp
        │   │       ├── CurriculumScreens.kt # Chương trình đào tạo + môn học tiên quyết
        │   │       ├── WishPaymentScreens.kt# Đăng ký môn nguyện vọng + các khoản đóng nộp
        │   │       ├── StudentFormsScreens.kt# Gửi ý kiến, BHYT, lý lịch, khảo sát đánh giá
        │   │       ├── NewFeaturesState.kt  # UiState cho 6 tính năng bổ sung ở bản 1.6.0
        │   │       ├── MoreScreen.kt
        │   │       ├── Components.kt
        │   │       ├── FeatureComponents.kt # Component + formatter dùng chung cho các màn hình tính năng
        │   │       ├── PortalFormatters.kt # Format ngày giờ, HTML -> text
        │   │       └── theme/Theme.kt      # Màu xanh TNUT + vàng, Material 3
        │   └── res/                        # strings, colors, themes, icon adaptive,
        │                                   # drawable-nodpi/logo_tnut_badge.png + icon launcher,
        │                                   # xml/file_paths.xml, xml/network_security_config.xml,
        │                                   # raw/globalsign_root_r46.pem (CA gốc cho tnut.edu.vn)
        └── test/java/vn/edu/dhcnthainguyen/data/
            ├── ModelsTest.kt
            ├── PortalRepositoryTest.kt
            ├── FeatureRepositoryTest.kt
            ├── SessionStoreTest.kt
            ├── CalendarReminderTest.kt
            ├── FakePortalApi.kt
            └── InMemorySessionStore.kt
        └── debug/                       # Chỉ bản debug: xem trước giao diện với dữ liệu mẫu
            ├── AndroidManifest.xml
            └── java/vn/edu/dhcnthainguyen/debug/FeaturePreviewActivity.kt
```

---

## 3. API portal được sử dụng

Base URL: `https://portal.tnut.edu.vn/api/`  
Các endpoint được đối chiếu từ bundle JavaScript của web portal. Header gửi kèm cho mọi request trừ
`auth/login`: `Authorization: Bearer <access_token>` và `idpc: <idpc>` (mặc định `"0"`).

| Chức năng | Request | Ghi chú |
|---|---|---|
| Đăng nhập | `POST auth/login` – form-urlencoded: `grant_type=password`, `username`, `password`, `uri=https://portal.tnut.edu.vn/#/home`, `vaitro=`, `mgr=1` | Trả `access_token`, `refresh_token`, `userName`, `name`, `roles`… (`code`, `result` có thể là chuỗi) |
| Gia hạn token | `POST auth/login` – form-urlencoded: `grant_type=refresh_token`, `refresh_token` | Chỉ gửi 2 field, không kèm header Authorization |
| Kiểm tra OTP | `POST web/w-checkotp` – `{}` | HTTP **200** (body thật là chuỗi JSON `"otp"`) = không cần OTP; HTTP **412** = tài khoản phải xác thực OTP |
| Gửi mã OTP | `POST otp/setup` – `{}` | `code 200` + `data` là email nhận mã; `code 499` = đã xác thực sẵn; `code 401`, message `No Email` = tài khoản chưa có email |
| Xác thực OTP | `POST otp/validate/{code}` – `{}` | `code 200` = thành công |
| Lấy thông báo | `POST web/w-locdsthongbao` – JSON (xem dưới) | `data.ds_thong_bao`, `data.total_items`, `data.notification` |
| Đánh dấu đã đọc | `POST web/w-luudadocthongbao` – JSON (xem dưới) | Trả `data` chứa danh sách cập nhật (có thể rỗng) |

Body lấy thông báo (giữ `id: null`, `is_web`, `order_type` giống web):

```json
{
  "filter": { "id": null, "is_noi_dung": true, "is_web": true },
  "additional": {
    "paging": { "limit": 50, "page": 1 },
    "ordering": [{ "name": "ngay_gui", "order_type": 1 }]
  }
}
```

Body đánh dấu đã đọc:

```json
{
  "filter": {
    "id": "<id thông báo>",
    "is_noi_dung": true,
    "is_danh_sach": true,
    "phan_hoi": null,
    "is_xem_phan_hoi": true
  },
  "additional": {
    "paging": { "limit": 100, "page": 1 },
    "ordering": [{ "name": "ngay_gui", "order_type": 1 }]
  }
}
```

Các field thông báo đang dùng: `id`, `tieu_de`, `noi_dung` (HTML), `ngay_gui`, `is_da_doc`,
`is_phai_xem`, `phan_hoi`. Gson được cấu hình `serializeNulls()` để giữ `"id": null`, `"phan_hoi": null`.

### Endpoint các tiện ích sinh viên

Tất cả đều là `POST` JSON, trả dạng `{result, code, message, data}`. Các endpoint trả `Response<JsonElement>`
được đọc thủ công bằng helper chịu lỗi kiểu trong `FeatureModels.kt` (số/chuỗi/null, cờ 0/1/boolean).

| Chức năng | Endpoint | Ghi chú |
|---|---|---|
| Học kỳ TKB | `sch/w-locdshockytkbuser` | `data.ds_hoc_ky[]` |
| TKB theo tuần | `sch/w-locdstkbtuanusertheohocky` | `filter.hoc_ky`, paging 100; `data.ds_tuan_tkb[].ds_thoi_khoa_bieu[]` |
| TKB theo học kỳ | `sch/w-locdstkbusertheohocky` | `filter.hoc_ky`, paging 1000; đọc `ds_tkb_hoc_ky`/`ds_thoi_khoa_bieu`/`ds_tkb`/`ds_to_hoc` hoặc `data` dạng mảng phẳng, fallback `ds_tuan_tkb` |
| Học kỳ lịch thi | `report/w-locdshockylichthisinhvien` | `data.ds_hoc_ky[]` |
| Lịch thi | `epm/w-locdslichthisvtheohocky` | `filter.hoc_ky`, `filter.is_giua_ky`; `ds_lich_thi`, `ds_lich_hoan_thi`, `thong_bao_ghi_chu`, `thong_bao_no_hoc_phi` |
| Học kỳ học phí | `report/w-locdshockyhocphisinhvien` | `data.ds_hoc_ky[]` |
| Tổng hợp học phí | `rms/w-locdstonghophocphisv` | Body `{}`; `data.ds_hoc_phi_hoc_ky[]` + cờ `is_tinh_tong`, `is_show_hoc_bong`… |
| Chi tiết học phí | `rms/w-locdschitiethocphisvtheohocky` | `filter.hoc_ky`; `ds_phai_thu`, `ds_da_thu`, `ds_mien_giam`, `ds_hoc_bong_mg` |
| Phiếu báo học phí | `merchant/w-locdsphieubaohocphisinhvien` | Body `{}`; `ds_phieu_bao[]`, `ds_phieu_bao_ktx[]`, cờ `is_thoi_gian_hp`, `is_chon_mot_phieu`, `is_cho_nhap_so_tien`, `thong_bao_hp`, `thong_bao_loi`, `URL_EduBill` |
| Ngân hàng | `merchant/w-locdsnganhang` | `data[]` (`idx_ngan_hang`, `ten_ngan_hang`) |
| Tạo thanh toán | `merchant/w-khoitaothanhtoanhocphi` | Gửi mảng 1 phiếu gốc + `idx_ngan_hang`, `state=true`, `readonly=false`, `thanh_toan`; trả `url_bidv` |
| Học kỳ hóa đơn | `rms/w-locdshockyhoadondientu` | `code: 401` trong HTTP 200 = chưa có học kỳ → vẫn tải danh sách với `hoc_ky = 0` |
| Danh sách hóa đơn | `rms/w-locdshoadondientu` | `filter.hoc_ky`, `filter.tim_kiem`, paging 10, ordering `hoc_ky` + `so_hoa_don`; cờ `is_viettel/is_vnpt/is_misa/is_wintech/is_dreamsoft` |
| Tải PDF Viettel | `rms/w-taihoadondientuviettel?id_phieu_thu=&ghi_chu=` | `errorCode` khác 0 → lỗi; PDF base64 ở `fileToBytes` |
| Tải PDF VNPT | `rms/w-taihoadondientuvnpt?id_phieu_thu=&ghi_chu=` | Base64 thuần hoặc chuỗi `ERR:...` |
| Tải PDF DreamSoft | `rms/w-taihoadondientudreamsoft?id_phieu_thu=&ghi_chu=` | `{Status, Message, Data:{Html}}`, `Status = 200`, PDF base64 |
| Tải Wintech | `rms/w-taihoadondientuwintech?id_phieu_thu=&ghi_chu=` | `{ErrorCode, errorMessage, data:{link}}`, `ErrorCode = 0` → mở link |
| MISA | — | Mở `https://www.meinvoice.vn/tra-cuu/downloadhandler.ashx?type=pdf&code=<code_hoa_don>` |
| Cấu hình xem điểm | `srm/w-locsettingxemdiemdg` | `data.setting.loai_setting` = 0–4 |
| Kiểm tra đánh giá RL | `srm/w-kiemtrahoanthanhdg` | Body `{ma_sinh_vien}`; `str_hoan_thanh_dgrl` khác rỗng = còn bị hạn chế |
| Học kỳ đang đánh giá | `srm/w-lochockydanhgia` | `data.hoc_ky_dgrl.hoc_ky` (dùng cho chế độ 2) |
| Môn chưa đánh giá | `srm/w-locdsmonhocchuadg` | Body `{ma_sinh_vien}`; `data.ds_mon_hoc_chua_dgrl[]` (dùng cho chế độ 3) |
| Bảng điểm | `srm/w-locdsdiemsinhvien?hien_thi_mon_theo_hkdk=1` | Body `{}`; `data.ds_diem_hocky[]` + `ghi_chu_xem_diem` |
| Nhóm tổ ĐKMH | `dkmh/w-locdsnhomto` | Body paging 99999; `ds_nhom_to[]`, `hoc_ky_dang_ky`, `ghi_chu_dkmh`, `trong_thoi_gian_dang_ky`, `ds_mon_hoc[]` |
| Môn đã đăng ký | `dkmh/w-locdskqdkmhsinhvien` | Body `{is_CVHT:false, is_Clear:false}`; `data.ds_kqdkmh[].to_hoc` |
| Đăng ký / huỷ | `dkmh/w-xulydkmhsinhvien` | Body `{filter:{id_to_hoc, is_checked, sv_nganh:1}}`; xử lý `is_choose`, `is_thanh_cong`, `thong_bao_loi`, `thong_bao_tien_quyet` |
| Điều kiện đăng ký GCN | `sms/w-kiemtradkgcn` | Body chuỗi rỗng `""`; `code 200` + `message == ""` → đủ điều kiện; các trường hợp khác trả thông báo chặn |
| Danh mục GCN | `sms/w-locdsdanhmucgcn` | `filter.loai_gcn = -1`; `data.ds_GiayCN[]`, cờ `is_show_ghi_chu_GCN`, `is_thu_phi_vang_lai` |
| Đăng ký GCN đã tạo | `sms/w-locdssvdkgcn` | `filter.loai_gcn = -1`, `filter.is_tat_ca_hk = false`; `data.ds_XuLyCN[]`, `ten_nhhk_gcn`, `show_don_vi_xu_ly` |
| Lưu đăng ký GCN | `sms/w-savesvdkgcn` | Body như web (xem dưới); thành công khi `code 200` + `data.ds_XuLyCN` |
| Xoá đăng ký GCN | `sms/w-xoagiaycn?IDGiayCN_SV=<id>` | Body `""`; chỉ dùng cho đăng ký trạng thái 0 (đang chờ xử lý) |
| Tài liệu hướng dẫn GCN | `sms/w-filehuongdangcn` | Body `{ma_gcn}`; trả `isCoFile`, `URLFile`, `FileBase64` |
| Trạng thái điểm danh | `sch/w-locthongtintrangthaidiemdanh` | Body `""`; `data.ds_trang_thai_diem_danh[]` (`ma_trang_thai`, `ten_trang_thai`, `ten_trang_thai_eg`) |
| Điểm danh sinh viên | `schPlus/w-LocDuLieuSinhVienDiemDanh?nhhk=<hoc_ky>` | Body `{"nhhk": ...}`; `data` mảng buổi học (`ngayHoc`, `maHocPhan`, `tenHocPhan`, `phong`, `tietBD`, `soTiet`, `trangThaiDiemDanh` 0–5, `tenGiangVien`, `NoiDungGD`, `thoi_gian_diem_danh`), cờ `is_show_ngay_diem_danh`, `ds_field_an[]` |
| Học kỳ rèn luyện | `report/w-locdanhsachhockydgrl` | `semesterFilterBody("hoc_ky")`; đọc `ds_hoc_ky`/`ds_hoc_ki`/`ds_hk`/`ds_hoc_ky_dgrl` |
| Câu hỏi đánh giá RL | `sms/w-locdanhsachcauhoidgrl` | Body `{nhhk, ma_sinh_vien, is_sinh_vien:true, is_cvht:false, is_can_bo_khoa:false}`; `data.ds_nhom_cau_hoi[].ds_cau_hoi[]`, `diem_ren_luyen`, `xep_loai_ren_luyen`, `ghi_chu_sv`, `id_ket_qua_dgrl`, `is_ReadOnly`, `is_up_load_file_minh_chung` |
| Lưu kết quả rèn luyện | `sms/w-luuketquadgrl` | Gửi nguyên object `data` gốc đã cập nhật `diem_tu_danh_gia` từng câu và `ghi_chu_sv`; `code 200` + `data` là kết quả mới |
| Kết quả tốt nghiệp | `srm/w-xemkqtotnghiepsinhvien` | Body `{"is_tot_nghiep": true/false}` (`true`: kết quả tốt nghiệp, `false`: xét tiền tốt nghiệp); `data.thong_bao`, `ds_mon_hoc_chua_dat[]`, `ds_ho_so_sinh_vien_con_thieu/da_nop[]`, `ds_nhom_tu_chon[]`, `diem_dieu_kien`, `tin_chi_dieu_kien`, `diem_trung_binh`, `ket_qua`, `xep_loai`, `nganh`, `khoa_hoc`, `ten_he`, `ten_lop`, `ngay_xet`, `tin_chi_tong_cong` |
| Danh mục CTĐT | `sch/w-locdschuongtrinhdaotao` | Body `""`; `gia_tri`/`mieu_ta`/`is_mac_dinh` hoặc `ma_chuong_trinh`/`ten_chuong_trinh` |
| Chương trình đào tạo | `sch/w-locdsctdtsinhvien` | `filter.loai_chuong_trinh_dao_tao` giữ nguyên kiểu gốc, paging 500; `ten_chuong_trinh`, `ds_CTDT_hocky[].ds_CTDT_mon_hoc[]`, `ds_nganh_sinh_vien[]` |
| Loại môn tiên quyết | `rms/w-locdsloaitienquyet` | Body `""`; `gia_tri`/`mieu_ta`/`is_mac_dinh` hoặc `ma_loai`/`ten_loai` |
| Môn tiên quyết | `rms/w-locdsmontienquyet` | `loai_tien_quyet`, paging 40; `ds_mon_tien_quyet[]` (`ma_mon_dang_ky`, `ten_mon_dang_ky`, `ma_mon_yeu_cau`, `ten_mon_yeu_cau`, `he_dao_tao`, `nganh`, `khoi`), `total_items` |
| Danh mục môn nguyện vọng | `dkmh/w-locdsmonnguyenvong` | Body `{is_CVHT:false, additional:{paging:{limit:500,page:1}, ordering:[{name:"",order_type:""}]}}`; `ds_mon_hoc[]`, `ds_nhom_to[]`, `danh_sach_tiet_hoc[]`, `is_show_thoi_gian`, `is_bb_chon_nhomto` |
| Nguyện vọng đã đăng ký | `dkmh/w-locdsmonnguyenvongdadangky` | Body `""`; `ds_mon_nguyen_vong_dk[]`, cờ `is_trong_thoi_gian_dang_ky`, `is_chi_dk_mh`, `is_kiem_tra_ctdt` |
| Lưu nguyện vọng | `dkmh/w-luumonnguyenvong` | `{ma_mon_hoc, id_to_hoc, ly_do, ds_thu_tiet:[{thu,tiet_bd}]}` |
| Xoá nguyện vọng | `dkmh/w-xoamonnguyenvong?IDMonNguyenVong=<id>` | Body `""` |
| Danh sách phiếu nộp tiền | `rms/w-locdsphieunoptien` | `filter` rỗng, paging 100, ordering `hoc_ky`/`so_phieu_bao`; `ds_phieu_nop_tien[]` |
| Chi tiết phiếu nộp tiền | `rms/w-inchitietphieunoptien` | Body `{id_phieu_bao, sub:""}`; PDF base64 (chấp nhận `data` chuỗi hoặc object) |
| In phiếu nộp tiền | `rms/w-inphieunoptien` | Body `{filter:{id_phieu_bao, sub}, additional:{paging, ordering}}`; `sub` 1 BIDV, 2 Đông Á, 3 Nam Á, 4 Nông nghiệp; PDF base64 |
| Phân loại góp ý | `web/w-locdsphanloaiykien` | `filter.id = null`; `ds_phan_loai[]` |
| Danh sách góp ý | `web/w-locdsykien` | Lọc `is_noi_dung_tra_loi:true`, sắp `ngay_gui` giảm dần; `ds_y_kien[]` kèm `noi_dung_tra_loi`, `ngay_tra_loi` |
| Gửi góp ý | `web/w-luuykien` | Body `filter{id_phan_loai, chu_de, noi_dung, ma_nguoi_gui, ten_nguoi_gui, ngay_gui, is_noi_dung_tra_loi, is_danh_sach}`; `ngay_gui` dạng `yyyy-MM-dd'T'HH:mm:ss` |
| Thông tin BHYT | `sms/w-locthongtinbhytsinhvien` + `sms/w-locdanhmuchososinhvien` | Form BHYT, `ds_thong_tin_gd[]`; danh mục `ds_benh_vien[]`, `ds_muc_bh[]` |
| Lưu BHYT | `sms/w-capnhatbhytsinhvien` | `{ma_bhyt, id_benh_vien, ma_ho_gd, so_ho_khau, id_muc_bh, ds_thong_tin_gd[]}`; bắt buộc mã BHYT + bệnh viện |
| Lý lịch sinh viên | `sms/w-locthongtinhososinhvien?MaSV=<ma_sv>` | Body `""`; `thong_tin_sinh_vien`, cờ thời gian nhập học, danh sách field bắt buộc/ẩn/chỉ đọc/ghi chú |
| Lưu lý lịch | `sms/w-luuthongtinhososinhvien` | Payload phẳng theo field gốc + `is_save_all:true`, `ma_sinh_vien`, `image`, `imageCCCD`, `so_tien_chuyen_khoan`, `thong_tin_nhap_hoc` |
| Danh sách phiếu khảo sát | `zms/w-locdsformdanhgia` | `filter.hoc_ky = 0`, `is_english:false`…; gộp `ds_form_danh_gia[]` + `ds_form_chon_doi_tuong[]` theo form |
| Câu hỏi khảo sát | `zms/w-locdscauhoidanhgia` | `filter{is_english:true, id_form_danh_gia, id_ds_doi_tuong, id_ds_dap_vien}`, paging dùng key `pagin`; `ds_nhom_cau_hoi[]`, `ky_danh_gia`, `thong_tin_dap_vien` |
| Lưu câu trả lời khảo sát | `zms/w-luutraloidanhgia` | `filter{is_tieng_anh:true, id_form_danh_gia, id_ds_doi_tuong, id_ds_dap_vien}`, `ds_tra_loi:[{}, {thu_tu_cau_hoi, tra_loi_danh_gia, tra_loi_khac}]` |

**Cấu hình ẩn điểm** (`loai_setting`): `0` xem bình thường; `1` chưa hoàn thành đánh giá → chỉ báo lỗi,
không tải điểm; `2` tải điểm nhưng che điểm các môn của học kỳ đang đánh giá (không che điểm trung bình
kỳ); `3` che các môn có trong `ds_mon_hoc_chua_dgrl` (khớp `hoc_ky` + `ma_mon`, bỏ qua `nhom_to`); `4` che
toàn bộ điểm môn và các chỉ tiêu tổng kết kỳ. Điểm bị che hiển thị `-`, bỏ kết quả đạt/không đạt và điểm
thành phần.

**Thanh toán học phí**: chỉ cho chọn 1 phiếu; chặn khi ngoài `is_thoi_gian_hp` hoặc `thong_bao_hp` khác
rỗng; nếu `is_cho_nhap_so_tien` thì bắt buộc nhập số tiền > 0 và gửi `phai_thu` bằng số đã nhập. Khi
server trả `code 200` + `result` thì mở `url_bidv`; `code 500` + `!result` thì hiển thị `message`.

**Đăng ký môn học**: response có `is_choose = true` → hiện hộp thoại xác nhận với `message`; đồng ý thì
áp dụng luôn kết quả server đã trả (không gọi lại API); huỷ/đóng thì gọi lại API với `is_checked` ngược
lại để hoàn tác rồi tải lại danh sách. Các trường hợp khác hiển thị `thong_bao_loi` / `thong_bao_tien_quyet`
và tải lại danh sách khi thành công.

**Đăng ký cấp giấy chứng nhận (GCN)**:

- `sms/w-kiemtradkgcn` được gọi với body `""` và không ném lỗi khi `code 500`: `code 200` + `message`
  rỗng là đủ điều kiện; `code 200` + message khác rỗng hiển thị `str_hoan_thanh_dgrl` (nếu có); `code 500`
  + `message` hiển thị `message`; lỗi mạng hiển thị “không tìm thấy dữ liệu”. Lý do đăng ký bắt buộc khi cờ
  `is_show_ghi_chu_GCN` bật.
- Danh mục GCN: `id_GiayCN`, `ma_GiayCN`, `ten_GiayCN`, `ten_nhom_GiayCN`, `loai_gcn`, `le_phi`, `id_bodem_gcn`,
  `ds_thong_tin_bo_sung[]` (câu hỏi động, sắp theo `stt_gcnct`), `ghi_chu_GiayCN`, `ghi_chu_loi_nhan_sv`,
  `noi_nhan_GiayCN`, `is_batbuoc_fileminhchung`, `is_bang_diem`, `bang_diem_hoc_ky`, `loai_vang_lai` và
  `don_gia`/`thue_vat`/`so_tien_thue`/`id_loai_thu`. Phí đơn vị = `loai_vang_lai.don_gia`, fallback `don_gia`
  cấp ngoài rồi `le_phi`; thuế = `loai_vang_lai.so_tien_thue` hoặc `so_tien_thue`; phí dự kiến hiển thị =
  (đơn giá + thuế) × số lượng bảng điểm.
  Loại `is_bang_diem` yêu cầu số lượng 1–10; `bang_diem_hoc_ky` yêu cầu chọn `tu_hoc_ky <= den_hoc_ky`
  (học kỳ lấy từ `sch/w-locdshockytkbuser`).
- `loai_gcn == 2` cho phép nhập thông tin ngân hàng (`so_tien_de_nghi`, `ngan_hang`, `chi_nhanh`,
  `so_tai_khoan`, `ten_chu_tai_khoan`) khi chọn hình thức chuyển khoản; nộp trực tiếp xoá các trường này.
- Body `sms/w-savesvdkgcn`: `loai_gcn`, `id_GiayCN`, `id_GiayCN_SV` (`""` khi tạo mới), `id_bodem_gcn`,
  `danh_gia_dich_vu: 0`, `y_kien_nhan_xet: ""`, `dc_nhan_buudien: ""`, `ds_UpLoadAnhFileMinhChung: []`,
  `ds_thong_tin_bo_sung` (mảng object gốc đã cập nhật `noi_dung_tra_loi`), `so_luong_dk: 0`,
  `so_luong_bang_diem`, `ly_do_dk_gcn`, các cặp `filename_*`/`file_*` (minh chứng, thanh toán, thông tin;
  `file_*` là base64), `filename_thong_tin_pdf` (đổi đuôi `.doc`/`.docx` thành `.pdf`, `null` nếu không có),
  `file_thong_tin_pdf: null`, `le_phi`, `so_tien_de_nghi`, `ngan_hang`, `chi_nhanh`, `so_tai_khoan`,
  `ten_chu_tai_khoan`, `tu_hoc_ky`, `den_hoc_ky` (mã học kỳ dạng chuỗi). Thành công: `code 200` + có
  `data.ds_XuLyCN` → cập nhật danh sách, reset form, hiện `message`; `code 500` + `message` → lỗi; các
  trường hợp khác báo không lưu được và kiểm tra lại. Khi kiểm tra phía app: thiếu file minh chứng nếu
  `is_batbuoc_fileminhchung`; thiếu file thanh toán nếu `is_bang_diem`, phí > 0 và không thuộc luồng
  `is_thu_phi_vang_lai` có đơn giá vàng lai > 0.
- Danh sách GCN: `ds_XuLyCN[]` sắp theo `ngaydk` giảm dần; `trangthai` 0 đang chờ xử lý, 1 không duyệt,
  2 đang xử lý, 3 đã xử lý; hiển thị `ds_tien_do[]` (bỏ bước `is_mute`), `ds_phan_hoi[]`, `phanhoi`,
  `trang_thai_xu_ly` (HTML → văn bản thuần), `so_gcn`, `ngay_cap`, file, thông tin ngân hàng, câu hỏi bổ sung.
  Chỉ hiện nút xoá khi `trangthai == 0` và `id_GiayCN_SV` khác rỗng/`"0"`; xoá xong tải lại danh sách + danh mục.
- Tài liệu hướng dẫn: `URLFile` mở bằng trình duyệt, `FileBase64` được nạp làm `filename_thong_tin`/
  `file_thong_tin` khi gửi đăng ký (tên tệp lấy từ phần cuối `URLFile`).

**Điểm danh, rèn luyện sinh viên, kết quả tốt nghiệp**:

- **Điểm danh:** trạng thái `trangThaiDiemDanh` 0 Có mặt, 1 Vắng không phép, 2 Vắng có phép, 3 Vào trễ,
  4 Về sớm, 5 Chưa điểm danh; nếu `sch/w-locthongtintrangthaidiemdanh` trả tên khác thì ưu tiên tên từ
  danh mục. `thoi_gian_diem_danh` chỉ hiển thị khi `is_show_ngay_diem_danh = true` và field không nằm
  trong `ds_field_an` với `enable = false`.
- **Rèn luyện sinh viên:** chỉ cho sửa điểm tự đánh giá khi `is_ReadOnly = false` và cột
  `diem_tu_danh_gia` trong `ds_cot_diem_khong_hieu_chinh` không bị tắt (`enable` khác false); nếu danh
  sách cột rỗng thì mặc định cho sửa. Điểm nhập phải là số không âm và không vượt `diem_toi_da` của câu
  (bỏ trống được hiểu là 0 khi lưu). Ghi chú bị khoá khi `is_ReadOnly = true`. Body lưu giữ nguyên toàn bộ
  object `data` gốc (gồm `id_ket_qua_dgrl`, nhóm/câu hỏi, điểm CVHT/khoa/trường…) chỉ thay
  `diem_tu_danh_gia` và `ghi_chu_sv`. Chưa hỗ trợ upload file minh chứng (`is_up_load_file_minh_chung`).
- **Kết quả tốt nghiệp:** gọi endpoint với `is_tot_nghiep` tương ứng tab; `ds_mon_hoc_chua_dat`,
  `ds_ho_so_sinh_vien_con_thieu`, `ds_ho_so_sinh_vien_da_nop`, `ds_nhom_tu_chon` có thể là mảng chuỗi
  hoặc object; nếu `data` null (ví dụ `code 500`) thì hiển thị `thong_bao`/`message` thay vì ném lỗi.
  `ket_qua`, `xep_loai`, `diem_dieu_kien` có thể là chuỗi/số/boolean đều được chuyển thành văn bản.

### Luồng đăng nhập + OTP

1. `auth/login` → lưu token tạm, đánh dấu `otpPending = true` (chưa coi là đăng nhập xong).
2. `web/w-checkotp`:
   - HTTP 200 (body là chuỗi JSON `"otp"`, hoặc object có `code: 200`) → đăng nhập xong, đăng ký job
     poll và tải thông báo.
   - HTTP 412 (hoặc object `code: 412`) → gọi `otp/setup`; `code 200` → hiện màn hình OTP với email
     trong `data`.
3. `otp/validate/{code}` thành công → `otpPending = false`, đăng ký job poll, tải thông báo.
4. “Gửi lại mã” gọi lại `otp/setup`; “Quay lại đăng nhập” xoá phiên tạm.

---

## 4. Cách hoạt động của thông báo mới

- Sau khi đăng nhập, `NotificationWorker.schedule()` đăng ký unique periodic work
  `tnut-notification-poll`, chu kỳ 15 phút, ràng buộc `NetworkType.CONNECTED`, backoff luỹ thừa 30 giây,
  chính sách `KEEP` (không tạo trùng job).
- Mỗi lần chạy, worker lấy trang 1 (`limit = 50`) qua `PortalRepository` (tự refresh token nếu cần):
  - Nếu chưa “seed”: ghi toàn bộ id hiện có vào `seen_ids`, bật cờ `seeded`, **không bắn notification**.
  - Nếu đã seed: id nào không nằm trong `seen_ids` là thông báo mới → bắn notification → ghi nhận id.
  - `seen_ids` được giới hạn tối đa 1000 id để không phình bộ nhớ; khi vượt giới hạn, các id của lần
    ghi nhận mới nhất (trang 1) luôn được giữ lại, id cũ bị loại bớt trước.
- UI cũng gọi `recordSeen()` sau mỗi lần tải danh sách, nên thông báo người dùng đã thấy trong app sẽ
  không bị báo lại.
- Nếu refresh token hết hạn hoặc portal trả 412 (cần OTP) khi chạy nền: worker không thể nhập OTP, nên
  **xoá phiên** và dừng thông báo cho tới khi người dùng đăng nhập lại. Lần mở app kế tiếp sẽ thấy màn
  hình đăng nhập kèm thông báo phiên hết hạn.
- Kênh thông báo: id `tnut_notifications`, tên “Thông báo TNUT”, độ ưu tiên `IMPORTANCE_HIGH`.
- Android 13 (API 33) trở lên cần quyền `POST_NOTIFICATIONS`. Nếu quyền đang tắt, app vẫn tải thông báo
  bình thường nhưng không bắn notification; người dùng bật lại bằng banner “Bật” trong ứng dụng.

**Lưu ý về độ trễ:** WorkManager là cơ chế tiết kiệm pin của hệ thống nên thời điểm chạy thực tế có thể
trễ hơn 15 phút, đặc biệt khi máy vào Doze hoặc nhà sản xuất tối ưu pin mạnh. Đây không phải push
real-time từ server; ứng dụng không có backend riêng.

### Nhắc lịch tự động từ thông báo

- **Nguồn dữ liệu:** chỉ đọc nội dung HTML của thông báo, không có endpoint riêng cho hạn chót. Bộ đọc
  `NotificationDeadlines` tìm khoảng ngày dạng “từ 10/12/2026 đến 14/12/2026” (chấp nhận `từ ngày`,
  `đến/tới/–/-`, dấu `/` hoặc `.`). Nếu không có khoảng ngày, chỉ lấy ngày duy nhất khi câu chứa từ khoá
  `hạn`, `hết hạn`, `hạn chót`, `chậm nhất`, `deadline`, `trước ngày`; khi đó ngày bắt đầu = ngày kết thúc.
- **Lọc:** bỏ qua thông báo không đọc được ngày hoặc có ngày kết thúc **trước hôm nay**. Thông báo đã bắt
  đầu từ trước nhưng còn hạn vẫn được thêm, với ngày bắt đầu kéo về hôm nay.
- **Sự kiện:** tiêu đề `[TNUT] <tiêu đề thông báo>`, mô tả là nội dung đã chuyển thành văn bản thuần kèm
  nguồn portal; sự kiện **cả ngày** từ ngày bắt đầu tới hết ngày kết thúc.
- **Nhắc:** một nhắc `METHOD_ALERT` trước ngày kết thúc **1 ngày**. Vì `CalendarContract` tính số phút từ
  lúc bắt đầu sự kiện, app quy đổi thành `(ngày kết thúc − 1) − ngày bắt đầu` (ví dụ 10–14/12 → 4320 phút;
  sự kiện 1 ngày → 1440 phút).
- **Lịch đích:** ưu tiên lịch đang hiển thị/đồng bộ và cho phép ghi (tài khoản Google hoặc lịch có
  `ACCOUNT_TYPE` khác `LOCAL`); nếu máy chưa có lịch nào, app tạo lịch cục bộ tên **TNUT** màu `#1447A6`.
  Không dùng cột `IS_PRIMARY` vì một số provider AOSP báo lỗi cột không tồn tại.
- **Chống trùng:** id thông báo đã thêm lưu trong `SharedPreferences` `calendar_reminders` (khóa
  `synced_ids`, kèm `enabled`, `last_sync_at`). Mỗi thông báo chỉ được thêm một lần dù thông báo xuất hiện
  lại ở nhiều trang hoặc worker chạy lặp.
- **Thời điểm chạy:** sau mỗi lần tải/làm mới/tải thêm thông báo, sau mỗi vòng poll nền và khi người dùng bấm
  “Đồng bộ ngay”. Chỉ chạy khi công tắc đang bật và đã được cấp cả `READ_CALENDAR` lẫn `WRITE_CALENDAR`.
- **Giao diện:** biểu tượng lịch trên thanh tiêu đề tab Thông báo mở hộp thoại cấu hình (công tắc, số nhắc
  đã thêm, nút “Đồng bộ ngay”, “Cấp quyền lịch”, “Đóng”). Khi chưa bật hoặc thiếu quyền, tab hiển thị banner
  mời bật; quyền được xin bằng hộp thoại hệ thống và trạng thái được cập nhật lại khi quay về app.

### Nhắc lịch thi trước 1 ngày

- **Nguồn dữ liệu:** danh sách lịch thi (cuối kỳ và giữa kỳ, kể cả lịch hoàn thi) đã cache trên máy do
  màn Lịch thi hoặc worker nền tải về. `ExamReminderPlanner` (thuần JVM) đọc ngày thi `dd/MM/yyyy`, giờ thi
  và thời lượng (`so_phut`, mặc định 90 phút).
- **Sự kiện:** mỗi môn thi còn hạn (từ hôm nay trở đi) là một sự kiện tiêu đề `[TNUT] Lịch thi: <môn>`
  vào đúng ngày/giờ thi (nếu không có giờ thì sự kiện cả ngày), mô tả kèm mã môn, phòng, địa điểm, giờ,
  số báo danh, hình thức và ghi chú dự thi.
- **Nhắc:** một nhắc `METHOD_ALERT` trước **1 ngày** (1440 phút) qua `CalendarReminderSync.syncExams`.
  Chống trùng bằng id ổn định `exam:<mã môn>|<ngày>|<giờ>|<phòng>|<nhóm thi>` lưu chung `synced_ids`.
- **Thời điểm chạy:** sau khi tải lịch thi, sau mỗi vòng worker nền (12 giờ, có mạng), trong vòng poll
  15 phút từ cache lịch thi và khi bấm “Đồng bộ ngay” — chỉ khi công tắc đồng bộ lịch đang bật và có quyền.

---

## 5. Bảo mật và quyền riêng tư

- Chỉ lưu token, `idpc`, tên người dùng, trạng thái đồng bộ và cache (thông báo, thời khóa biểu, lịch thi,
  thông tin lý lịch sinh viên) trong `EncryptedSharedPreferences` (`AES256_SIV` cho khoá, `AES256_GCM`
  cho giá trị, khoá chính trong Android Keystore). **Không lưu mật khẩu.** Cache TKB/lịch thi/lý lịch bị
  xoá khi đăng xuất hoặc phiên hết hạn.
- Quyền `READ_CALENDAR`/`WRITE_CALENDAR` chỉ dùng để thêm sự kiện nhắc hạn và kiểm tra lịch có thể ghi;
  ứng dụng không đọc hay tải nội dung lịch cá nhân lên máy chủ.
- `android:allowBackup="false"` để token mã hoá không bị sao lưu/khôi phục sang thiết bị khác.
- `usesCleartextTraffic="false"` – chỉ gọi HTTPS tới `portal.tnut.edu.vn`.
- `networkSecurityConfig` (`res/xml/network_security_config.xml`): mặc định chỉ tin CA hệ thống; riêng miền
  `tnut.edu.vn` tin thêm CA gốc **GlobalSign Root R46** đóng gói trong `res/raw/globalsign_root_r46.pem`
  (vẫn giữ CA hệ thống). Lý do: portal dùng chuỗi `*.tnut.edu.vn` ← `GlobalSign GCC R46 AlphaSSL CA 2025`
  ← `GlobalSign Root R46`; một số máy Android 13 (vd. Samsung SM-A715F) chỉ có R46 trong CA store của APEX
  Conscrypt mà không có trong `/system/etc/security/cacerts`, khiến TrustManager của app báo
  “Trust anchor for certification path not found” dù Chrome vẫn mở được portal. Không tắt xác thực TLS.
- Bản **debug** ghi log raw JSON của endpoint `web/w-locdsthongbao` (`BuildConfig.LOG_RAW_NOTIFICATIONS`),
  phản hồi của `auth/login`/OTP (`BuildConfig.LOG_RAW_AUTH`) và phản hồi các endpoint tiện ích sinh viên
  (`BuildConfig.LOG_RAW_FEATURES`) với tag `TnutPortal` để đối chiếu field khi cần. Không log request đăng
  nhập, không log mật khẩu; `access_token`/`refresh_token` trong log được che bằng `***`, log bị cắt tối đa
  2000 ký tự. Bản **release** tắt hoàn toàn các log này, bật R8 + thu gọn tài nguyên.
- Khi đăng xuất, app xoá token và cache trên thiết bị; chưa gọi endpoint thu hồi token phía server (chưa
  xác nhận được endpoint này từ portal web).

Xem log raw (chỉ bản debug):

```powershell
adb logcat -s TnutPortal:D
```

---

## 6. Mở, build và chạy

### Yêu cầu

- Android Studio có hỗ trợ AGP 9.5.3 (bản cài đặt hiện tại dùng JBR 25).
- Android SDK Platform **37.1** (AGP sẽ tự tải nếu thiếu và đã chấp nhận license), Build-Tools 36.0.0.
- Thiết bị/emulator Android 8.0 (API 26) trở lên. Dự án đã cấu hình sẵn `local.properties` trỏ tới
  `C:\Users\Administrator\AppData\Local\Android\Sdk` trên máy hiện tại; máy khác chỉ cần mở project và để
  Android Studio tạo lại `local.properties`.

### Android Studio

1. `File > Open…` chọn thư mục dự án.
2. Đợi Gradle Sync (dùng Gradle Wrapper 9.9.4, AGP 9.5.3, Kotlin/Compose plugin 2.4.21, Compose BOM
   2026.12.00).
3. Chọn AVD `Medium_Phone_API_37.0` (hoặc thiết bị thật) rồi bấm **Run**.

### Dòng lệnh (Windows)

Dự án hiện nằm tại `D:\adroi` (đường dẫn ASCII), chạy trực tiếp:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleRelease
```

Nếu sao chép dự án vào thư mục có dấu tiếng Việt, trên Windows `gradlew.bat` có thể báo
`Unable to access jarfile …` và task test báo `ClassNotFoundException` do Gradle xử lý classpath qua
code page hệ thống (Gradle issues #30304, #30391). Khi đó ánh xạ một ổ đĩa ASCII bằng `subst` rồi chạy
từ đó (không cần quyền admin, không di chuyển project), ví dụ:

```powershell
subst T: "C:\đường\dẫn\có dấu"
T:\gradlew.bat assembleDebug
# Khi không cần nữa: subst T: /D
```

### Kết quả build (đã chạy thực tế trên máy hiện tại)

| Task | Kết quả | Đầu ra |
|---|---|---|
| `:app:assembleDebug` | BUILD SUCCESSFUL | `app/build/outputs/apk/debug/app-debug.apk` (~22.2 MB) |
| `:app:testDebugUnitTest` | BUILD SUCCESSFUL – **126/126 test pass** | `app/build/reports/tests/testDebugUnitTest/index.html` |
| `:app:assembleRelease` | BUILD SUCCESSFUL (R8 + shrink resources + lint vital) | `app/build/outputs/apk/release/app-release-unsigned.apk` (~2.3 MB) |

APK release đang **chưa ký** (dùng để kiểm tra R8). Muốn phát hành, tạo keystore và thêm `signingConfigs`
release trong `app/build.gradle.kts` hoặc dùng `Build > Generate Signed App Bundle / APK…` của Android Studio.

---

## 7. Kiểm thử

126 unit test JUnit 4 (chạy trên JVM, không cần thiết bị) nằm trong `app/src/test/...`:

- **`ModelsTest` (13 test):** parse payload `ds_thong_bao`, thiếu danh sách → rỗng, serialize body lấy
  thông báo / đánh dấu đã đọc với `null`, chọn `displayName` với các fallback `FullName`/`name`/`userName`,
  `PortalJson.gson` chấp nhận `roles` dạng mảng, `idpc` dạng số, `error` dạng boolean, `code` dạng chuỗi,
  cờ `is_da_doc`/`is_phai_xem` dạng 0/1 và id dạng số, `result` dạng số/chuỗi, payload `auth/login` thật
  (field `name`, `code: "200"`, `result: "true"`), body `"otp"` của `w-checkotp`; từ chối JSON không phải
  object.
- **`PortalRepositoryTest` (27 test):** field gửi lên khi login, lỗi login (message trong error body / mặc
  định), xoá phiên cũ trước khi login, `checkOtp` HTTP 200/412/401, body `"otp"`, object `code` 200/412/401/500,
  `setupOtp` 200/499/401 “No Email”, `validateOtp` đúng/sai, refresh khi body `code: 401` hoặc message
  `expired`/`loggedoff`, refresh thất bại, 401 sau khi refresh, 412 → `OtpRequiredException`, lỗi nghiệp vụ,
  thiếu `data`, `markRead` + refresh, cache round-trip và JSON hỏng.
- **`SessionStoreTest` (6 test):** điều kiện `isLoggedIn`, seed lần đầu, gộp id, giới hạn 1000 id, giữ field
  cũ khi refresh chỉ trả `access_token`, `clearAuth` reset trạng thái đồng bộ.
- **`CalendarReminderTest` (10 test):** đọc khoảng ngày “từ … đến …” (kể cả `từ ngày`), ngày đơn chỉ khi có
  từ khoá hạn chót, bỏ nội dung không có hạn hoặc khoảng ngày bị đảo ngược, bỏ thông báo đã hết hạn, kéo
  ngày bắt đầu về hôm nay, bỏ id đã đồng bộ, tiêu đề mặc định “Thông báo TNUT”; lập nhắc lịch thi (bỏ môn
  quá khứ/đã đồng bộ/thiếu ngày, tiêu đề, phòng, số báo danh, giờ thi), chuẩn hoá giờ thi và quy tắc tuần
  bắt đầu từ thứ 2 (`TimetableWeekPolicy`, đọc ngày portal).
- **`FeatureRepositoryTest` (70 test):** parse học kỳ (số/chuỗi), TKB tuần + buổi học, TKB học kỳ dạng
  danh sách phẳng/bọc object, lịch thi + hoàn thi
  + ghi chú, tổng hợp/chi tiết học phí + phiếu báo + ngân hàng, hóa đơn (Viettel/VNPT/DreamSoft/Wintech/MISA)
  và phân trang/tìm kiếm, điểm ở cả 5 chế độ ẩn điểm 0–4, nhóm tổ + môn đã đăng ký, kết quả đăng ký
  (`is_choose`, `thong_bao_tien_quyet`, `id_to_hoc_xoa`), tạo thanh toán kèm số tiền tuỳ chọn, refresh token
  khi HTTP 401 hoặc `code: 401` trong body, và 412 → yêu cầu OTP; điều kiện đăng ký GCN (cho phép,
  `str_hoan_thanh_dgrl`, `code 500`), danh mục GCN + cờ + câu hỏi bổ sung sắp xếp, danh sách GCN sắp xếp +
  nhãn trạng thái + quyền xoá, payload lưu GCN (ngân hàng, học kỳ, tệp, câu trả lời bổ sung), lưu GCN lỗi
  `code 500`/thiếu `ds_XuLyCN`, xoá GCN, tài liệu hướng dẫn GCN; điểm danh (trạng thái, mảng trực tiếp,
  field ẩn, fallback khi API trạng thái lỗi), rèn luyện (nhóm/câu hỏi, quyền sửa theo `is_ReadOnly`/cột ẩn,
  giữ nguyên payload gốc khi lưu + `ghi_chu_sv`), học kỳ rèn luyện linh hoạt, kết quả tốt nghiệp cả hai
  tab + `code 500`, và danh sách KTX đã đăng ký (query `MaDTKTX`, body rỗng `""`, field `id_don_ktx`/
  `trang_thai_don`/`tu_ngay_lt`…); danh mục + chi tiết chương trình đào tạo (giữ kiểu gốc của loại chương
  trình), loại + môn tiên quyết, danh mục/đã đăng ký/lưu/xoá nguyện vọng, phiếu nộp tiền + giải mã PDF base64
  (chi tiết và in theo ngân hàng), phân loại/danh sách/gửi góp ý, BHYT (template + danh mục + body lưu, lọc
  thành viên rỗng), lý lịch (quy tắc field ẩn/bắt buộc/chỉ đọc/ghi chú + body lưu bỏ field loại trừ, giữ kiểu
  gốc), khảo sát (gộp form + đối tượng, key `pagin`, body lưu bắt đầu bằng `{}`), cache offline TKB (giữ
  tuần hiện tại, cắt tuần cũ, hết hạn khi sang thứ 2, tự tải lại tuần mới), cache lịch thi + lý lịch,
  JSON hỏng trả `null`, tải lịch thi cho nhắc lịch, và `businessError`/`normalizeDdMmYyyy`.

Ngoài ra đã kiểm tra trên emulator API 37 với tài khoản TNUT thật: `auth/login` trả HTTP 200 (`access_token`,
`refresh_token`, `userName: "K235480106039"`, `name: "Trần Tùng Lâm"`, `roles: "SINHVIEN"`, `code: "200"`,
`result: "true"`), sau đó `web/w-checkotp` trả HTTP 200 với body là chuỗi JSON `"otp"` (không phải object).
Với tài khoản/mật khẩu sai, portal trả HTTP 400 kèm message “Đăng nhập không thành công. Vui lòng kiểm tra
tên đăng nhập và mật khẩu.” và app hiển thị đúng message này trong banner lỗi.

Trên máy thật Samsung SM-A715F (Android 13), sau khi thêm `networkSecurityConfig` tin CA gốc GlobalSign Root R46
(xem mục 5), đăng nhập thử với tài khoản giả đã nhận HTTP 400 + message sai tài khoản/mật khẩu từ portal thay vì
lỗi “Không kết nối được tới portal…”, logcat không còn `Trust anchor for certification path not found`.

Sáu tính năng sinh viên đã có từ trước cũng đã được mở bằng tài khoản thật trên emulator (riêng Giấy
chứng nhận mới được kiểm thử bằng dữ liệu mẫu và chưa thử với tài khoản thật):

- **TKB:** tự chọn đúng học kỳ hiện tại (20262) và tuần hiện tại, hiển thị đúng môn/tiết/phòng/giảng viên,
  gắn nhãn “Hôm nay” cho buổi học trong ngày.
- **Lịch thi:** tải đúng danh sách học kỳ; học kỳ 20262 chưa có lịch thi nên hiện trạng thái rỗng.
- **Học phí:** tổng hợp 14 học kỳ, chọn học kỳ xem được chi tiết từng môn (số TC, đơn giá, phải thu).
  Hộp thoại thanh toán hiển thị đúng thông báo ngoài thời gian đóng học phí do portal trả về.
- **Hóa đơn điện tử:** tải 11 hóa đơn VNPT (2 trang, 10 hóa đơn/trang); tải PDF nhận chuỗi base64, lưu vào
  `cacheDir/invoices` và mở được bằng ứng dụng đọc PDF của máy.
- **Xem điểm:** đọc đúng học kỳ và bảng điểm; học kỳ đang học hiện `-` cho các cột chưa có điểm.
- **Đăng ký môn học:** tải 1484 nhóm tổ, tab “Đã đăng ký” hiện 6 môn/15 TC, nút đăng ký/huỷ bị vô hiệu
  khi ngoài thời gian đăng ký kèm ghi chú của trường.

Trong quá trình kiểm tra thực tế đã sửa hai lỗi phát hiện trên dữ liệu thật: trùng khoá `LazyColumn` khi
nhiều học kỳ cùng `ten_nhom_ct` (“Thu Học Phí”), và tiêu đề thẻ học phí ưu tiên `ten_nhom_ct` thay vì
`ten_hoc_ky`. Các endpoint còn lại được kiểm thử bằng dữ liệu mẫu; cấu trúc response có thể khác giữa các
tài khoản/học kỳ (xem mục 8).

Nhắc lịch đã được kiểm tra trên emulator API 37: bật công tắc, cấp quyền và đồng bộ thử với thông báo mẫu
tạo đúng lịch cục bộ `TNUT`, sự kiện cả ngày và nhắc 4320 phút (khoảng 4 ngày) / 1440 phút (1 ngày), đồng
thời không thêm lại khi đồng bộ lặp. Với 40 thông báo thật hiện có, tất cả mốc đã hết hạn trước 16/12/2026
nên lần đồng bộ thật thêm 0 sự kiện — đúng với quy tắc chỉ thêm mốc còn hạn.

### Xem trước giao diện không cần đăng nhập (chỉ bản debug)

`app/src/debug/.../FeaturePreviewActivity.kt` dựng từng màn hình tiện ích bằng dữ liệu mẫu để kiểm tra
bố cục khi chưa có tài khoản. Activity này chỉ nằm trong source set `debug` nên **không có** trong APK release:

```powershell
adb shell am start -n vn.edu.dhcnthainguyen/.debug.FeaturePreviewActivity --es route grades
# route: home | timetable | exams | tuition | payment | invoices | grades | registration | certificates | more
```

---

## 8. Giới hạn và điều cần lưu ý

- **Thông báo:** đăng nhập, danh sách thông báo, đánh dấu đã đọc và phiên chạy nền đã chạy được với tài
  khoản thật. Thông báo đẩy là kiểm tra định kỳ 15 phút nên không tức thời. Tên endpoint, cấu trúc request,
  tên field thông báo và luồng OTP được đối chiếu từ bundle JavaScript của portal web. Nếu portal đổi API
  hoặc trả field khác, cần chỉnh `Models.kt` / `PortalApi.kt` / `PortalRepository.kt`; `LoginResponse` và
  `NotificationItem` được đọc thủ công trong `PortalJson.kt` để không vỡ khi portal trả `roles` dạng mảng,
  `idpc` dạng số hay cờ boolean dạng 0/1. Bản debug có log raw `TnutPortal` để đối chiếu nhanh.
- **Chứng thư TLS:** `portal.tnut.edu.vn` đang dùng chuỗi GlobalSign Root R46 (xem mục 5). Nếu nhà trường đổi
  sang CA khác, cần cập nhật `res/raw/globalsign_root_r46.pem` / `res/xml/network_security_config.xml` (hoặc
  bỏ CA gốc đóng gói khi máy đã có CA mới trong kho hệ thống) rồi phát hành bản mới.
- Chưa có backend push (FCM): thông báo mới được phát hiện theo chu kỳ 15 phút khi app còn phiên hợp lệ,
  không tức thời và có thể bị hệ thống hoãn vì tối ưu pin. Người dùng nên cho phép ứng dụng chạy nền.
- Sáu tính năng sinh viên đã có từ trước được đối chiếu tĩnh với bundle JavaScript của portal, kiểm thử bằng dữ liệu
  mẫu và mở thử bằng tài khoản thật (TKB, lịch thi, học phí + chi tiết, hóa đơn + tải PDF, điểm, đăng ký
  môn học). Tuy nhiên một số trạng thái chưa gặp trên tài khoản thử nghiệm: thanh toán thành công (đang
  ngoài thời gian đóng), hóa đơn Viettel/DreamSoft/Wintech/MISA, các chế độ ẩn điểm 1–4, xác nhận
  `is_choose` khi đăng ký môn. Khi gặp, xem log bằng `adb logcat -s TnutPortal:D` (bản debug in nhãn
  endpoint + `code` + JSON cắt ngắn) để chỉnh parser. Các endpoint có thể đổi theo cấu hình trường.
- Portal có thể trả thông điệp dạng mã hằng (ví dụ `NGOAI_THOI_GIAN_CHO_PHEP_DONG_HP`); app đổi một số mã
  đã biết sang câu tiếng Việt và giữ nguyên văn với mã chưa biết.
- Hóa đơn Viettel/VNPT/DreamSoft được lưu PDF trong `cacheDir/invoices` và mở bằng ứng dụng đọc PDF có sẵn
  trên máy; nếu chưa có ứng dụng đọc PDF, app báo lỗi thay vì mở. Wintech/MISA mở liên kết trong trình duyệt
  nên cần mạng và có thể yêu cầu đăng nhập lại trên trang nhà cung cấp.
- Thanh toán học phí chỉ tạo giao dịch và mở trang ngân hàng; ứng dụng **không nhập/thu thập thông tin thẻ**.
  Số tiền và ngân hàng do người dùng chọn, sau đó xử lý trên cổng thanh toán của trường/ngân hàng.
- Ở chế độ ẩn điểm 2, nếu không lấy được học kỳ đang đánh giá, app ẩn điểm tất cả môn (giữ chỉ tiêu tổng
  kết kỳ) để tránh hiển thị nhầm điểm chưa được phép xem.
- Ứng dụng chỉ **đọc** thông báo, đánh dấu đã đọc và mở portal trên trình duyệt; chưa gửi phản hồi
  (`phan_hoi`) hay đính kèm tệp, chưa mở đúng URL của từng thông báo trên web (chỉ mở trang chủ portal).
- **Bản 1.7.0** thêm cache offline TKB/lịch thi/lý lịch, tự xoá và tải lại TKB khi sang tuần mới (thứ 2),
  nhắc lịch thi trước 1 ngày, bỏ mục “Thông báo mới nhất” khỏi Trang chủ; đã kiểm thử bằng unit test
  (126/126 pass), chưa thử lại luồng cache/đầu tuần/nhắc lịch thi trên thiết bị thật.
- **8 chức năng bổ sung ở bản 1.6.0** (CTĐT, môn tiên quyết, nguyện vọng, các khoản đóng nộp, gửi ý kiến,
  BHYT, lý lịch, khảo sát đánh giá) đã được đối chiếu tĩnh với bundle JavaScript của portal và kiểm thử bằng
  dữ liệu mẫu (117/117 unit test pass lúc phát hành). PDF phiếu nộp tiền lưu trong `cacheDir/payments` và cần ứng dụng đọc PDF
  trên máy; form gửi dữ liệu lên portal có thể thay đổi theo cấu hình trường, khi gặp lỗi nên xem log debug
  `TnutPortal` để chỉnh parser trong `FeatureModels.kt`.
- **Giấy chứng nhận:** các endpoint GCN được đối chiếu từ bundle JavaScript của portal và kiểm thử bằng dữ
  liệu mẫu; chưa thử gửi đăng ký/xoá thật với tài khoản sinh viên trên portal. Bản đầu **chưa hỗ trợ**:
  sửa đăng ký đã tạo, in GCN (`report/w-ingiaycnsv`), ký số (`sms/w-locdskysogcn`, `sms/w-luufilekyso`) và
  thanh toán trực tuyến qua EduBill (`edubill/w-dongbophieuthuvanglai`, `kiemtraphieuthudon1cua`). Khi luồng
  `is_thu_phi_vang_lai` bật, app vẫn cho tải chứng từ thanh toán thủ công thay vì mở cổng thanh toán. Tệp
  đính kèm được đọc toàn bộ vào bộ nhớ và gửi base64 (giới hạn 5 MB/tệp, không có ảnh thu nhỏ). Nếu portal đổi
  cấu trúc `ds_GiayCN`/`ds_XuLyCN`, chỉnh parser trong `FeatureModels.kt`.
- **Nhắc lịch:** với thông báo, app chỉ đọc được mốc ngày nằm trong nội dung; thông báo không ghi ngày hoặc
  ghi ngày theo định dạng khác sẽ bị bỏ qua. Với lịch thi, môn thi không có ngày hợp lệ hoặc đã qua sẽ được
  bỏ qua; môn có giờ thi tạo sự kiện theo giờ, không có giờ thì cả ngày. Mỗi thông báo/môn thi chỉ tạo một
  sự kiện/nhắc, không có màn hình xem lại hay xoá nhắc đã tạo (xoá trực tiếp trong ứng dụng lịch). Nếu
  người dùng xoá sự kiện trong lịch, app vẫn coi id đó đã đồng bộ nên không thêm lại; muốn thêm lại phải xoá
  dữ liệu ứng dụng.
- **Cache offline:** TKB chỉ cache học kỳ đang xem và dữ liệu từ đầu tuần hiện tại (tuần cũ tự xoá khi sang
  thứ 2); lịch thi cache bộ học kỳ/loại thi gần nhất; lý lịch cache bản tải gần nhất. Khi mất mạng, màn hình
  vẫn hiển thị dữ liệu cache kèm banner lỗi thay vì màn hình lỗi; đổi sang học kỳ khác chưa cache cần có mạng.
  Worker nền chạy khoảng 12 giờ/lần và có thể bị hệ thống hoãn như mọi tác vụ WorkManager.
- Nội dung HTML được chuyển thành văn bản thuần (không hiển thị ảnh/bảng/biểu mẫu trong thông báo).
- Form đăng nhập dùng `OutlinedTextField` + `PasswordVisualTransformation` (Compose 1.13.1 đánh dấu
  `VisualTransformation` là deprecated và gợi ý `BasicSecureTextField`/`OutlinedSecureTextField`; API cũ
  vẫn hoạt động bình thường, chỉ có cảnh báo biên dịch và có thể chuyển sang `OutlinedSecureTextField` sau).
- Đổi mật khẩu trên portal có thể làm refresh token cũ mất hiệu lực; khi đó app tự đăng xuất và yêu cầu
  đăng nhập lại.

---

## 9. Công nghệ và phiên bản

| Thành phần | Phiên bản |
|---|---|
| Android Gradle Plugin | 9.5.3 (Kotlin tích hợp sẵn, không áp dụng `org.jetbrains.kotlin.android`) |
| Gradle Wrapper | 9.9.4 |
| Kotlin + Compose Compiler Plugin | 2.4.21 |
| Compose BOM | 2026.12.00 (Compose UI/Foundation 1.13.1, Material3 1.5.0) |
| Compose Material Icons | core + extended (theo BOM; R8 tự loại icon không dùng ở bản release) |
| core-ktx / Lifecycle / Activity Compose | 1.19.1 / 2.11.1 / 1.13.0 |
| WorkManager / Security Crypto | 2.12.0 / 1.1.0 |
| Coroutines | 1.11.0 |
| Retrofit / Converter Gson / OkHttp | 2.12.0 / 2.12.0 / 4.12.0 |
| JUnit | 4.13.2 |
| Java bytecode target | 17 (JBR 25 của Android Studio dùng để build) |
