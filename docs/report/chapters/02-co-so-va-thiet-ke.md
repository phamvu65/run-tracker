# CHƯƠNG 2. CƠ SỞ LÝ THUYẾT VÀ THIẾT KẾ GIẢI PHÁP TỐI ƯU LẬP LỊCH ĐA LUỒNG

Chương này phân tích việc chọn ngữ cảnh thực thi, giữ thứ tự và đồng bộ vòng đời. Mã nguồn hiện hành được đối chiếu tại 6d9433f. Các mốc lịch sử dùng để giải thích những chỗ đã thay đổi [16].

## 2.1. Cơ sở lý thuyết về đa luồng trong Android

### 2.1.1. Tiến trình, thread và luồng giao diện

Tiến trình chứa không gian địa chỉ và các tài nguyên của ứng dụng. Các thread có ngăn xếp và bộ đếm lệnh riêng, đồng thời chia sẻ nhiều dữ liệu trong tiến trình. Luồng chính Android xử lý hàng đợi sự kiện và cập nhật giao diện. Worker thread phục vụ công việc bên ngoài luồng chính. Foreground service là một thành phần quản lý vòng đời công việc có thông báo. Nó không tự tạo worker để chạy tác vụ nền. Trong RunTracker, callback vị trí được chỉ định chạy trên Main looper. Collector GPS chạy trên Default theo scope của service [1, 3, 10, 16].

### 2.1.2. Tuần tự, đồng thời và song song

Tuần tự mô tả thứ tự thực hiện trong một chặng. Collector đợi xử lý điểm hiện tại xong mới bắt đầu điểm kế tiếp. Đồng thời nghĩa là nhiều công việc cùng tiến triển trong một khoảng thời gian. Ví dụ, callback gửi thêm điểm khi collector tạm dừng chờ Room. Song song nghĩa là nhiều thread thực sự chạy cùng lúc trên các lõi khác nhau. Trình tự ghi và tính toán được duy trì ngay cả khi Room, UI và callback xen kẽ về thời gian.

### 2.1.3. CPU đa lõi, tranh chấp và chuyển ngữ cảnh

Nhiều lõi tăng số thread có thể chạy đồng thời, nhưng lợi ích phụ thuộc khối lượng công việc độc lập. Cạnh tranh cache, bộ nhớ và I/O có thể làm chi phí chuyển ngữ cảnh và phối hợp tăng lên. Một coroutine tạm dừng khi chờ DAO có thể nhường thread cho công việc khác, song phần lọc vẫn phụ thuộc điểm trước. Đề tài đo chờ collector và thời gian đến Room để cân nhắc liệu thêm worker có giải quyết vấn đề quan sát được [2, 3, 11].

## 2.2. Cơ sở lý thuyết về lập lịch tác vụ

### 2.2.1. Mục tiêu của lập lịch

Lập lịch xác định công việc nào có thể chạy, khi nào và theo điều kiện nào. Mô hình tối thiểu dùng thời điểm xuất hiện, thời lượng phục vụ và quan hệ phụ thuộc. Thời gian đáp ứng của pipeline gồm thời gian chờ và thực thi tại nhiều chặng. Thiết kế cần xét cả những lần chờ lâu và điều kiện hoàn tất, vì cùng thời gian trung bình có thể đi kèm các mức khác nhau về p95 hoặc tỷ lệ lưu [2].

### 2.2.2. Hệ điều hành và tầng ứng dụng

Hệ điều hành chọn thread sẵn sàng để CPU thực thi. RunTracker gắn coroutine với dispatcher, đặt ranh giới dữ liệu vào và đợi tác vụ theo quan hệ phụ thuộc. Dispatcher điều phối coroutine trên một hoặc nhiều thread, còn các thread vẫn chịu lịch của hệ điều hành. Các ngữ cảnh của đường GPS được thể hiện trong Hình 2.1 [1–4].

{{figure:2.1|dispatch.png|Điều phối coroutine và các ngữ cảnh thực thi|Tổng hợp từ Android, Kotlin và mã nguồn [1, 3, 16].}}

### 2.2.3. FIFO, ưu tiên và điều phối hợp tác

