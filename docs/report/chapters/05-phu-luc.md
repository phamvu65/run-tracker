# PHỤ LỤC. TÁI LẬP THỰC NGHIỆM

## A. Tiêu chí kiểm chứng khi kết thúc phiên

Trong phép thử giữ lượt ghi thứ hai, đưa năm điểm hợp lệ vào phiên rồi yêu cầu Kết thúc khi vẫn còn dữ liệu chờ. Sau khi đầu vào đã đóng, thử gửi thêm một điểm để kiểm tra việc từ chối. Cho lượt ghi tiếp tục, đợi tín hiệu hoàn tất và đọc lại tuyến đã lưu. So sánh số lượng, thứ tự thời gian và quãng đường với kết quả kỳ vọng. Tín hiệu hoàn tất phải xuất hiện sau khi dữ liệu đã được ghi và tổng hợp.

## B. Điều kiện tái lập

Dùng Android Emulator cùng cấu hình với Bảng 3.1 và giữ nguyên gói cài đặt trong các lượt so sánh. Phép đo lặp thay biến thể đọc trong cùng môi trường. Chạy ba lượt cho mỗi biến thể ở 600 và 2.400 điểm, năm lượt ở 1.200 điểm. Loại mẫu làm nóng theo mục 3.2. Trong phép đo đổi nhịp, giữ tuyến cuối 1.200 điểm và chạy ba lượt cho mỗi chu kỳ cấp điểm.

Với phiên dài, bắt đầu từ tuyến rỗng, tắt màn hình và cấp điểm theo chu kỳ 3 giây. Lưu thời lượng theo Android và thời gian tường, số điểm đã nhận và đã lưu, độ trễ từng điểm, số điểm chờ cao nhất và mẫu tài nguyên. Giữ máy chủ thức trong quá trình đo để tránh gián đoạn. Khi phân tích, áp dụng cùng quy tắc loại mẫu làm nóng và tính phân vị cho từng nhóm.

## C. Dữ liệu và kết quả tham chiếu

{{table:A.1|Tệp dữ liệu và nội dung}}
| Tệp hoặc nhóm | Nội dung |
| --- | --- |
| baseline-long.csv, projected-long.csv | Mẫu theo cỡ tuyến ở lượt chính lịch sử |
| evaluation-samples.csv, evaluation-summary.csv | Mẫu thô và phân vị của 22 lượt so sánh, 6 lượt đổi nhịp |
| evaluation-runs.txt | Tổng hợp lượt, thời gian, lưu, từ chối, CPU, PSS và khung hình |
| real-time-30m.csv, real-time-60m.csv | Độ trễ từng điểm trong hai phiên dài |
| real-time-*-resources.csv và *-summary.txt | Mẫu tài nguyên và tổng hợp phiên |
{{note:Dữ liệu và điều kiện đo có trong hồ sơ kết quả thực nghiệm [17].}}
