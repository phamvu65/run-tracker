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

## Nhịp đầu vào 1 giây so với 3 giây

Cùng biến thể truy vấn hiện tại, cùng tuyến kết thúc ở 1.200 điểm. Mỗi nhịp chạy ba lượt, mỗi lượt có 12 điểm mới và bỏ bốn điểm đầu khi tính phân vị. Tất cả sáu lượt lưu 12/12, không từ chối hoặc lọc điểm nào. `peak_pending` là 1 ở cả sáu lượt.

| Chặng | p50 / p95 ở 3 giây (ms) | p50 / p95 ở 1 giây (ms) |
|---|---:|---:|
| Chờ đến collector | 1,31 / 3,90 | 1,53 / 8,76 |
| Nhận đến append | 1,63 / 4,40 | 1,86 / 8,86 |
| Ghi DAO | 6,85 / 18,90 | 10,72 / 32,62 |
| Append đầy đủ | 13,81 / 33,61 | 23,03 / 53,94 |
| Nhận đến lưu | 15,17 / 34,81 | 24,83 / 54,97 |
| Nhận đến ViewModel | 121,91 / 214,99 | 147,33 / 290,41 |
| Nhận đến lượt vẽ | 112,51 / 196,81 | 149,35 / 241,21 |

Tốc độ quan sát từ 11 khoảng cấp mẫu tới khi lượt cuối đã ổn định là khoảng 0,33 và 0,98–0,99 điểm/giây. Đó là mức tải đã kiểm chứng, chưa xác định công suất tối đa. CPU tiến trình gồm service, Room, bản đồ và instrumentation, khoảng 718–726 ms CPU mỗi giây tường ở nhịp 3 giây và 1.645–1.727 ms ở nhịp 1 giây. PSS cuối khoảng 137–140 MiB ở cả hai cấu hình. p95 thời lượng frame ở mức cửa sổ dao động 110–114 ms và 115–120 ms tương ứng. Kết quả frame chịu ảnh hưởng của emulator đồ họa phần mềm, gồm các frame vẽ trong toàn bộ khoảng phát lại và chưa ghép với từng điểm GPS.

## Đối chứng lặp lại trên cùng APK

Biến thể legacy tái hiện đường đọc đầy đủ và chuyển đổi qua các danh sách trung gian. Biến thể projected đọc hai cột tọa độ. Hai biến thể giữ cùng service, tần suất 3 giây và mã vẽ. Mỗi lượt phát 8 điểm, bỏ 4 điểm khởi động khỏi các phân vị. Cả 22 lượt đều lưu đủ 8/8, không từ chối hoặc lọc điểm nào. Giá trị pending lớn nhất là 1.

| Điểm cuối phiên | Lượt mỗi biến thể | p50 / p95 đến ViewModel legacy (ms) | projected (ms) | p50 / p95 đến lượt vẽ legacy (ms) | projected (ms) |
|---:|---:|---:|---:|---:|---:|
| 600 | 3 | 28,71 / 220,14 | 45,17 / 253,66 | 42,29 / 202,32 | 67,74 / 219,88 |
| 1.200 | 5 | 84,49 / 186,59 | 92,94 / 213,53 | 75,62 / 182,66 | 113,11 / 204,19 |
| 2.400 | 3 | 146,92 / 269,21 | 157,22 / 210,35 | 125,76 / 262,42 | 143,47 / 202,26 |

Các phân vị gộp từ 12, 20 và 12 điểm đo mỗi biến thể. Ở 1.200 điểm, p50 đến lượt vẽ giữa các lượt dao động 39,87–159,00 ms với legacy và 41,95–160,48 ms với projected. Các lượt lặp không tái hiện mức p95 531,19 → 121,66 ms ở lượt chính lịch sử. Projected có p95 thấp hơn ở cỡ 2.400, trong khi p50 tăng ở cả ba cỡ. Kết quả cho thấy độ trễ giao diện thay đổi theo lượt và theo cỡ tuyến trên emulator.

Phép đo riêng thao tác đọc Room và chuyển đổi tọa độ dùng 30 mẫu mỗi biến thể sau khởi động, xen kẽ thứ tự trong cùng tiến trình và kiểm tra toàn bộ tọa độ đầu ra bằng nhau.

| Điểm | p50 legacy (ms) | p50 projected (ms) |
|---:|---:|---:|
| 600 | 7,23 | 4,77 |
| 1.200 | 9,00 | 5,40 |
| 2.400 | 10,47 | 5,84 |

Trong phép đo cô lập, median giảm khoảng 34–44%. Số hàng đọc vẫn tăng theo độ dài tuyến. Phép đo này bao gồm Room và chuyển đổi dữ liệu, tách khỏi quan sát luồng, lập lịch cập nhật bản đồ và vẽ.

Dữ liệu tái phân tích cho 22 lượt đối chứng và 6 lượt đổi nhịp gồm [248 mẫu](evaluation-samples.csv), [phân vị tổng hợp](evaluation-summary.csv) và [số liệu từng lượt](evaluation-runs.txt).

