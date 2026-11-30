# Tiến độ tối ưu GPS của RunTracker

Kế hoạch gốc lưu cục bộ tại [WORKPLAN.md](WORKPLAN.md). Nhánh thực hiện là `codex/gps-session-finish`.

| Task | Nội dung | Trạng thái | Validation | Commit | Blocker |
|---|---|---|---|---|---|
| 01 | Audit và đối chứng | Completed | HEAD và origin khớp trước triển khai. Build, lint và APK test đạt. JVM 221 đạt, 1 bỏ qua. | B: `4c214f3` | |
| 02 | Đo pipeline đến bản đồ | Completed với giới hạn đo | Có chờ collector, ghi DAO, ViewModel, lượt vẽ và FrameMetrics cấp cửa sổ. | Đối chứng lặp | Chưa ghép điểm với frame trình bày. |
| 03 | Tuyến dài và kiểm thử tải | Completed với giới hạn đo | Hai nhịp lưu 72/72 điểm. Phiên tắt màn hình lưu 601/601 và 1.201/1.201 điểm theo thứ tự. | `625f1a7`, `ad27ff5`, báo cáo 60 phút | Lượt 60 phút có gián đoạn ngủ máy chủ. |
| 04 | Phân tích điểm nghẽn | Completed | Đã đo riêng đọc Room, CPU/PSS và frame cấp cửa sổ, xác định tải lặp do toàn tuyến. | Đối chứng lặp | |
| 05 | Chiến lược lập lịch | Completed | Đã chọn giữ collector tuần tự, ghi ngay và bỏ chuyển đổi tuyến trung gian. | `c2b1048` | |
| 06 | Triển khai tối ưu | Completed | Room trả tọa độ cho bản đồ. Build, lint, JVM và 6 ca Android đạt. | `c2b1048` | |
| 07 | Hồi quy và tải | Completed | 6 ca service đạt, gồm 66/66 điểm đã nhận khi tải dồn, từ chối sau khi đóng đầu vào và phục hồi cờ tín hiệu với nguồn giả. | Kiểm thử Finish | GPS ngoài trời theo task 09. |
| 08 | Đối chứng | Completed | 22 lượt, 248 mẫu thô gồm cả đổi nhịp. Phép đo cô lập giảm p50 đọc và chuyển đổi 34–44%. | Đối chứng lặp | Độ trễ đến lượt vẽ không cải thiện nhất quán. |
| 09 | Thiết bị thật | Pending Manual Validation | ADB hiện chỉ có emulator. | | Cần điện thoại và phép đo ngoài trời. |
| 10 | Tài liệu đề tài | Completed | Có kiến trúc, phương pháp, kết quả, dữ liệu mẫu, hướng dẫn thiết bị thật và tóm tắt. | | |
| 11 | Nghiệm thu | Sẵn sàng nghiệm thu kỹ thuật trên emulator | Build hai APK, lint, 221 JVM đạt (1 bỏ qua), Android 7/7 và hai lượt dài đạt. | `c684eb1`, `ad27ff5`, báo cáo 60 phút | Điện thoại ở task 09. Kết luận hiệu năng theo giới hạn tại bảng kết quả. |
