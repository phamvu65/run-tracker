# KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

## Kết quả đạt được

Đề tài mô hình hóa RunTracker thành pipeline có phụ thuộc giữa tiếp nhận, lọc, lưu, phát dữ liệu và chốt. Kiến trúc giữ một consumer để xử lý điểm theo thứ tự. Callback gửi qua bộ đệm hữu hạn và ghi cảnh báo khi đầy. Đường Finish đóng đầu vào, đợi công việc đã nhận, kiểm tra lỗi ghi rồi tổng hợp từ Room. Trong ca giữ lượt ghi thứ hai, khả năng lưu tăng từ 1/5 lên 5/5. Khi thử 512 lượt gửi, 66/66 điểm hợp lệ đã nhận được lưu, với 446 lượt từ chối trước khi vào bộ đệm.

Chặng đọc tuyến được tối ưu bằng truy vấn hai cột và bỏ hai bước tạo danh sách. Phép đo cô lập xác nhận tọa độ khớp và p50 giảm 34–44% với tuyến 600–2.400 điểm. Trong phép đo đến lượt vẽ, p95 giảm ở 2.400 điểm và tăng ở 600, 1.200 điểm. Kết luận hiệu năng được giới hạn ở công việc đọc và chuyển đổi đã đo cô lập. Kết quả UI giúp xác định phần việc cần đo trước khi chọn giải pháp dựng hình.

Ca 1 Hz có nhiều nhất một điểm chờ trong tải đã đo. Hai lượt tắt màn hình lưu đúng thứ tự 601 và 1.201 điểm. Dữ liệu thô và script hỗ trợ tái lập.

## Hạn chế

Phép đo dùng GPS tổng hợp và APK debug trên emulator. Lượt 60 phút có gián đoạn máy chủ và mất hai mẫu tài nguyên đầu trong log cuối. Thời điểm trình bày frame, GNSS ngoài trời và năng lượng trên điện thoại nằm ngoài phạm vi. Ca đầy bộ đệm chưa cho biết thông lượng cực đại. Quy tắc Finish áp dụng cho trường hợp chốt bình thường.

## Hướng phát triển

Có thể thêm đoạn mới vào polyline khi snapshot giữ nguyên tiền tố và đo chi phí overlay bằng mốc riêng. Gắn dấu với FrameTimeline giúp đo đến khung hình xuất hiện. Nếu tải cao gây từ chối đáng kể, nghiên cứu gộp cập nhật UI hoặc ghi theo lô, với điều kiện giữ thứ tự, giới hạn chờ và flush lúc chốt. Đối chứng trên nhiều thiết bị có thể đánh giá mức độ khái quát.