FIFO giữ thứ tự những lần gửi thành công vào kênh. Nó không quyết định timestamp do thiết bị tạo. Nếu fix đến muộn với timestamp không lớn hơn điểm đã ghi, bộ lọc bỏ fix. Một hàng đợi ưu tiên đưa công việc khẩn lên trước, nhưng nếu áp cho từng fix, thứ tự điểm tham chiếu có thể đổi. Điều phối hợp tác cho phép công việc nhường thread tại các điểm tạm dừng hoặc kiểm tra hủy. Bảng 2.1 nối các khái niệm này với cách tổ chức ở RunTracker [2–4, 16].

{{table:2.1|Chính sách lập lịch và phạm vi áp dụng}}
| Chính sách | Điều kiện có lợi | RunTracker |
| --- | --- | --- |
| FIFO qua kênh | Công việc sau cần kết quả trước | Áp dụng cho các fix được tiếp nhận |
| Hàng đợi ưu tiên | Công việc độc lập có độ khẩn khác nhau | Xem xét cho UI hoặc tác vụ độc lập. Tránh vượt thứ tự fix |
| Round Robin | Chia lượt cho nhiều công việc sẵn sàng | Khái niệm hệ điều hành. Pipeline không tự cài thuật toán này |
| Điều phối hợp tác | Công việc có điểm chờ và có vòng đời | Dùng coroutine, chờ DAO và chờ Job |
{{note:Nguồn lý thuyết [2–4] và đối chiếu mã [16].}}

## 2.3. Kotlin Coroutines và cơ chế điều phối

### 2.3.1. Coroutine, suspension và resumption

Coroutine là đơn vị công việc do thư viện điều phối. Hàm suspend có thể tạm dừng mà không giữ thread chỉ để chờ. Khi kết quả sẵn sàng, phần tiếp theo chạy theo ngữ cảnh coroutine. Từ khóa suspend cho phép tạm dừng, còn việc chuyển ngữ cảnh phụ thuộc dispatcher hoặc cơ chế của thư viện. DAO suspend do Room cung cấp là ví dụ về thao tác bất đồng bộ ở chặng lưu [3, 11].

### 2.3.2. CoroutineScope, Job và Structured Concurrency

Scope gắn tuổi thọ của công việc với thành phần sở hữu. Service giữ CoroutineScope tạo từ SupervisorJob và Dispatchers.Default. locationJob theo dõi collector. stopInput là tín hiệu riêng để đóng nguồn. Việc tách tín hiệu đóng và Job thực thi cho phép ngừng nhận điểm mới trong khi vẫn lấy hết điểm chờ. join() chờ hoàn tất công việc. Biến routeWriteFailure giúp Finish nhận biết lỗi ghi đã xảy ra, còn CancellationException được truyền tiếp để giữ ngữ nghĩa hủy [3, 4, 16].

### 2.3.3. Dispatchers.Main, Default và IO

Dispatchers.Main gắn với luồng giao diện. Đường Finish bắt đầu trên Main.immediate và chuyển phần tổng hợp sang Default bằng withContext. Collector chạy trên Default theo scope của service. Dispatchers.IO phù hợp với I/O chặn cần điều phối ngoài Main. Với DAO suspend, Room đã nắm cơ chế thực thi truy vấn. Thêm coroutine IO cho mỗi lần ghi sẽ tạo thêm lớp điều phối và cần bằng chứng đo riêng [3, 11, 16].

### 2.3.4. Channel, Flow và StateFlow

Channel truyền phần tử giữa producer và consumer. callbackFlow kết nối callback vào Flow qua bộ đệm. Flow quan sát của Room dành cho danh sách đã lưu. MutableStateFlow trong TrackingSession giữ trạng thái phiên. TrackingViewModel chuyển giữa các Flow tuyến khi activity thay đổi. Việc hợp nhất các trạng thái giao diện có mục đích khác với việc tiếp nhận từng fix cần lưu. Hủy scope ngắt tác vụ theo vòng đời, trong khi quy trình Finish dùng close và join khi cần xử lý hết [4–8, 11, 16].

### 2.3.5. So sánh thread và coroutine

