# Quyết định tối ưu GPS

| Phương án | Bằng chứng hiện có | Quyết định |
|---|---|---|
| Collector tuần tự | Lọc và quãng đường phụ thuộc điểm trước đó. Ba ca hồi quy vòng đời đã đạt. | Giữ một collector cho phiên để bảo toàn ranh giới chốt và thứ tự. |
| Thêm thread hoặc tách writer | Tải đều có p95 trước append khoảng 2–6 ms trên B. Chưa có dấu hiệu hàng đợi tích tụ trong bài đo này. | Đánh giá tiếp với tải dồn trước khi tăng độ phức tạp đồng bộ. |
| Gom ghi Room | Các ca B ghi mỗi điểm. p95 từ nhận đến lưu 27–116 ms ở nhịp 3 giây. | Giữ cơ chế ghi ngay. Cần chứng cứ về chi phí hoặc pin để cân nhắc khoảng chờ do gom lô. |
| Giảm dữ liệu đọc cho tuyến trực tiếp | B đọc toàn bộ bản ghi GPS và chuyển qua hai danh sách trước khi có tọa độ vẽ. Các ca tuyến dài phát lại từ 15.300 đến 62.100 phần tử. | Thử C với truy vấn Room chỉ trả vĩ độ và kinh độ, sắp xếp theo cùng timestamp. |
| Cập nhật polyline theo phần thay đổi | Mã baseline dựng lại overlay từ danh sách đầy đủ. Độ trễ đến lượt vẽ trên emulator dao động theo môi trường. | Đo CPU dựng overlay và lượt vẽ riêng để chọn một thử nghiệm tiếp theo nếu phần này còn đáng kể. |
| Giới hạn nhịp hiển thị | Tải đều 3 giây một điểm có ít sự kiện. Tải dồn cần kiểm tra riêng. | Giữ tuyến hiển thị đầy đủ và nghiên cứu gộp cập nhật giao diện khi tải dồn. |

C dùng cùng bộ lọc, cơ chế ghi từng điểm và quy tắc kết thúc với B. Room trả trực tiếp danh sách GeoPoint cho màn ghi. Màn chi tiết tiếp tục đọc bản ghi GPS đầy đủ để dùng độ cao, tốc độ và thời gian. C vẫn truy vấn lại toàn tuyến khi bảng thay đổi, với ít cột và ít đối tượng trung gian hơn.

```mermaid
flowchart LR
    A[Callback GPS] --> B[Collector tuần tự]
    B --> C[Lọc và ghi Room]
    C --> D[Chốt từ dữ liệu đã lưu]
    C --> E[Room đọc vĩ độ và kinh độ theo timestamp]
    E --> F[ViewModel phát tuyến trực tiếp]
    F --> G[TrackingMap]
```
