# Kiến trúc GPS tại mốc đối chứng

Mốc B là `4c214f3`, gồm bản sửa chốt phiên `5360871` và benchmark ghi từng điểm. Mốc A là `dc485a1`, trước khi sửa chốt phiên. Quá trình so sánh hiệu năng tiếp theo dùng B để giữ cùng cam kết lưu điểm khi kết thúc.

```mermaid
flowchart LR
    A[Fused callback trên Main] -->|trySend| B[callbackFlow có bộ đệm]
    B --> C[Collector GPS tuần tự trên Default]
    C --> D[Room đọc điểm cuối]
    D --> E[Lọc dựa trên điểm hợp lệ trước]
    E --> F[Room ghi một điểm]
    F --> G[Trạng thái và số liệu phiên]
    F --> H[Room phát lại toàn bộ tuyến]
    H --> I[ViewModel chuyển danh sách sang GeoPoint]
    I --> J[Compose và AndroidView]
    J --> K[osmdroid dựng overlay và vẽ tuyến]
```

- Callback nhận vị trí trên Main và gửi không chặn. Khi bộ đệm đầy, điểm bị từ chối được ghi cảnh báo. Cam kết chốt phiên áp dụng cho các điểm đã được nhận vào hàng đợi và qua bộ lọc.
- Collector trên Default thực hiện đọc điểm cuối, lọc và lưu tuần tự. Các DAO suspend chạy qua cơ chế thực thi của Room. Observer Room và phần vẽ bản đồ có thể chạy cùng lúc với xử lý các điểm tiếp theo.
- Tạm dừng tay đóng đầu vào. Tiếp tục chờ collector trước đó hoàn tất. Kết thúc đóng đầu vào, chờ collector và chốt số liệu từ Room. Hủy chờ collector trước khi xóa activity.
- Luồng trực tiếp truy vấn toàn bộ tuyến theo activity và timestamp. Chỉ mục hiện có trên activity; bước chuyển RoutePoint sang GeoPoint và dựng polyline nhận cả danh sách. Chi phí xử lý danh sách tăng theo số điểm trong mỗi lần cập nhật. Cần đo riêng trước khi kết luận ảnh hưởng lên thời gian vẽ.
- Các tài nguyên chia sẻ cần xem lại khi tối ưu gồm trạng thái được cập nhật bởi ticker, dữ liệu cảm biến và ranh giới đóng đầu vào khi callback đang gửi. Kịch bản hiện có kiểm tra Kết thúc, Tạm dừng/Tiếp tục và Hủy khi còn điểm chờ.

Benchmark A/B về tính toàn vẹn đã cho kết quả 1/5 và 5/5 điểm trong ca chặn lượt ghi thứ hai trên emulator. Benchmark B về hiệu năng ban đầu ghi 24/24 điểm ở nhịp 3 giây trong cả hai chế độ màn hình. Bài đo dừng ở ViewModel, chưa đo osmdroid. Dùng `GpsStopIntegrationTest` và `GpsPipelineBenchmarkTest` trên emulator để chạy lại.

## Điều phối coroutine và ranh giới Kết thúc

Callback Fused chạy trên main looper và dùng `trySend`, nên callback không chờ lượt ghi Room. `callbackFlow` tạo bộ đệm hữu hạn. Khi đầy, `trySend` thất bại ngay và app ghi cảnh báo `GPS buffer full`. Khi đã đóng, callback đến muộn bị từ chối theo ranh giới phiên. Collector trên `Dispatchers.Default` xử lý một fix tại một thời điểm. Room thực thi DAO suspend bên ngoài phần tính toán tuần tự. Ticker và điều khiển vòng đời chạy trên Main, còn quan sát Room và giao diện có thể tiến triển trong khi collector đang xử lý một fix khác. [Kotlin callbackFlow](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/callback-flow.html) · [Kotlin trySend](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-send-channel/try-send.html)

Lệnh Kết thúc hoàn thành tín hiệu `stopInput` để đóng kênh. Các lượt gửi đã thành công trước khi đóng được giữ và collector tiếp tục đọc. Service đợi `locationJob.join()` rồi chốt từ Room. Nếu ghi GPS báo lỗi, service giữ bản ghi để khôi phục và bỏ tín hiệu thành công. Không nên tăng số collector vì mỗi fix dùng điểm trước đó để lọc nhiễu và cộng quãng đường. [Kotlin SendChannel.close](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-send-channel/close.html)

Trong tải dồn 512 lượt, bộ đệm tiếp nhận một điểm đã ghi, một điểm ở collector và 64 điểm chờ. 446 lượt gửi còn lại bị từ chối do đầy, tách khỏi số điểm đã nhận nhưng bị lọc và số điểm đã nhận nhưng chưa lưu. Kết quả 66/66 xác nhận ranh giới chốt trong thử nghiệm. Mặc định 64 là giá trị thư viện trong môi trường này. [Kotlin Channel.BUFFERED](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-channel/-factory/-b-u-f-f-e-r-e-d.html)

Kiểm thử tích hợp giữ lượt ghi thứ hai, chốt phiên, đợi producer đóng rồi gửi thêm một điểm và xác minh kết quả báo kênh đã đóng. Ca phục hồi tín hiệu để ticker của service nhận ra khoảng gián đoạn, gửi lại một fix hợp lệ, kiểm tra cờ tín hiệu và xác nhận Room lưu đúng cả hai điểm. Nguồn giả kiểm tra chuyển trạng thái của service và luồng ghi.
