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

## Đối chứng B và C

C cho luồng bản đồ đọc trực tiếp tọa độ qua Room. Cả ba ca giữ cùng lượng điểm và nhịp cấp GPS. Hai bản đều lưu đủ 24/24 điểm mới mỗi ca với 24 lượt gọi ghi và cùng số hàng phát lại.

| Cỡ tuyến | p95 đến lưu B → C (ms) | p95 đến ViewModel B → C (ms) | p95 đến lượt vẽ B → C (ms) | Chốt B → C (ms) |
|---:|---:|---:|---:|---:|
| 600 | 27,26 → 33,74 | 560,35 → 187,59 | 590,71 → 176,45 | 1.715,98 → 1.149,15 |
| 1.200 | 41,83 → 41,44 | 560,08 → 135,49 | 531,19 → 121,66 | 2.151,78 → 1.429,90 |
| 2.400 | 115,28 → 60,54 | 501,50 → 264,37 | 452,59 → 234,55 | 2.172,93 → 1.972,35 |

Mẫu C nằm trong [projected-long.csv](projected-long.csv). C đạt lại ba ca hồi quy chốt phiên, tạm dừng/tiếp tục và hủy.

C chỉ đọc hai cột thay vì tám cột trên mỗi hàng cho luồng bản đồ, giảm 75% số giá trị cột yêu cầu trên cùng số hàng. Hai lần chuyển qua danh sách trung gian được bỏ. Mức giảm công việc này có thể kiểm tra từ truy vấn Room và mã luồng dữ liệu. Cả ba lượt C có p95 đến lượt vẽ thấp hơn B trong phép đo này. Mỗi cấu hình mới có một lượt chính, môi trường đồ họa phần mềm có dao động và thao tác ghi cũng thay đổi thời gian dù dùng cùng mã. Vì vậy chưa thể quy toàn bộ chênh lệch độ trễ cho truy vấn mới hoặc kết luận về CPU, RAM, jank hay pin trên điện thoại thật.

## Tải dồn khi lượt ghi thứ hai bị giữ

Service nhận thử 512 lượt gửi từ nguồn GPS giả trong một ca có điểm ghi đang chờ. Bộ đệm nhận 66 điểm và từ chối 446 lượt. Khi nhả lượt ghi, service lưu đủ 66/66 điểm đã nhận vào Room đúng thứ tự trước khi báo hoàn tất. Quãng đường cuối khớp với tuyến đã lưu. Ba ca hồi quy vòng đời còn lại cũng đạt, tổng cộng 4/4 ca trên emulator. Tỷ lệ 446/512 mô tả kịch bản cố ý làm đầy bộ đệm, với lượt ghi bị giữ và 510 điểm gửi liền nhau.
