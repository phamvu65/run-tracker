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

## Đo lặp, tải 1 giây và phiên thời gian thực

Dùng Android thử nghiệm có màn hình mở khóa và chạy mỗi lượt tuần tự. Tắt các ứng dụng tạo tải, dùng cùng emulator, cấu hình đồ họa, APK debug, build và điều kiện nguồn điện cho cả hai biến thể. Room dùng một cơ sở dữ liệu mới theo từng ca. Bản đồ tắt kết nối tile khi gắn MapView và chỉ giữ dữ liệu tổng hợp. Không xóa log thiết bị vì bộ lọc nhận diện từng lần chạy bằng mã riêng.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device emulator-5562 -Mode Compare -Repeats 3
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device emulator-5562 -Mode Compare -RoutePoints 1200 -Repeats 5
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device emulator-5562 -Mode Frequency -Repeats 3 -Points 12
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device emulator-5562 -Mode Long -Minutes 30
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device emulator-5562 -Mode Long -Minutes 60
.\docs\gps-optimization\summarize-gps-benchmark.ps1 -Directory app/build/gps-research/THU_MUC_KET_QUA
```

- Compare dùng cùng APK và mô phỏng đường đọc trước tối ưu bằng DAO chọn đầy đủ hàng GPS, chuyển entity qua domain rồi sang tọa độ ngay trên đường thu thập của ViewModel. Biến thể còn lại chạy truy vấn chiếu hai cột hiện thời. Thứ tự B/C đảo theo lượt để giảm ảnh hưởng của thời gian, cache và JIT. Mỗi lượt là một phiên instrumentation mới và bỏ bốn điểm đầu.
- Frequency cấp chọn lọc cùng tuyến ở nhịp tường 1 hoặc 3 giây. Timestamp GPS tổng hợp giữ khoảng cách 3 giây để hai nhịp đi qua cùng bộ lọc và phép tính. Đây là tải đầu vào của service, chưa phải kiểm tra phần cứng GNSS ở 1 Hz.
- Long phát từ đầu tuyến, tắt màn hình và giữ khoảng 3 giây theo đồng hồ monotonic. Phút 30 và 60 lần lượt có 601 và 1.201 điểm vì có cả mẫu đầu và cuối. PSS được lấy mẫu mỗi 60 điểm và lúc đầu/cuối. CPU là thời gian CPU tích lũy của tiến trình app cùng instrumentation, có thể lớn hơn thời gian tường khi nhiều thread chạy.
- `queue_wait` kết thúc khi test Flow chuyển điểm sang collector. `peak_pending` tính số điểm đã gửi thành công mà collector chưa bắt đầu nhận, kể cả lượt vừa bàn giao. `receive_to_append` còn chứa phần xử lý service trước repository. Lượt đo tải đều chỉ đạt khi tổng lưu, thứ tự và tổng điểm bị từ chối khớp kỳ vọng. Ca tải dồn dùng kiểm thử riêng.
- Mốc `liveTrace` lấy khi observer nhận danh sách. Mốc lượt vẽ ghi ở `OnDrawListener` khi overlay đã có điểm. `FrameMetrics.TOTAL_DURATION` và `DEADLINE` ở mức cửa sổ, không ghép chính xác với từng điểm. Thời điểm đổi overlay chưa được đo riêng. Frame trình bày trên màn hình cần trace compositor và phép ghép khung hình. [Android FrameMetrics](https://developer.android.com/reference/android/view/FrameMetrics)
- Tóm tắt gộp các mẫu đã làm nóng trong từng cấu hình và ghi miền p50 giữa các lượt. Chỉ hiện p99 khi có từ 100 mẫu, và cần xét số lượt cũng như tương quan trong cùng phiên trước khi quy kết cải thiện.

Ở phiên thời gian thực, kiểm tra thời lượng Android và thời lượng instrumentation trước khi kết luận mẫu được thu liên tục. Giữ máy chủ thức trong suốt lượt. Nếu log vòng ghi đè mẫu tài nguyên, ghi rõ khoảng CSV còn giữ và dùng tổng hợp đầu/cuối. Có thể thu trực tiếp thẻ `GpsBenchmarkResources` trong lúc chạy để bảo toàn mẫu đầu phiên.