Bảng 2.2 thể hiện vai trò của thread và coroutine. Coroutine giúp tổ chức công việc bất đồng bộ theo trình tự dễ đọc. Việc xử lý song song thực tế vẫn phụ thuộc thread và lõi CPU.

{{table:2.2|Thread và coroutine trong pipeline GPS}}
| Khía cạnh | Thread | Coroutine |
| --- | --- | --- |
| Đơn vị | Luồng thực thi hệ điều hành | Tác vụ điều phối trên thread |
| Chờ | Lệnh chặn giữ thread trong khi chờ | Hàm suspend có thể nhường thread |
| Vòng đời | Thread hoặc executor | Scope, Job, cancel và join |
| Song song | Có thể chạy trên nhiều lõi | Phụ thuộc dispatcher và thread sẵn sàng |
| Ví dụ | Main looper tiếp nhận callback | Collector, quan sát Room và chốt phiên |
{{note:Nguồn [1, 3, 4, 16].}}

## 2.4. Đồng bộ hóa

### 2.4.1. Race condition và tính nhất quán

Race condition xuất hiện khi kết quả phụ thuộc thứ tự xen kẽ chưa được kiểm soát. Lỗi RunTracker ban đầu xảy ra giữa việc hủy job với việc ghi những phần tử đã nhận. Kết quả của trySend xác định ranh giới nhận từng fix. MutableStateFlow.update cập nhật trạng thái từ giá trị hiện tại. Tính nguyên tử của một lần cập nhật riêng lẻ không bao trùm cả quy trình gồm bộ đệm, Room và tín hiệu Finish. Hệ thống cần trình tự đóng, đợi và chốt [6–8, 14, 16].

### 2.4.2. Mutual exclusion, Mutex và Atomic

Loại trừ tương hỗ giới hạn số bên truy cập vùng tài nguyên chung. Mutex có thể cho coroutine tạm dừng khi chờ khóa. Biến atomic phù hợp với cập nhật nhỏ và độc lập. Pipeline GPS giữ trật tự ghi bằng một collector. synchronized(navigationLock) trong mã bảo vệ trạng thái điều hướng, còn MutableStateFlow.update cập nhật trạng thái phiên. Hai cơ chế đó được dùng ở phạm vi riêng [14, 16].

### 2.4.3. Producer–Consumer và backpressure

Producer là callback, consumer là coroutine xử lý fix. Khi consumer đang đợi DAO, producer vẫn đưa điểm vào bộ đệm. Trong Hình 2.2, send thành công đưa điểm vào tập đã tiếp nhận để lọc. Khi kênh đầy hoặc đóng, kết quả gửi thất bại. Với chính sách hữu hạn hiện tại, callback tránh treo chờ, lượng dữ liệu chờ có giới hạn và một số fix đến lúc quá tải có thể bị từ chối [5–8, 16].

{{figure:2.2|queue.png|Producer–Consumer và các kết quả gửi vào bộ đệm|Đối chiếu LocationClient và kịch bản tải dồn [16, 17].}}

### 2.4.4. Graceful shutdown

Dừng có trật tự xác định mốc nhận cuối, cho phép consumer xử lý dữ liệu còn lại và xác nhận trạng thái cuối. Kênh đóng bình thường vẫn cho nhận phần tử đã gửi cho đến khi hết. join() đặt bước tổng hợp sau công việc của collector. Bảo đảm này dùng khi Kết thúc bình thường và ghi thành công. Các tình huống lỗi và vòng đời bên ngoài được xem xét riêng [4, 7, 16].

## 2.5. Thu thập và xử lý GPS

### 2.5.1. Location callback và foreground service

FusedLocationClient yêu cầu mức chính xác cao với khoảng yêu cầu 3.000 ms. Khoảng tối thiểu là một nửa và setWaitForAccurateLocation(false) cho phép nguồn gửi theo chính sách đã cấu hình. Google Play services gọi LocationCallback trên Main looper đã chỉ định. Khoảng yêu cầu là tham số danh nghĩa. Nhịp giao thực còn tùy provider, hệ thống, quyền và thiết bị. Foreground service loại location giữ hoạt động ghi với thông báo trong điều kiện Android cho phép [9, 10, 16].

