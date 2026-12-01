# PHỤ LỤC. TÁI LẬP THỰC NGHIỆM

## A. Thuật toán Kết thúc rút gọn

Giả mã dưới đây trình bày đường GPS chính. Mã thực tế cũng xử lý các job cảm biến, Beacon và lưu trạng thái khôi phục. Chương 2 liên kết trình tự này với đoạn Kotlin trích từ Git.

{{literal:Khi nhận Finish: /    Đặt cờ finishing và lưu endTime /    Hoàn tất stopLocationInput để đóng kênh /    Chờ restoreJob và locationJob hoàn tất /    Nếu có lỗi ghi GPS: lưu dấu vết và bỏ nhánh báo thành công /    Tổng hợp từ Room và cập nhật kết quả cuối /    Xóa trạng thái phục hồi rồi phát activityFinished /    Dọn tài nguyên của service}}

Mẫu đến sau close nhận kết quả kênh đóng. Khi hết phần tử, collector kết thúc. Điều kiện kiểm thử là tín hiệu hoàn tất chỉ xuất hiện sau khi đủ điểm và số liệu khớp tuyến Room. Hủy giữ bước đợi trước khi xóa activity.

## B. Cấu hình và lệnh tái lập

Checkout mốc 6d9433f. Khởi động emulator API 36.1, mở khóa và lấy serial bằng adb devices -l. Dùng JDK tương thích AGP. Tạo APK debug và APK kiểm thử. Script tự cài APK nếu chưa dùng -SkipInstall.

{{literal:.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest / $bench = '.\docs\gps-optimization\run-gps-benchmark.ps1' / $dir = 'app/build/gps-research/doi-chung-moi' / & $bench -Device emulator-5562 -Mode Compare -Repeats 3 -Output $dir / & $bench -Device emulator-5562 -Mode Compare -RoutePoints 1200 -Repeats 2 -Output $dir / & $bench -Device emulator-5562 -Mode Frequency -Repeats 3 -Points 12 / & $bench -Device emulator-5562 -Mode Long -Minutes 30 / & $bench -Device emulator-5562 -Mode Long -Minutes 60}}

Giữ nguyên AVD, chế độ đồ họa và APK trong các ca so sánh. Chạy từng lượt, lưu instrumentation log, thu CPU/PSS trực tiếp để tránh log vòng ghi đè mẫu đầu. Giữ máy chủ thức trong phiên dài. Ghi lý do nếu thời gian Android và thời gian instrumentation chênh bất thường. Dùng summarize-gps-benchmark.ps1 trên thư mục từng nhóm kết quả để tính lại phân vị.

Để chạy hồi quy, chọn com.example.runtracker.GpsStopIntegrationTest và GpsPipelineBenchmarkTest#compareRouteReadWithoutMap với runner com.example.runtracker.test/com.example.runtracker.RunTrackerTestRunner. Đọc kết quả OK và số ca, đối chiếu nội dung kiểm thử. Cùng dữ liệu và điều kiện là yêu cầu khi so sánh. Lưu cả thứ tự lượt và số mẫu.

## C. Dấu vết kiểm tra số liệu

{{table:A.1|Tệp dữ liệu và nội dung}}
| Tệp hoặc nhóm | Nội dung |
| --- | --- |
| baseline-long.csv, projected-long.csv | Mẫu theo cỡ tuyến ở lượt chính lịch sử |
| evaluation-samples.csv, evaluation-summary.csv | Mẫu thô và phân vị của 22 lượt so sánh, 6 lượt đổi nhịp |
| evaluation-runs.txt | Tổng hợp lượt, thời gian, lưu, từ chối, CPU/PSS và FrameMetrics |
| real-time-30m.csv, real-time-60m.csv | Mẫu độ trễ các phiên dài |
| real-time-*-resources.csv và *-summary.txt | Tài nguyên lấy mẫu và tổng kết |
| docs/report/evidence.md | Dòng log chọn, nguồn và kiểm thử |
{{note:Tệp CSV và script nằm trong docs/gps-optimization tại [16, 17].}}

Xem mã LocationClient, LocationTrackingService, GpsTrackFilter, ActivityDao và TrackingViewModel ở mốc [16]. Benchmark nằm dưới app/src/androidTest. Báo cáo nguồn và script dựng hình nằm trong docs/report của nhánh làm việc.

## D. Hạng mục cần bổ sung

Điền nhóm, lớp và sinh viên trên trang bìa. Các phép đo bằng điện thoại vật lý, profiler và xác định thời điểm frame xuất hiện còn ngoài kết quả đã kiểm chứng. Để thêm minh chứng, chạy đúng APK và kịch bản đã khai báo, chụp khi tuyến tổng hợp xuất hiện, lưu kèm model thiết bị hoặc emulator và mốc Git. Giữ ảnh cá nhân và tọa độ riêng tư ngoài bản công bố.
