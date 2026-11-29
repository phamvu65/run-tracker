# Chạy benchmark tuyến GPS trên Android

Bài đo nằm trong `GpsPipelineBenchmarkTest`. Dùng GPS tổng hợp, foreground service, Room lưu đĩa, TrackingViewModel và TrackingMap của RunTracker. Chế độ tuyến dài tải trước các điểm tương đương phiên 30, 60 hoặc 120 phút rồi phát 24 điểm mới ở nhịp 3 giây. Bốn điểm đầu của mỗi lượt chỉ dùng để làm nóng đường xử lý.

Chạy trên một emulator thử nghiệm đã khởi động. Thay `emulator-5562` nếu ADB liệt kê mã khác.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb -s emulator-5562 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5562 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5562 shell am instrument -w -e class com.example.runtracker.GpsPipelineBenchmarkTest com.example.runtracker.test/com.example.runtracker.RunTrackerTestRunner
adb -s emulator-5562 logcat -d -v raw -s GpsBenchmark:I GpsBenchmarkSamples:I
```

`GpsBenchmark` ghi p50, p95 và tổng số lượt thao tác. `GpsBenchmarkSamples` ghi các mẫu dạng CSV, dùng nano giây cho thời lượng. Phần tuyến dài được nạp trước bằng DAO để tách kích thước tuyến khỏi thời lượng chạy. Chỉ 24 điểm mới đi qua service trong mỗi ca. Dùng cùng bài đo, cấu hình emulator và số lần lặp cho mọi bản so sánh.

Mốc trước append gồm thời gian chờ hàng đợi và xử lý trước repository. Mốc lượt vẽ được đánh dấu trong Android UI traversal khi polyline đã chứa điểm mới. GPU, thời điểm frame xuất hiện trên màn hình và pin cần phép đo riêng. Bài đo tắt kết nối tải tile sau khi tìm được MapView. Các tọa độ tổng hợp chỉ tồn tại trong bộ dữ liệu của bài test.