{{code:callback}}

### 2.5.2. Lọc dữ liệu nhiễu

Repository lấy điểm hợp lệ cuối đã lưu và gọi GpsTrackFilter.sanitize. Hàm sắp ứng viên theo timestamp và duy trì điểm hợp lệ trước. Điều kiện loại gồm accuracy lớn hơn 25 m nếu trường có giá trị, khoảng thời gian không dương, hoặc dịch chuyển chia thời gian vượt 7,0 m/s. Khi chưa có điểm trước, phép tính tốc độ giữa hai điểm chưa được áp dụng. Đây là bộ lọc theo ngưỡng và dữ liệu hợp lệ trước [16].

{{code:filter}}

### 2.5.3. Quãng đường, tốc độ và pace

movementBetween tính độ dài đoạn và khoảng thời gian. Quãng đường trực tiếp tăng bằng tổng độ dài các đoạn hợp lệ. Với đoạn có tốc độ từ 0,6 m/s, ứng dụng cộng phần thời gian di chuyển theo quy tắc mã nguồn. Tốc độ đoạn là d / Δt khi Δt dương. Pace biểu diễn số phút cho một kilômét, bằng thời gian tính bằng phút chia quãng đường tính bằng kilômét khi quãng đường dương. Ngưỡng 7,0 m/s phục vụ loại nhiễu, còn 0,6 m/s phục vụ phân loại chuyển động [16].

## 2.6. Kiến trúc trước tối ưu

Đường dữ liệu cũ ở Hình 1.2 gồm provider, callback, một collector, Repository, DAO và ViewModel. Lọc, cộng đoạn và ánh xạ danh sách sử dụng CPU. Đọc và ghi còn chịu chi phí truy vấn, điều phối và lưu trữ. Dựng bản đồ dùng luồng giao diện và hệ thống render. Vì các chặng có thể xen kẽ, thời gian đến lượt vẽ cần được đo riêng với chi phí SQL.

Ở mốc A, stopCollecting gọi locationJob.cancel(). Tác vụ ghi đang tạm dừng có thể bị hủy, hoặc collector có thể dừng khi vẫn còn điểm trong bộ đệm. Hình 2.3 thể hiện trình tự ở ca giữ lượt ghi thứ hai. Đối chứng tái tạo tình huống này một cách kiểm soát được [16, 17].

{{code:legacy}}

{{figure:2.3|finish-before.png|Trình tự Kết thúc ở mốc A trong ca ghi bị giữ|Đối chiếu stopCollecting ở dc485a1 và phép thử 1/5 [16, 17].}}

## 2.7. Thiết kế kiến trúc tối ưu

Hình 2.4 trình bày hai thay đổi. Đường chốt đóng đầu vào và đợi công việc đã nhận. Đường dữ liệu cho bản đồ dùng projection tọa độ thay hai bước chuyển danh sách. Đường ghi vẫn giữ một collector và ghi từng điểm. Đường đọc dùng snapshot toàn tuyến theo hoạt động [16].

{{figure:2.4|to-be.png|Kiến trúc sau sửa Finish và tối ưu truy vấn|Đối chiếu 5360871, c2b1048 và 6d9433f [16].}}

Điểm được consumer xử lý qua Repository. Sau lần ghi, service cập nhật quãng đường và số lượng từ điểm đã nhận vào Room. Room có thể đánh thức luồng quan sát và ViewModel đưa dữ liệu lên bản đồ. Việc ghi tiếp không phải đợi bản đồ vẽ điểm trước. Tính đúng của dữ liệu lưu và độ kịp thời của giao diện được đánh giá theo hai tiêu chí.

{{code:collect}}

## 2.8. Điều phối và quản lý hàng đợi GPS

