# Bằng chứng thực nghiệm chọn lọc

Mốc dữ liệu và mã được kiểm tra: 6d9433f. Các giá trị trích từ log cục bộ và được dùng cùng CSV đã lưu ở docs/gps-optimization.

## Đường đọc cô lập, gps-route-read.log

    route_points=600 n=30 legacy_p50_ms=7.2268 projected_p50_ms=4.7659
    route_points=1200 n=30 legacy_p50_ms=8.9969 projected_p50_ms=5.397
    route_points=2400 n=30 legacy_p50_ms=10.4687 projected_p50_ms=5.844

## Ca thông thường ở mốc B, benchmark-metrics.log

    mode=screen_on points=24 measured=20 inserts=24 last_point_reads=24 trace_emissions=26 trace_rows=324 stop_ms=286.3827 insert_p50_ms=2.1884 insert_p95_ms=43.8872 append_p50_ms=4.5048 append_p95_ms=49.584 receive_to_store_p50_ms=5.2161 receive_to_store_p95_ms=50.1467 receive_to_trace_p50_ms=10.5962 receive_to_trace_p95_ms=66.9947
    mode=screen_off points=24 measured=20 inserts=24 last_point_reads=24 trace_emissions=0 trace_rows=0 stop_ms=141.6093 insert_p50_ms=3.506 insert_p95_ms=11.6991 append_p50_ms=6.2542 append_p95_ms=19.1759 receive_to_store_p50_ms=7.2981 receive_to_store_p95_ms=34.2708

## Kiểm tra tính toàn vẹn

- Đối chứng A/B khi giữ lượt ghi thứ hai: A lưu 1/5, B lưu 5/5. C đạt lại 5/5 theo kiểm thử tích hợp.
- Tải dồn: 512 lượt, 66 đã nhận, 446 từ chối do đầy, lưu 66/66 điểm đã nhận đúng thứ tự.
- Ca hỗn hợp nhiễu: Room giữ đúng bốn điểm theo timestamp và tọa độ kỳ vọng.
- Hồi quy lịch sử: Android OK (7 tests), JVM 222 khai báo gồm 221 đạt và 1 bỏ qua. APK ứng dụng, APK kiểm thử và lint thành công.

Dấu vết: GpsStopIntegrationTest.kt, docs/gps-optimization/PROGRESS.md, architecture.md, thesis-summary.md và benchmark-results.md. Cùng thư mục có CSV thô và tổng kết lượt.

## Minh chứng trực quan bổ sung

- tracking.png là ảnh adb của màn ghi đang hoạt động trên AVD thử nghiệm. Ảnh minh họa cách nhận lệnh vòng đời. Phiên này không thuộc tập số liệu benchmark.
- benchmark-map.png là ảnh adb trong ca GpsPipelineBenchmarkTest#mapWith600Points, biến thể projected, 16 điểm mới, nhịp 3 giây, mã report_ui_capture. Đường và marker xuất hiện trên TrackingMap. Kịch bản tắt tải tile. Ghi nhận OK (1 test), thời gian instrumentation 71,42 s. Ca này dùng minh họa, không thêm vào đối chứng 22 lượt.
- Logo trên trang bìa được lấy từ ảnh logo ở bìa báo cáo mẫu Nhóm 3. Hai tệp báo cáo mẫu không được đưa vào thư mục báo cáo.
