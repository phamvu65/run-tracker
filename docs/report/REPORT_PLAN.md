# Kế hoạch báo cáo môn học RunTracker

## Phạm vi

Báo cáo Word khoảng 30–40 trang cho đề tài tối ưu lập lịch và xử lý đa luồng GPS. Nhánh là **codex/gps-session-finish**. Mốc nghiên cứu là **6d9433f**. Mốc 567cf3d được giữ làm tham chiếu lịch sử. Hai báo cáo mẫu cung cấp khung ba chương, cách đặt vấn đề và cách bố trí minh chứng. Số liệu được lấy từ thực nghiệm RunTracker.

## Dàn ý

| Phần | Trọng tâm | Minh chứng |
|---|---|---|
| Bìa và phần đầu | Thông tin học phần, tóm tắt, lời mở đầu, mục lục và danh mục | Logo Học viện lấy từ bìa mẫu Nhóm 3. Thông tin nhóm, lớp và sinh viên để điền. |
| Chương 1 | Bối cảnh, kiến trúc, vấn đề, mô hình phụ thuộc, yêu cầu và phương pháp | Sơ đồ tổng thể, pipeline trước tối ưu và bảng vấn đề |
| Chương 2 | Lý thuyết chuẩn về đa luồng, lập lịch và đồng bộ, tiếp theo là thiết kế pipeline RunTracker | Giáo trình, tài liệu nền tảng, sơ đồ trình tự, sơ đồ trạng thái và bảng lựa chọn |
| Chương 3 | Đối chứng A/B/C, tải thường, tuyến dài, tải dồn, dữ liệu lỗi, phiên dài và nghiệm thu | CSV, log kiểm thử, bảng, biểu đồ và hồ sơ tái lập |
| Kết luận và phụ lục | Kết quả, giới hạn, hướng phát triển và điều kiện tái lập | Mô tả kịch bản, nguồn số liệu và hạng mục còn thiếu |

## Giai đoạn

1. Đọc mẫu, mã, tài liệu, lịch sử Git và kiểm kê dữ liệu.
2. Lưu dàn ý, dấu mốc và bảng đối chiếu nguồn.
3. Viết lời mở đầu và chương 1.
4. Viết chương 2 theo lý thuyết chuẩn và mô tả thiết kế bằng sơ đồ, bảng và lời văn.
5. Viết chương 3 và tính lại các chỉ số từ CSV.
6. Viết kết luận, tham khảo và phụ lục.
7. Dựng Word và cập nhật mục lục, danh mục.
8. Kiểm tra toàn bộ trang render, công thức, nguồn, liên kết và số trang. Chỉ commit các file báo cáo và push nhánh làm việc.

Điều kiện đạt gồm Word chỉnh sửa được, nguồn chương tách riêng, các hình/tables có chú thích, số liệu đối chiếu được, mốc đo rõ và không đưa mã ứng dụng ngoài phạm vi vào commit.
