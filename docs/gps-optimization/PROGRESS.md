# Tiến độ tối ưu GPS của RunTracker

Kế hoạch gốc lưu cục bộ tại [WORKPLAN.md](WORKPLAN.md). Nhánh thực hiện là `codex/gps-session-finish`.

| Task | Nội dung | Trạng thái | Validation | Commit | Blocker |
|---|---|---|---|---|---|
| 01 | Audit và đối chứng | Completed | HEAD và origin khớp trước triển khai. Build, lint và APK test đạt. JVM 221 đạt, 1 bỏ qua. | B: `4c214f3` | |
| 02 | Đo pipeline đến bản đồ | In Progress | Đã thêm mốc trước append, Room, ViewModel và lượt vẽ. Chờ chạy emulator. | | |
| 03 | Tuyến dài và kiểm thử tải | In Progress | Đã chuẩn bị ca 600, 1.200 và 2.400 điểm. | | |
| 04 | Phân tích điểm nghẽn | Not Started | Cần kết quả Task 02 và 03. | | |
| 05 | Chiến lược lập lịch | Not Started | Cần kết quả Task 04. | | |
| 06 | Triển khai tối ưu | Not Started | Cần quyết định Task 05. | | |
| 07 | Hồi quy và tải | In Progress | Ca chốt phiên 5/5 đã có. Cần kiểm tra lại sau tối ưu. | `5360871` | |
| 08 | Đối chứng | In Progress | Đã có đối chứng A/B về tính toàn vẹn. Chờ phiên bản C. | `5360871`, `4c214f3` | |
| 09 | Thiết bị thật | Pending Manual Validation | ADB hiện chỉ có emulator. | | Cần điện thoại và phép đo ngoài trời. |
| 10 | Tài liệu đề tài | In Progress | Đã ghi kiến trúc đối chứng. | | |
| 11 | Nghiệm thu | Not Started | Cần hoàn thành các nhóm liên quan. | | |