Trong một khoảng, λ là số fix thử gửi mỗi giây, μ là tốc độ consumer hoàn thành. Nếu λ vượt μ trong một thời đoạn, số phần tử chờ tăng. Khi đến giới hạn K, producer có thể nhận thất bại. Trong ca tải dồn, lượt ghi thứ hai bị giữ, nên tốc độ hoàn thành tạm gần bằng 0. Một điểm đã ghi và một điểm đang xử lý nằm ngoài 64 vị trí chờ. Tổng tiếp nhận là 66. peak_pending trong benchmark đếm cao nhất số điểm đã đưa thành công vào kênh mà collector chưa bắt đầu nhận, kể cả điểm vừa được bàn giao [16, 17].

Mô hình tốc độ giải thích ca tải dồn theo từng khoảng. Nguồn vị trí, chi phí ghi và công việc đồ họa có thể biến thiên. Kết quả hai nhịp đều và một ca đầy kênh chưa xác định μ cực đại hoặc xác suất từ chối dài hạn. Cảnh báo GPS buffer full cung cấp dấu vết quá tải. Mã ứng dụng chưa xuất bộ đếm phiên cho mọi lần từ chối. Benchmark có đếm riêng và kiểm tra chính sách khi kênh đã đầy hoặc đã đóng.

## 2.9. Đồng bộ khi kết thúc phiên

Khi nhận Finish, finishing được đặt để tránh lệnh mới, service ghi endTime và hoàn tất stopLocationInput. Tín hiệu hoàn tất làm đóng kênh. Việc gỡ callback nằm trong finally. Collector tiếp tục cho đến khi kênh hết điểm. Service đợi restoreJob, locationJob và các job liên quan. Với Finish, service kiểm tra routeWriteFailure, flush dữ liệu cần thiết, tổng hợp trên Default, xóa trạng thái khôi phục rồi gọi activityFinished. Với Hủy, service đợi consumer rồi xóa activity. Hình 2.5 minh họa nhánh thành công, còn Phụ lục A trình bày thuật toán rút gọn để kiểm tra [16].

{{figure:2.5|finish-after.png|Trình tự Kết thúc sau sửa lỗi|Đối chiếu LocationClient và LocationTrackingService tại 6d9433f [16].}}

{{code:finish}}

Có ba điều kiện để lập luận tính đúng. Thứ nhất, close phân tách những lần gửi thành công với lần gửi đến sau khi kênh đóng. Thứ hai, consumer tiếp tục đọc phần tử đã có, lọc và đợi DAO. Thứ ba, join nối thời điểm consumer hoàn tất với việc tổng hợp từ Room. Vì vậy, ở ca đóng bình thường và báo thành công, những điểm đã tiếp nhận, hợp lệ và xử lý thành công đã nằm trong Room trước khi phát tín hiệu.

Khi ghi lỗi, collector lưu trạng thái lỗi và service bỏ nhánh báo thành công, giữ hoạt động đã ghi để khôi phục. Hủy ở cấp vòng đời, nguồn mất quyền hoặc ứng dụng bị buộc dừng có thể thay đổi giả định. Hình 2.6 dùng ba trạng thái đúng TrackingStatus. finishing là cờ và giai đoạn điều phối. Tạm dừng tay đóng đầu vào. Khi Tiếp tục, collector mới đợi collector cũ trước lúc prepare và mở nguồn. Tạm dừng tự động vẫn nghe tín hiệu để phát hiện di chuyển trở lại [16].

{{figure:2.6|states.png|Trạng thái phiên và giai đoạn chốt|Đối chiếu TrackingStatus và các đường xử lý Pause, Resume, Finish, Hủy [16].}}

## 2.10. Tối ưu truy vấn và xử lý tuyến

Entity route_points có tám trường gồm khóa chính, activityId, tọa độ, độ cao, tốc độ, độ chính xác và timestamp. Truy vấn cũ chọn SELECT *, Room ánh xạ RoutePointEntity, Repository chuyển thành RoutePoint và ViewModel chuyển từng điểm sang GeoPoint. Truy vấn mới chỉ chọn latitude và longitude, giữ điều kiện activityId và ORDER BY timestamp ASC, trả Flow<List<GeoPoint>> qua Room cho màn ghi [16].

{{code:queries}}

