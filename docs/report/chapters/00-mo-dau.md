# LỜI MỞ ĐẦU

Trong một buổi chạy, màn hình có thể tắt, ứng dụng vẫn ghi vị trí, bản đồ có thể được mở lại và người dùng có thể bấm Kết thúc giữa hai lần ghi. RunTracker phải tiếp nhận điểm vị trí nối tiếp nhau, kiểm tra chất lượng mẫu, lưu tuyến và tính số liệu cuối. Thứ tự giữa các thao tác quyết định tính nhất quán của dữ liệu. Tuyến đang xuất hiện trên giao diện chưa chứng minh được mọi điểm đang chờ đã vào cơ sở dữ liệu khi phiên kết thúc.

Vấn đề xuất hiện qua một kịch bản tái hiện. Khi lượt ghi thứ hai bị giữ và người dùng kết thúc phiên, bản ban đầu chỉ có một trong năm điểm hợp lệ trong Room. Ở đường hiển thị, truy vấn đọc lại đầy đủ bản ghi GPS mỗi lần tuyến đổi. Việc chuyển các bản ghi qua nhiều dạng dữ liệu và dựng lại đường vẽ tăng công việc theo chiều dài tuyến. Hai vấn đề tạo ra hai mục tiêu. Mục tiêu thứ nhất là xác lập thứ tự kết thúc phiên có thể kiểm thử. Mục tiêu thứ hai là giảm công việc ở chặng đọc tọa độ và đo riêng ảnh hưởng đến giao diện.

Báo cáo đặt việc lập lịch ở tầng ứng dụng. Thiết kế lựa chọn nơi coroutine thực thi, giới hạn công việc chờ, giữ thứ tự ở chặng phụ thuộc điểm trước và phối hợp giữa việc ghi, phát trạng thái và dựng bản đồ. Bộ lập lịch của hệ điều hành vẫn cấp phát tài nguyên cho thread. Đề tài đánh giá với GPS tổng hợp trên emulator để kiểm soát thứ tự, tần suất và thời điểm giữ thao tác ghi. Cách làm này phù hợp cho đối chứng phần mềm và được trình bày với giới hạn ngoại suy sang thiết bị vật lý.

Chương 1 mô tả yêu cầu, bằng chứng vấn đề và mô hình phụ thuộc. Chương 2 trình bày lý thuyết lập lịch và đồng bộ hóa, sau đó giải thích cách tổ chức luồng dữ liệu GPS của RunTracker. Chương 3 đánh giá các cấu hình qua đối chứng, phép đo lặp, tải dồn và kiểm thử hồi quy. Phụ lục ghi điều kiện thực nghiệm và nguồn số liệu.
