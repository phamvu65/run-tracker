# Tiến độ báo cáo môn học

- Mốc mã và dữ liệu nghiên cứu: 6d9433f. Nhánh và origin khớp khi bắt đầu. Hai thay đổi giao diện ngoài phạm vi đã có sẵn.
- Giai đoạn 1: đã đọc hai mẫu và đối chiếu hồ sơ thực nghiệm, lịch sử Finish/Room. WORKPLAN.md là kế hoạch GPS hiện có.
- Giai đoạn 2: đã lưu dàn ý và bảng truy xuất nguồn. Tiếp theo viết mở đầu, chương 1–3 và dựng minh chứng.
- Còn thiếu thông tin nhóm, sinh viên và lớp. GPS tổng hợp trên emulator là phạm vi thực nghiệm. Chờ xác định ảnh giao diện thực và ảnh profiler có thể sử dụng.
- Giai đoạn 3: đã lưu lời mở đầu, Chương 1, mô hình phụ thuộc, phạm vi và yêu cầu kiểm chứng.
- Giai đoạn 4: đã lưu cơ sở lý thuyết, thiết kế, trình tự Finish và đối chiếu truy vấn. Các trích đoạn mã dựng trực tiếp từ Git ở bước tổng hợp.
- Giai đoạn 5: đã lưu Chương 3, công thức và bảng. Tiếp theo tính lại các phân vị, dựng biểu đồ và kiểm tra ngoại lệ môi trường.
- Giai đoạn 6: đã lưu kết luận, tài liệu tham khảo, phụ lục và dòng log chọn lọc.
- Chương 2–3 có tám sơ đồ, sáu biểu đồ và hai ảnh emulator thật. Kiểm tra lại 248 mẫu và các phân vị biểu đồ khớp CSV tổng hợp. Ca chụp bản đồ đạt 1/1.
- Giai đoạn 7: đã dựng bản Word A4 39 trang với 15 chú thích hình, 16 chú thích bảng, 19 tài liệu tham khảo và ba trường mục lục/danh mục được cập nhật trong Word.
- Giai đoạn 8: đã kiểm tra toàn bộ trang render, đối chiếu số trang của mục lục/danh mục, rà mã trích dẫn và bỏ tên người dùng trong metadata trước khi phát hành. Render sau dọn metadata giống từng pixel với bản đã kiểm tra.
- Kiểm thử đợt báo cáo: assembleDebug, lintDebug và testDebugUnitTest chạy thành công. Ca instrumented mapWith600Points dùng để lấy ảnh đạt 1/1. Kết quả nghiên cứu chính giữ nguyên dữ liệu tại 6d9433f.
- Còn lại trước khi nộp: điền nhóm, tên, mã sinh viên và lớp. Kết quả trên điện thoại, đo ngoài trời, profiler và đo frame trình bày không nằm trong dữ liệu báo cáo.

## Chỉnh cấu trúc báo cáo 2026-12-02

- Bỏ trích đoạn, giả mã, lệnh tái lập và liên kết tới tệp cài đặt trong bản báo cáo. Mục 2.2.3 trình bày lý thuyết lập lịch theo giáo trình và tài liệu thời gian thực. Phần RunTracker dùng sơ đồ, quy trình và số liệu đã đo.
- Đã kiểm tra bản Word 36 trang, 78 mục điều hướng và các số liệu chính. Build debug, lint và kiểm thử JVM thành công. Các phép đo dùng dữ liệu đã xác minh.
- Bản trên Git dùng bìa mẫu. Bản chỉnh sửa cho người dùng giữ trang bìa hiện có và được lưu trong tệp cục bộ riêng.

- Bỏ các dấu dẫn [16] và [17] trong nội dung, giữ hồ sơ ở danh mục tài liệu tham khảo. Nền 334 ô bảng là màu trắng, tiêu đề vẫn in đậm. Đã render và kiểm tra 36 trang và 78 mục điều hướng của cả bản cá nhân và bản bìa mẫu.

- Bỏ toàn bộ dấu trích dẫn dạng số khỏi bản Word và bỏ đánh số mục Tài liệu tham khảo. Giữ tên và đường dẫn của tài liệu.
- Rà 26 mục và tiểu mục Chương 2. Bổ sung cách hoạt động, điều kiện áp dụng và đánh đổi của đa luồng, lập lịch, coroutine và đồng bộ, đồng thời làm rõ mối liên hệ với pipeline GPS.
- Đã kiểm tra bản cá nhân và bản bìa mẫu, mỗi bản 40 trang, 78 mục điều hướng và 334 ô nền trắng. Kiểm tra build debug, lint và JVM đạt. Số liệu thực nghiệm dùng dữ liệu đã xác minh, bảng và hình giữ đủ nội dung.
