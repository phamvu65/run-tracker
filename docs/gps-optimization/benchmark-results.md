# Kết quả đối chứng B trên tuyến dài

Emulator API 36.1, đồ họa phần mềm, APK debug. Repository trên mốc B ghi từng điểm. Mỗi ca nạp sẵn tuyến đến gần kích thước đích và phát thêm 24 điểm qua service ở nhịp 3 giây. p95 tính trên 20 điểm của mỗi ca.

| Điểm cuối phiên | Điểm mới lưu | Lượt ghi DAO | Tổng phần tử Room phát lại | p95 đến append (ms) | p95 đến lưu (ms) | p95 đến ViewModel (ms) | p95 đến lượt vẽ (ms) | Chốt (ms) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 600 | 24/24 | 24 | 15.300 | 4,55 | 27,26 | 560,35 | 590,71 | 1.715,98 |
| 1.200 | 24/24 | 24 | 30.900 | 5,27 | 41,83 | 560,08 | 531,19 | 2.151,78 |
| 2.400 | 24/24 | 24 | 62.100 | 2,42 | 115,28 | 501,50 | 452,59 | 2.172,93 |

Cả ba ca chốt phiên trong bộ hồi quy cũng đạt. Mẫu tổng hợp của lượt chính có trong [baseline-long.csv](baseline-long.csv). Cách chạy và định nghĩa các mốc đo có trong [benchmark-method.md](benchmark-method.md).

Room phát 27 lần mỗi ca, gồm phát xạ đầu và cập nhật liên quan đến khởi tạo hoặc chốt. Số phần tử tăng khoảng bốn lần khi tuyến tăng từ 600 lên 2.400 điểm. Điều này xác nhận lượng dữ liệu phát và chuyển đổi lặp lại tăng theo chiều dài. Thời gian từ callback đến append thấp so với chu kỳ 3 giây trên tải đều, nên số đo hiện có chưa cho thấy hàng đợi làm chậm ghi.

p95 đến lượt vẽ dao động giữa các lượt và không tăng theo chiều dài trong ba ca. Lượt thử riêng 1.200 điểm cho p95 khoảng 718 ms trong lúc emulator có thông báo System UI không phản hồi. Các mốc ViewModel và lượt vẽ được ghi từ hai observer khác nhau, nên thứ tự timestamp có thể khác nhau. Không suy ra riêng thời gian vẽ bằng cách lấy hiệu hai p95. Cần môi trường đo ổn định hơn để kết luận mức cải thiện latency, jank hoặc pin.
