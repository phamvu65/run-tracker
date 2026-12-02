# Nguồn bằng chứng

Các đường dẫn ứng dụng dưới thư mục app/src/main/java/com/example/runtracker/ trừ khi ghi rõ. Dấu mốc tái lập chính là 6d9433f. Hai điểm A và B dùng để phân tích tiến hóa, các bản đối chứng dùng đúng điều kiện được mô tả trong báo cáo.

| Nội dung | Nguồn kiểm tra | Dấu mốc/phạm vi |
|---|---|---|
| Yêu cầu, phương pháp, trạng thái | ../gps-optimization/PROGRESS.md, research-methodology.md, benchmark-method.md, thesis-summary.md | WORKPLAN.md là bản kế hoạch cục bộ. |
| Nguồn vị trí, bộ đệm, ranh giới đóng | tracking/LocationClient.kt, tracking/LocationTrackingService.kt | dc485a1 dùng để đối chiếu lệnh hủy, 5360871 sửa Finish, c684eb1 bổ sung kiểm thử kênh đóng và khôi phục tín hiệu. |
| Lọc và cộng chỉ số | domain/tracking/GpsTrackFilter.kt, domain/tracking/RunAggregator.kt, data/repository/ActivityRepositoryImpl.kt, tracking/LocationTrackingService.kt | Ngưỡng 25 m và 7 m/s từ mã. Thứ tự điểm được giải thích theo thời gian tăng dần. |
| Bước projection | data/local/entity/RoutePointEntity.kt, data/local/dao/ActivityDao.kt, data/repository/ActivityRepositoryImpl.kt, ui/tracking/TrackingViewModel.kt | c2b1048. Đối chiếu B với C bằng Git. |
| Giao diện tuyến trực tiếp | ui/tracking/TrackingScreen.kt, ui/tracking/TrackingMap.kt, ui/common/OsmMap.kt | Khi màn ghi quan sát tuyến, Room phát lại danh sách, bản đồ dùng polyline toàn tuyến. |
| Ca chốt 1/5 → 5/5 | ../gps-optimization/architecture.md, thesis-summary.md, app/src/androidTest/…/GpsStopIntegrationTest.kt | A dc485a1, bản sửa 5360871. Trường hợp được tái hiện với lượt ghi thứ hai bị giữ. |
| 512 lượt tải dồn và dữ liệu xấu | ../gps-optimization/benchmark-results.md, thesis-summary.md, GpsStopIntegrationTest.kt | 0f9ff5c và 567cf3d. 66 hợp lệ đã nhận, 446 từ chối trước lọc. |
| Tải thường 24 điểm | app/build/gps-stop-baseline/benchmark-metrics.log, đối chiếu 4c214f3 | Giá trị log chọn được trích trong evidence.md. Chặng màn hình tắt chạy không quan sát tuyến. |
| Tuyến dài mỗi cỡ 24 điểm mới | ../gps-optimization/baseline-long.csv và projected-long.csv | Lượt chính lịch sử, đọc kết quả cùng hạn chế môi trường. |
| 22 lượt so sánh và 6 lượt đổi nhịp | ../gps-optimization/evaluation-samples.csv, evaluation-summary.csv, evaluation-runs.txt | 625f1a7. Số liệu biểu đồ lấy từ các hàng CSV và kiểm tra lệch với summary đã công bố. |
| Truy vấn cô lập | app/build/gps-stop-baseline/gps-route-read.log, ../gps-optimization/benchmark-results.md | 30 mẫu mỗi cấu hình. Trích log chọn và dẫn nguồn trong evidence.md. |
| Phiên dài | ../gps-optimization/real-time-30m.csv, real-time-60m.csv, các tệp resources và summary đi kèm | ad27ff5 và 6d9433f. Bộ dữ liệu 60 phút có ngủ máy chủ, log PSS còn từ phút 6. |
| Tổng hợp hồi quy | ../gps-optimization/PROGRESS.md, app/build/gps-stop-baseline/gps-research-final-*.log, app/build/test-results/testDebugUnitTest | 221 JVM đạt, 1 bỏ qua và Android 7/7 đã ghi trong checkpoint. |
| Thông số build | gradle/libs.versions.toml, app/build.gradle.kts | AGP 8.13.2, Kotlin 2.0.21, coroutines 1.9.0, Room 2.7.1, Location 21.3.0, osmdroid 6.1.20. |
| Nguồn nền tảng và mẫu trình bày | references.md | Danh mục trong bản Word giữ tên và liên kết, không đánh số. Logo được xác nhận theo hình trên bìa mẫu Nhóm 3. |
