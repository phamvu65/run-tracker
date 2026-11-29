# Tóm tắt phục vụ báo cáo đề tài

## Bài toán và đóng góp

RunTracker nhận dòng điểm GPS liên tục trong lúc người dùng chạy. Điểm đến có thể dồn vào bộ đệm trong khi Room đang ghi. Quãng đường và một số phép lọc phụ thuộc điểm hợp lệ trước, vì vậy collector xử lý các điểm theo thứ tự. Callback Android và collector có thể tiến hành đồng thời. Coroutine là tác vụ có thể tạm dừng, tiếp tục trên dispatcher, trong khi thread thực thi mã tại một thời điểm cụ thể. Room dùng các DAO suspend để thực thi truy vấn và ghi trên cơ chế của thư viện.

Đóng góp thứ nhất là quy trình chốt có ranh giới đầu vào, chờ xử lý và lưu hết thông tin đã nhận, rồi tính số liệu cuối từ Room. Đóng góp thứ hai là bộ benchmark tái lập trên Android và truy vấn chỉ gồm các cột bản đồ cần, giảm phần đọc và đối tượng trung gian trong đường cập nhật giao diện.

## Kết quả đã kiểm chứng

| Kịch bản | Kết quả |
|---|---|
| 5 điểm, chốt khi ghi điểm thứ hai bị giữ | Bản A lưu 1/5. Bản B và C lưu 5/5. |
| 512 lượt gửi khi bộ ghi bị giữ | Hàng đợi nhận 66 và từ chối 446. Chốt lưu 66/66 điểm đã nhận theo đúng thứ tự, với quãng đường khớp dữ liệu. |
| Mốc tuyến 600, 1.200, 2.400 điểm | B và C đều lưu đủ 24/24 điểm mới ở mỗi ca. C giảm cột đọc mỗi hàng từ 8 xuống 2. |
| Quan sát độ trễ ở cỡ 1.200 điểm | p95 đến lượt vẽ từ 531 ms ở lượt B chính xuống 122 ms ở lượt C chính. Mỗi cấu hình chỉ có một lượt chính. |

Các số trên có thể trình bày cùng [quy trình thực nghiệm](research-methodology.md), [quyết định kỹ thuật](optimization-decisions.md) và [bảng số liệu, mẫu thô](benchmark-results.md).

Chưa có đủ lượt lặp trong môi trường ổn định để quy toàn bộ chênh lệch độ trễ cho truy vấn mới. Kết quả tính toàn vẹn áp dụng cho thao tác chốt bình thường và điểm đã được hàng đợi tiếp nhận. Phép đo ngoài trời, năng lượng trên điện thoại và độ trễ frame thực tế vẫn cần xác minh.
