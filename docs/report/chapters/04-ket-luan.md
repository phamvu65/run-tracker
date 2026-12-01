# KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

## Kết quả đạt được

Đề tài mô hình hóa RunTracker thành pipeline có phụ thuộc giữa tiếp nhận, lọc, lưu, phát dữ liệu và chốt. Kiến trúc giữ một consumer để xử lý điểm theo thứ tự. Callback gửi qua bộ đệm hữu hạn và ghi cảnh báo khi đầy. Đường Finish đóng đầu vào, đợi công việc đã nhận, kiểm tra lỗi ghi rồi tổng hợp từ Room. Trong ca giữ lượt ghi thứ hai, khả năng lưu tăng từ 1/5 lên 5/5. Khi thử 512 lượt gửi, 66/66 điểm hợp lệ đã nhận được lưu, với 446 lượt từ chối trước khi vào bộ đệm.

Chặng đọc tuyến được tối ưu bằng truy vấn hai cột và bỏ hai bước tạo danh sách. Phép đo cô lập xác nhận tọa độ khớp và p50 giảm 34–44% với tuyến 600–2.400 điểm. Trong phép đo đến lượt vẽ, p95 giảm ở 2.400 điểm và tăng ở 600, 1.200 điểm. Kết luận hiệu năng được giới hạn ở công việc đọc và chuyển đổi đã đo cô lập. Kết quả UI giúp xác định phần việc cần đo trước khi chọn giải pháp dựng hình.

Benchmark có chỉ số chờ collector, lưu, quan sát state, traversal, CPU, PSS và Finish. Ca 1 Hz có nhiều nhất một điểm pending trong tải đã đo. Hai lượt tắt màn hình lưu đúng thứ tự 601 và 1.201 điểm. Dữ liệu thô và script cho phép đối chiếu phân vị với điều kiện thực hiện.

## Hạn chế

Các phép đo dùng GPS tổng hợp, APK debug và Android Emulator đồ họa phần mềm. Số lượt mô tả dao động quan sát được. Lượt 60 phút có gián đoạn máy chủ và một số mẫu tài nguyên đầu bị ghi đè. Hiệu năng GPU, thời điểm frame xuất hiện, GNSS ngoài trời và năng lượng trên điện thoại nằm ngoài kết quả đã kiểm chứng. Quy tắc chốt không bao quát buộc dừng tiến trình. Ca đầy bộ đệm và hai mức tải xác định hành vi đã thử, chưa xác định thông lượng cực đại.

## Hướng phát triển

Có thể cập nhật tuyến bằng cách thêm đoạn mới khi snapshot giữ nguyên tiền tố. Cần quy tắc xử lý đổi activity, khôi phục, xóa điểm hoặc nhận snapshot khác. Đối chứng nên đo CPU tạo polyline, số lần đặt dữ liệu và thời điểm frame xuất hiện. Đánh dấu thao tác overlay và ghép với FrameTimeline có thể giúp tách cập nhật khỏi phần vẽ.

Nếu tải cao cho thấy từ chối đáng kể, có thể khảo sát gộp cập nhật UI hoặc ghi theo lô. Tiêu chí gồm khả năng giữ thứ tự, ngưỡng chờ, flush lúc chốt và khôi phục khi lỗi. Thử trên nhiều thiết bị với nguồn tổng hợp sẽ cho biết kết quả thay đổi thế nào theo phần cứng trước khi bổ sung đánh giá năng lượng hoặc GNSS vật lý.
