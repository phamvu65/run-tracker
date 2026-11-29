# Phương pháp nghiên cứu GPS của RunTracker

Đề tài đánh giá hai câu hỏi riêng. Thứ nhất, thứ tự đóng đầu vào và chờ ghi có bảo toàn điểm đã được tiếp nhận khi kết thúc không. Thứ hai, giảm dữ liệu đọc và chuyển đổi cho tuyến trực tiếp có giảm công việc xử lý mà vẫn giữ đúng dữ liệu hiển thị không.

## Giả thuyết và đối chứng

| Câu hỏi | Biến độc lập | Kết quả quan sát |
|---|---|---|
| Tính toàn vẹn chốt phiên | A hủy collector khi chốt, B chờ collector xử lý hết | Số điểm hợp lệ có trong Room khi phát tín hiệu hoàn tất, thứ tự và quãng đường |
| Chi phí đọc tuyến trực tiếp | B đọc bản ghi GPS đầy đủ, C chỉ truy vấn tọa độ | Số cột đọc mỗi hàng, số hàng phát lại, số lượt ghi và độ trễ đến ViewModel, lượt vẽ |
| Khả năng chịu tải | Độ dài tuyến, nhịp cấp GPS hoặc thời gian ghi bị giữ | Điểm tiếp nhận, điểm từ chối, số điểm hợp lệ lưu được, độ trễ và thời gian chốt |

A và B dùng cùng bộ 5 điểm hợp lệ, với lượt ghi thứ hai bị giữ. B và C dùng cùng ba cỡ tuyến, cùng nhịp GPS và cùng quy tắc chốt. Cách tái lập và log có trong [benchmark-method.md](benchmark-method.md). Xử lý kết quả chỉ dùng các điểm sau pha warm-up khi so sánh phân vị, đồng thời giữ số liệu của từng lượt để nhận diện dao động.

## Phạm vi kết luận

- Chu kỳ 3 giây là cấu hình yêu cầu. Hệ điều hành và thiết bị quyết định tiếp nhận trong buổi chạy thực.
- Ca nạp sẵn tuyến kiểm tra chi phí cập nhật khi có nhiều điểm, còn thời lượng và mức tiêu thụ năng lượng cần phiên chạy thực.
- Có thể báo lượng công việc giảm từ truy vấn và số cột đọc. Cải thiện độ trễ chỉ được kết luận khi các lượt lặp trong điều kiện tương đương cho thấy hiệu ứng vượt dao động.
- Chuẩn lưu đầy đủ tính từ các điểm đã được nhận vào hàng đợi và qua bộ lọc. Điểm bị từ chối trước đó và trường hợp tiến trình bị buộc dừng cần được báo riêng.
