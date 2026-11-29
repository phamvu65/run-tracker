# Tiến độ tối ưu GPS của RunTracker

Kế hoạch gốc lưu cục bộ tại [WORKPLAN.md](WORKPLAN.md). Nhánh thực hiện là `codex/gps-session-finish`.

| Task | Nội dung | Trạng thái | Validation | Commit | Blocker |
|---|---|---|---|---|---|
| 01 | Audit và đối chứng | Completed | HEAD và origin khớp trước triển khai. Build, lint và APK test đạt. JVM 221 đạt, 1 bỏ qua. | B: `4c214f3` | |
| 02 | Đo pipeline đến bản đồ | In Progress | Các mốc chính đã chạy và xuất CSV. Còn thiếu thời gian lọc, tính số liệu, độ sâu hàng đợi và frame commit. | `30b0c42` | |
| 03 | Tuyến dài và kiểm thử tải | In Progress | Đạt ba cỡ tuyến và ca 512 lượt gửi. Còn thiếu nhịp tải 1 giây và phiên chạy dài theo thời gian thực. | `30b0c42`, `0f9ff5c` | |
| 04 | Phân tích điểm nghẽn | In Progress | Đã xác nhận đọc toàn tuyến lặp lại. Chưa tách được chi phí vẽ, CPU và RAM. | | |
| 05 | Chiến lược lập lịch | Completed | Đã chọn giữ collector tuần tự, ghi ngay và bỏ chuyển đổi tuyến trung gian. | `c2b1048` | |
| 06 | Triển khai tối ưu | Completed | Room trả tọa độ cho bản đồ. Build, lint, JVM và 6 ca Android đạt. | `c2b1048` | |
| 07 | Hồi quy và tải | In Progress | Trên C, Android 5/5 ca. Room lưu 66/66 điểm đã nhận khi tải dồn và 4/4 điểm đúng trong ca trùng, lệch thứ tự, accuracy thấp và nhảy vị trí. Còn thiếu mất tín hiệu và khôi phục thực tế. | `5360871` | |
| 08 | Đối chứng | In Progress | Đã có A/B về tính toàn vẹn và B/C trên ba cỡ tuyến. Cần lặp trên thiết bị ổn định để quy kết mức giảm độ trễ. | `5360871`, `30b0c42`, `c2b1048` | |
| 09 | Thiết bị thật | Pending Manual Validation | ADB hiện chỉ có emulator. | | Cần điện thoại và phép đo ngoài trời. |
| 10 | Tài liệu đề tài | Completed | Có kiến trúc, phương pháp, kết quả, dữ liệu mẫu, hướng dẫn thiết bị thật và tóm tắt. | | |
| 11 | Nghiệm thu | In Progress | Đã kiểm tra build, lint, hồi quy và đối chứng. Các mục chưa xác minh còn mở. | | |