Với n hàng, số giá trị cột yêu cầu giảm từ 8n xuống 2n, tương đương 75%. Tỷ lệ này mô tả số giá trị logic yêu cầu. Số byte đọc từ đĩa, dung lượng heap và tỷ lệ giảm thời gian cần đo riêng. Hai bước tạo danh sách trung gian được bỏ. Tọa độ đầu ra và polyline vẫn cần tạo. Màn chi tiết cần độ cao, timestamp và tốc độ tiếp tục dùng dữ liệu đầy đủ.

Nếu Room phát lại m lần với nᵢ phần tử ở lần thứ i, số phần tử qua đường đọc có thành phần tỷ lệ với tổng nᵢ. Nếu mọi điểm đều phát xạ và tuyến tăng từ một lên n, tổng là n(n + 1)/2. Mô hình này lý giải động cơ giảm công việc trên mỗi hàng. Nó chưa bao hàm hợp nhất trạng thái, cache, sắp xếp hay chi phí vẽ.

## 2.11. Cập nhật giao diện và bản đồ

TrackingViewModel.liveTrace quan sát activityId, chuyển Flow bằng flatMapLatest và giữ trạng thái cho Compose. TrackingScreen đưa trace lên TrackingMap. OsmMap dùng Polyline.setPoints với tọa độ osmdroid. Cập nhật StateFlow, thay điểm overlay và bắt đầu draw là ba mốc khác nhau [11, 16].

OnDrawListener của bài đo đánh dấu lượt traversal khi overlay có điểm mới. FrameMetrics.TOTAL_DURATION đo thời lượng render và phát frame trong cửa sổ. DEADLINE là ngân sách frame khi API hỗ trợ. Kết thúc render, gửi frame, phân phối compositor và lúc hiển thị thực là các mốc riêng. Đối chứng dùng cụm “đến lượt vẽ có tuyến mới” cho marker, còn FrameMetrics là thống kê cửa sổ. Ghép từng fix với một frame xuất hiện cần phép đo bổ sung dựa trên FrameTimeline hoặc dấu tương quan phù hợp [12, 13, 16].

## 2.12. Đánh giá phương án tối ưu

Bảng 2.3 ghi quyết định theo độ đúng, độ trễ, thông lượng, chi phí bộ nhớ và bảo trì. Giữ collector đơn và ghi từng điểm phù hợp khi tải đều đã đo không tích tụ. Tách worker hoặc batch cần tiêu chí mới về thứ tự, flush, khôi phục và thời gian chờ.

{{table:2.3|Đánh giá các phương án tổ chức pipeline}}
| Phương án | Lợi ích có thể đạt | Chi phí và quyết định |
| --- | --- | --- |
| Một collector | Duy trì thứ tự, dễ kiểm tra Finish | Thông lượng phụ thuộc từng lượt ghi. Đang áp dụng |
| Producer–Consumer hữu hạn | Callback nhanh, giới hạn bộ nhớ | Có từ chối khi đầy. Đang áp dụng |
| Tách worker theo chặng | Chồng việc khi các chặng độc lập | Cần thứ tự và đồng bộ writer. Chưa có dấu hiệu tồn đọng ở tải đều |
| Batch Persistence | Giảm số lần gọi DAO | Tăng chờ theo lô, cần flush và khôi phục. Chưa áp dụng |
| Projection tọa độ | Giảm chuyển đổi và số cột | Số hàng còn tăng. Đã áp dụng cho màn ghi |
| Polyline tăng dần | Giảm công việc dựng lại tuyến | Cần xử lý xóa, phục hồi và đổi activity. Đề xuất |
| Điều phối UI theo tải | Có thể hợp nhất lần cập nhật | Cần ngưỡng độ cũ và phép đo overlay. Đề xuất |
{{note:Đối chiếu quyết định kỹ thuật với mã và dữ liệu [16, 17].}}

## 2.13. Tổng kết chương 2

Thiết kế giữ một collector xử lý theo phụ thuộc, tiếp nhận qua kênh hữu hạn và đóng đầu vào trước khi đợi chốt. Projection tách nhu cầu của đường bản đồ khỏi bản ghi GPS đầy đủ. Hai thay đổi được kiểm tra bằng các phép đối chứng riêng về tính toàn vẹn và hiệu năng.
