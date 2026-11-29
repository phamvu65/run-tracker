# Tối ưu lập lịch và xử lý đa luồng GPS trong RunTracker

RunTracker tiếp nhận GPS từ callback Android, đưa vị trí vào bộ đệm và xử lý tuần tự bằng coroutine. Đề tài kiểm chứng tính toàn vẹn khi chốt phiên và đo chi phí từ lúc cấp GPS đến Room, ViewModel và bản đồ. Nhánh tập trung các thay đổi thực nghiệm là `codex/gps-session-finish`.

- [Tiến độ và checkpoint](PROGRESS.md)
- [Kiến trúc đối chứng](architecture.md)
- [Phương pháp nghiên cứu](research-methodology.md)
- [Cách chạy benchmark và trích xuất CSV](benchmark-method.md)
- [Kết quả thực nghiệm](benchmark-results.md)
- [Quyết định tối ưu](optimization-decisions.md)
- [Kiểm chứng trên điện thoại và ngoài trời](real-device-validation.md)
- [Tóm tắt phục vụ báo cáo](thesis-summary.md)

Ba mốc thực nghiệm gồm A trước bản sửa chốt phiên, B sau bản sửa chốt phiên và C thử nghiệm giảm dữ liệu đọc cho bản đồ. Bài kiểm thử vòng đời dùng service và Room. Benchmark tuyến dài dùng tọa độ tổng hợp trên emulator, có nạp sẵn phần tuyến trước khi phát các điểm đo.
