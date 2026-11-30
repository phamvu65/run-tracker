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
| Đọc Room và chuyển đổi tọa độ | p50 legacy → projected là 7,23 → 4,77 ms ở 600 điểm, 9,00 → 5,40 ms ở 1.200 điểm và 10,47 → 5,84 ms ở 2.400 điểm. Kết quả tọa độ trùng khớp trong phép đo cô lập. |
| Độ trễ giao diện khi lặp | 22 lượt trên cùng APK. Ở 1.200 điểm, p95 đến lượt vẽ là 182,66 → 204,19 ms. Mức giảm từ 531,19 xuống 121,66 ms ở lượt lịch sử không lặp lại. |
| Nhịp 3 giây và 1 giây | Sáu lượt lưu đủ 72/72 điểm. P95 đến Room lần lượt là 34,81 và 54,97 ms. Tải chờ lớn nhất là một điểm ở cả hai nhịp. |
| Phiên 30 phút tắt màn hình | Room lưu 601/601 điểm theo thứ tự. p95 đến lưu 39,44 ms, p99 85,97 ms, pending tối đa 1 và Finish 774,61 ms. |
| Phiên 60 phút tắt màn hình | Room lưu 1.201/1.201 điểm theo thứ tự. p95 đến lưu 34,78 ms, p99 133,74 ms, pending tối đa 1 và Finish 474,56 ms. Lượt có gián đoạn ngủ máy chủ khoảng 14 phút 38 giây. |

Các số trên có thể trình bày cùng [quy trình thực nghiệm](research-methodology.md), [quyết định kỹ thuật](optimization-decisions.md) và [bảng số liệu, mẫu thô](benchmark-results.md).

Kết quả về truy vấn áp dụng cho chặng đọc dữ liệu và chuyển đổi trên emulator. Lượt vẽ và thời lượng frame cấp cửa sổ có mốc đo riêng. Chưa liên kết được từng điểm với frame thực sự xuất hiện. Kết quả toàn vẹn áp dụng cho thao tác chốt bình thường và các điểm đã được tiếp nhận. Phép đo ngoài trời và năng lượng trên điện thoại vẫn cần xác minh.
