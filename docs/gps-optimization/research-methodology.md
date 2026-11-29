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

## Cách kiểm chứng tác động riêng của truy vấn

Đo đối chứng trên cùng APK theo hai tầng. Tầng đầu chạy trọn đường GPS đến bản đồ để đánh giá tác động quan sát được. Tầng thứ hai bỏ giao diện và đo một lần lấy danh sách qua DAO Room và ánh xạ tọa độ. Hai truy vấn đọc cùng dữ liệu trong cùng cơ sở dữ liệu, cùng cỡ tuyến và cùng thứ tự thời gian. Đảo thứ tự chạy, loại sáu lượt khởi động trước khi tính p50 của 30 mẫu mỗi biến thể. Tầng thứ hai còn bao gồm thiết lập và hủy collection Flow, do đó phản ánh lần lấy danh sách qua Room trong kịch bản đo.

Báo p50/p95 cùng miền p50 theo lượt của benchmark trọn đường. Không coi mỗi fix trong một phiên là một lần lặp độc lập. Số trung vị của truy vấn cô lập và các cột đọc giúp đánh giá tác động của thay đổi dữ liệu ngay cả khi thời gian đến bản đồ chịu tải đồ họa.