## Phiên 30 phút theo thời gian thực, màn hình tắt

Emulator API 36, APK debug, foreground service và Room thật, nguồn GPS tổng hợp cấp đều mỗi 3 giây từ tuyến rỗng. Không gắn ViewModel hay bản đồ trong ca này. Thời lượng cấp điểm là 1.800,04 giây. Room lưu đủ 601/601 điểm theo thứ tự timestamp, với 601 lần ghi DAO, không từ chối và không lọc. Giá trị pending lớn nhất là 1, về 0 trước khi chốt. Tốc độ cấp và lưu duy trì khoảng 0,33 điểm/giây. Từ yêu cầu Finish đến tín hiệu hoàn tất mất 774,61 ms sau khi tải đã ổn định.

| Chặng | p50 (ms) | p95 (ms) | p99 (ms) |
|---|---:|---:|---:|
| Chờ đến collector | 1,34 | 3,43 | 7,76 |
| Nhận đến append | 1,74 | 4,14 | 14,18 |
| Ghi DAO | 7,22 | 20,54 | 47,88 |
| Append đầy đủ | 13,56 | 34,86 | 76,80 |
| Nhận đến lưu | 15,35 | 39,44 | 85,97 |

Phân vị tính trên 597 điểm sau khởi động. Chia phiên thành ba khoảng 10 phút, p95 từ nhận đến lưu lần lượt là 31,44, 50,56 và 28,21 ms. CPU tiến trình tích lũy 51,15 giây, tương đương trung bình khoảng 2,84% thời gian của một lõi trong điều kiện đo. PSS lấy 12 mẫu, từ 117,77 MiB lúc đầu xuống 108,88 MiB ở cuối, với khoảng quan sát 108,10–117,77 MiB. Ca này chưa cho thấy bộ nhớ tăng theo thời gian. PSS lấy mẫu có thể bỏ qua đỉnh ngắn giữa hai lần đo. Đoạn mã chạy trong tiến trình gồm cả instrumentation. Kết quả màn hình tắt trên emulator chỉ xác nhận hành vi của foreground service trong kịch bản kiểm thử.

Dữ liệu gồm [mẫu độ trễ](real-time-30m.csv), [mẫu CPU và PSS](real-time-30m-resources.csv) và [tổng hợp lượt đo](real-time-30m-summary.txt).

## Phiên 60 phút theo đồng hồ Android, màn hình tắt

Chạy cùng APK debug, nhịp 3 giây và luồng không gắn bản đồ trên AVD tạm API 36.1, đồ họa phần mềm. Android ghi 3.600,05 giây trong cửa sổ cấp điểm. Windows ngủ khoảng 14 phút 38 giây giữa lượt. Instrumentation báo 4.478,395 giây cho cả bài. Vì vậy đây là lượt phát theo nhịp thời gian thực trong Android có gián đoạn máy chủ, với khoảng 74 phút 38 giây theo thời gian tường. Hai phiên dùng hai lần khởi động emulator và điều kiện máy chủ khác nhau. Các số dưới đây mô tả từng lượt.

Room lưu 1.201/1.201 điểm theo đúng thứ tự timestamp, với 1.201 lượt ghi DAO, không lọc hoặc từ chối. Tải chờ tối đa một điểm, về 0 trước Finish. Finish sau khi tải ổn định mất 474,56 ms.

| Chặng | p50 (ms) | p95 (ms) | p99 (ms) |
|---|---:|---:|---:|
| Chờ đến collector | 0,81 | 2,32 | 8,02 |
| Nhận đến append | 0,96 | 2,62 | 8,27 |
| Ghi DAO | 4,05 | 20,13 | 62,03 |
| Append đầy đủ | 9,64 | 33,13 | 101,36 |
| Nhận đến lưu | 10,70 | 34,78 | 133,74 |

Trên 1.197 điểm đã làm nóng, p95 từ nhận đến lưu theo sáu khoảng 10 phút là 134,52, 18,26, 19,10, 34,05, 27,44 và 17,49 ms. CPU tiến trình tích lũy 48,39 giây, tương đương 1,34% thời gian một lõi tính theo thời lượng Android. PSS đầu và cuối trong tổng hợp là 111,96 và 106,45 MiB. Log cuối còn 20 mẫu tài nguyên từ phút 6, trong khoảng 103,19–106,45 MiB. Log vòng đã không giữ hai bản ghi đầu. Các số tổng hợp và mẫu còn lại không cho thấy PSS tăng theo thời gian trong lượt này. CPU/PSS đo cả instrumentation và chỉ mô tả phiên trên emulator.

Dữ liệu gồm [1.201 mẫu độ trễ](real-time-60m.csv), [mẫu tài nguyên còn trong log](real-time-60m-resources.csv) và [tổng hợp lượt đo](real-time-60m-summary.txt).
