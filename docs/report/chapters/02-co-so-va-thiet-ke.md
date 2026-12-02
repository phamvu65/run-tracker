# CHƯƠNG 2. CƠ SỞ LÝ THUYẾT VÀ THIẾT KẾ LẬP LỊCH ĐA LUỒNG

Chương này trình bày các khái niệm chuẩn về đa luồng, lập lịch và đồng bộ hóa. Các mục từ 2.5 phân tích cách những nguyên tắc đó được vận dụng vào pipeline GPS của RunTracker.

## 2.1. Cơ sở lý thuyết về đa luồng trong Android

### 2.1.1. Tiến trình, thread và luồng giao diện

Tiến trình chứa không gian địa chỉ và các tài nguyên của ứng dụng. Các luồng có ngăn xếp và trạng thái thực thi riêng, đồng thời chia sẻ nhiều dữ liệu trong tiến trình. Luồng chính Android xử lý hàng đợi sự kiện và cập nhật giao diện. Các luồng nền có thể đảm nhiệm tác vụ tính toán hoặc nhập xuất. Dịch vụ tiền cảnh giữ vòng đời công việc người dùng có thể nhận biết qua thông báo. Việc chọn ngữ cảnh thực thi là quyết định riêng của ứng dụng [1, 3, 10].

### 2.1.2. Tuần tự, đồng thời và song song

Xử lý tuần tự thực hiện các bước theo một thứ tự xác định. Xử lý đồng thời cho phép nhiều tác vụ cùng tiến triển trong một khoảng thời gian, kể cả khi chúng lần lượt dùng cùng một lõi. Xử lý song song xảy ra khi nhiều luồng thực thi cùng lúc trên các lõi khác nhau. Công việc có phụ thuộc dữ liệu cần giữ thứ tự ở đoạn phụ thuộc [1, 2].

### 2.1.3. CPU đa lõi, tranh chấp và chuyển ngữ cảnh

Nhiều lõi cho phép nhiều luồng chạy song song. Lợi ích phụ thuộc lượng việc độc lập. Tranh chấp bộ nhớ, bộ đệm, thiết bị nhập xuất và chi phí chuyển ngữ cảnh có thể làm giảm tốc độ đạt được. Việc tăng số luồng cần được cân nhắc cùng các phụ thuộc giữa công việc [2, 3].

## 2.2. Cơ sở lý thuyết về lập lịch tác vụ

### 2.2.1. Mục tiêu của lập lịch

Lập lịch xác định công việc nào có thể chạy, khi nào và theo điều kiện nào. Mô hình tối thiểu dùng thời điểm xuất hiện, thời lượng phục vụ và quan hệ phụ thuộc. Thời gian đáp ứng của pipeline gồm thời gian chờ và thực thi tại nhiều chặng. Thiết kế cần xét cả những lần chờ lâu và điều kiện hoàn tất, vì cùng thời gian trung bình có thể đi kèm các mức khác nhau về p95 hoặc tỷ lệ lưu [2].

### 2.2.2. Hệ điều hành và tầng ứng dụng

Hệ điều hành chọn luồng sẵn sàng cho CPU. Tầng ứng dụng đặt thứ tự, ràng buộc và ngữ cảnh cho các tác vụ của mình. Với coroutine, bộ điều phối phân công việc lên các luồng thực thi theo ngữ cảnh. Hình 2.1 minh họa các vai trò thường gặp trên Android [1, 3].

{{figure:2.1|dispatch.png|Điều phối coroutine và các ngữ cảnh thực thi|Minh họa theo tài liệu Android và Kotlin [1, 3, 11].}}

### 2.2.3. Các chính sách lập lịch liên quan

Bảng 2.1 tổng hợp các chính sách chuẩn. FIFO phục vụ theo thứ tự đến. Các chính sách theo độ dài dùng thời lượng ước tính hoặc thời lượng còn lại. Round Robin chia thời gian thành lát. Hàng đợi ưu tiên chọn theo mức ưu tiên, còn MLFQ điều chỉnh mức đó theo hành vi thực thi. Trong lập lịch thời gian thực, EDF chọn hạn hoàn thành gần nhất và Rate Monotonic gán ưu tiên cao hơn cho tác vụ tuần hoàn có chu kỳ ngắn hơn [2, 18, 19].

{{table:2.1|Các chính sách lập lịch chuẩn}}
| Chính sách | Quy tắc chọn | Điều kiện hoặc đánh đổi |
| --- | --- | --- |
| FIFO / FCFS | Tác vụ đến trước được phục vụ trước | Dễ theo dõi thứ tự. Việc dài có thể làm các việc sau chờ lâu |
| SJF / SRTF | Chọn thời gian thực thi hoặc thời gian còn lại ngắn nhất | Cần biết hoặc ước lượng chi phí. Việc dài có thể chờ lâu |
| Ưu tiên / MLFQ | Chọn mức ưu tiên cao nhất. MLFQ thay đổi mức dựa trên hành vi chạy | Cần cơ chế hạn chế việc ưu tiên thấp chờ quá lâu |
| Round Robin | Mỗi tác vụ sẵn sàng được cấp một lát thời gian theo vòng | Hỗ trợ khả năng đáp ứng. Lát quá ngắn làm tăng chi phí chuyển ngữ cảnh |
| EDF / Rate Monotonic | Hạn gần nhất hoặc chu kỳ ngắn nhất được ưu tiên | Khả năng đáp ứng hạn phụ thuộc mô hình và giả định của hệ thống |
{{note:Nguồn lý thuyết [2, 18, 19].}}

## 2.3. Kotlin Coroutines và cơ chế điều phối

### 2.3.1. Coroutine, suspension và resumption

Coroutine là đơn vị công việc do thư viện điều phối. Khi chờ kết quả bất đồng bộ, coroutine có thể tạm dừng và nhường luồng cho công việc khác. Khi kết quả sẵn sàng, công việc tiếp tục theo ngữ cảnh điều phối. Khả năng tạm dừng và việc lựa chọn luồng thực thi là hai thuộc tính riêng [3, 11].

### 2.3.2. CoroutineScope, Job và Structured Concurrency

Phạm vi coroutine gắn vòng đời của công việc với thành phần chịu trách nhiệm. Một tác vụ có thể được theo dõi, chờ hoàn tất hoặc yêu cầu hủy. Đồng thời có cấu trúc tổ chức các tác vụ theo quan hệ cha–con để giới hạn tuổi thọ, truyền yêu cầu hủy và xử lý lỗi theo quy tắc của phạm vi [3, 4].

### 2.3.3. Dispatchers.Main, Default và IO

Bộ điều phối Main dành cho luồng giao diện. Default phù hợp với công việc tính toán. IO dành cho các tác vụ nhập xuất chặn. Với thư viện cung cấp truy vấn bất đồng bộ như Room, thời điểm và ngữ cảnh chạy truy vấn còn do cơ chế của thư viện quyết định [3, 11].

### 2.3.4. Channel, Flow và StateFlow

Kênh truyền phần tử giữa bên gửi và bên nhận. Flow biểu diễn luồng giá trị theo thời gian. StateFlow giữ trạng thái gần nhất để bên quan sát phản ánh trạng thái hiện hành. Khi cần giữ từng sự kiện, hệ thống phải quy định dung lượng đệm và cách xử lý lúc kênh đầy. Một bản trạng thái mới nhất có thể thay thế các giá trị hiển thị cũ nếu bản đó chứa thông tin cần thiết [5–8, 11].

### 2.3.5. So sánh thread và coroutine

Bảng 2.2 thể hiện vai trò của thread và coroutine. Coroutine giúp tổ chức công việc bất đồng bộ theo trình tự dễ đọc. Việc xử lý song song thực tế vẫn phụ thuộc thread và lõi CPU.

{{table:2.2|Thread và coroutine trong pipeline GPS}}
| Khía cạnh | Thread | Coroutine |
| --- | --- | --- |
| Đơn vị | Luồng thực thi hệ điều hành | Tác vụ điều phối trên thread |
| Chờ | Lệnh chặn giữ thread trong khi chờ | Hàm suspend có thể nhường thread |
| Vòng đời | Do luồng hoặc bộ thực thi quản lý | Phạm vi, theo dõi tác vụ, chờ hoặc hủy |
| Song song | Có thể chạy trên nhiều lõi | Phụ thuộc dispatcher và thread sẵn sàng |
| Ví dụ | Luồng chính nhận sự kiện giao diện | Tác vụ tạm dừng trong khi đợi truy vấn |
{{note:Nguồn [1, 3, 4, 16].}}

## 2.4. Đồng bộ hóa

### 2.4.1. Race condition và tính nhất quán

Điều kiện tranh chấp xuất hiện khi kết quả phụ thuộc vào thứ tự xen kẽ chưa được kiểm soát giữa các tác vụ. Một thao tác nguyên tử tác động như một bước đơn trong phạm vi được bảo vệ. Với quy trình nhiều bước, mỗi bước có thể an toàn riêng lẻ nhưng toàn bộ quy trình vẫn cần một thứ tự đồng bộ rõ ràng [6–8, 14].

### 2.4.2. Mutual exclusion, Mutex và Atomic

Loại trừ tương hỗ bảo vệ một vùng thao tác trên tài nguyên chung. Khóa tương hỗ dành cho coroutine có thể tạm dừng tác vụ đang chờ quyền truy cập. Biến nguyên tử phù hợp cho cập nhật nhỏ và độc lập. Một phương án khác là giao tài nguyên cho một tác vụ xử lý theo thứ tự, các tác vụ khác trao đổi qua thông điệp [14].

### 2.4.3. Producer–Consumer và backpressure

Mô hình bên gửi – bên nhận tổ chức công việc qua kênh. Bên gửi cung cấp sự kiện, bên nhận xử lý ở tốc độ riêng. Với bộ đệm hữu hạn, khi bộ đệm đầy, chính sách có thể chờ, từ chối lượt gửi hoặc thay thế dữ liệu theo đặc tính của luồng. Hình 2.2 minh họa một kênh dùng gửi không chặn [5–8].

{{figure:2.2|queue.png|Mô hình bên gửi – bên nhận với bộ đệm hữu hạn|Minh họa gửi không chặn và đóng kênh [5–8].}}

### 2.4.4. Graceful shutdown

Dừng có trật tự xác định mốc ngừng nhận, cho phép xử lý các phần tử đã được chấp nhận và xác nhận trạng thái cuối. Với kênh đóng bình thường, các phần tử đã vào kênh vẫn có thể được lấy ra. Tác vụ tổng hợp cần chờ chặng xử lý hoàn tất trước khi báo thành công [4, 7].

## 2.5. Thu thập và xử lý GPS

### 2.5.1. Location callback và foreground service

RunTracker dùng nguồn vị trí hợp nhất của Google Play services ở chế độ chính xác cao, với chu kỳ yêu cầu danh nghĩa 3 giây. Thời điểm cung cấp vị trí còn phụ thuộc thiết bị, quyền và điều kiện hệ thống. Dịch vụ tiền cảnh loại vị trí giữ phiên ghi theo điều kiện Android cho phép. Điểm đến được chuyển vào bộ đệm theo cơ chế gửi không chặn [9, 10, 16].



### 2.5.2. Lọc dữ liệu nhiễu

Bộ lọc dùng điểm hợp lệ cuối đã lưu làm mốc. Điểm bị loại nếu sai số vị trí vượt 25 m khi có thông tin sai số, thời điểm của điểm mới không lớn hơn điểm trước, hoặc tốc độ suy ra từ hai điểm vượt 7,0 m/s. Với điểm đầu tiên, điều kiện tốc độ giữa hai điểm chưa được áp dụng [16].



### 2.5.3. Quãng đường, tốc độ và pace

Quãng đường là tổng độ dài giữa các cặp điểm hợp lệ liên tiếp. Tốc độ của một đoạn bằng d / Δt khi Δt dương. Với đoạn có tốc độ từ 0,6 m/s, ứng dụng cộng thời gian tương ứng vào thời gian di chuyển. Nhịp độ chạy được biểu diễn bằng số phút trên một kilômét. Hai ngưỡng 7,0 m/s và 0,6 m/s lần lượt phục vụ loại nhiễu và nhận biết chuyển động [16].

## 2.6. Kiến trúc trước tối ưu

Đường dữ liệu cũ ở Hình 1.2 gồm nguồn vị trí, bộ đệm, chặng lọc, lưu và hiển thị. Lọc, cộng độ dài đoạn và chuyển đổi danh sách sử dụng CPU. Đọc và ghi chịu thêm chi phí của cơ sở dữ liệu. Dựng bản đồ cần luồng giao diện và hệ thống đồ họa. Vì các chặng có thể xen kẽ, độ trễ đến lượt vẽ cần được đo riêng với chi phí đọc dữ liệu.

Ở cấu hình A, thao tác Kết thúc hủy tác vụ thu thập. Việc ghi đang chờ có thể bị hủy, trong khi các điểm còn trong kênh chưa được xử lý. Hình 2.3 thể hiện trình tự ở ca giữ lại lượt ghi thứ hai [16, 17].



{{figure:2.3|finish-before.png|Trình tự Kết thúc ở cấu hình A khi lượt ghi bị giữ|Minh họa theo kịch bản đối chứng 5 điểm [16, 17].}}

## 2.7. Thiết kế kiến trúc tối ưu

Hình 2.4 trình bày hai thay đổi. Đường chốt đóng đầu vào và đợi công việc đã nhận. Đường dữ liệu cho bản đồ dùng projection tọa độ thay hai bước chuyển danh sách. Đường ghi vẫn giữ một collector và ghi từng điểm. Đường đọc dùng snapshot toàn tuyến theo hoạt động [16].

{{figure:2.4|to-be.png|Kiến trúc sau sửa Kết thúc và tối ưu truy vấn|Hai thay đổi trong thiết kế pipeline GPS [16].}}

Điểm được consumer xử lý qua Repository. Sau lần ghi, service cập nhật quãng đường và số lượng từ điểm đã nhận vào Room. Room có thể đánh thức luồng quan sát và ViewModel đưa dữ liệu lên bản đồ. Việc ghi tiếp không phải đợi bản đồ vẽ điểm trước. Tính đúng của dữ liệu lưu và độ kịp thời của giao diện được đánh giá theo hai tiêu chí.



## 2.8. Điều phối và quản lý hàng đợi GPS

Trong một khoảng, λ là số fix thử gửi mỗi giây, μ là tốc độ consumer hoàn thành. Nếu λ vượt μ trong một thời đoạn, số phần tử chờ tăng. Khi đến giới hạn K, producer có thể nhận thất bại. Trong ca tải dồn, lượt ghi thứ hai bị giữ, nên tốc độ hoàn thành tạm gần bằng 0. Một điểm đã ghi và một điểm đang xử lý nằm ngoài 64 vị trí chờ. Tổng tiếp nhận là 66. Chỉ số số điểm chờ trong phép đo đếm cao nhất số điểm đã đưa thành công vào kênh mà collector chưa bắt đầu nhận, kể cả điểm vừa được bàn giao [16, 17].

Mô hình tốc độ giải thích ca tải dồn trong từng khoảng. Nhịp nhận vị trí, chi phí ghi và công việc đồ họa có thể biến thiên. Hai nhịp đều và một ca đầy kênh chưa xác định tốc độ phục vụ cực đại hoặc xác suất từ chối dài hạn. Phép thử phân biệt bộ đệm đầy với kênh đã đóng để diễn giải đúng nguyên nhân của các lượt bị từ chối.

## 2.9. Đồng bộ khi kết thúc phiên

Khi người dùng chọn Kết thúc, dịch vụ theo dõi ghi nhận thời điểm kết thúc và đóng đầu vào GPS. Tác vụ thu thập xử lý tiếp các điểm đã vào kênh. Dịch vụ đợi các lượt ghi hoàn tất, kiểm tra lỗi rồi tổng hợp tuyến từ Room trước khi báo thành công. Với Hủy, dịch vụ đợi chặng ghi rồi xóa hoạt động. Hình 2.5 minh họa đường Kết thúc thành công [16].

{{figure:2.5|finish-after.png|Trình tự Kết thúc sau khi sửa lỗi|Minh họa theo quy trình đóng đầu vào, đợi và tổng hợp [16].}}



Quy trình dựa trên ba quan hệ thứ tự. Đóng kênh phân biệt các lượt đã được nhận với lượt đến sau. Tác vụ thu thập tiếp tục lọc và đợi lượt ghi của những điểm còn trong kênh. Bước tổng hợp chỉ bắt đầu khi tác vụ đó hoàn tất. Vì vậy, khi phiên chốt thành công, các điểm hợp lệ đã tiếp nhận và xử lý thành công đã có trong Room trước tín hiệu hoàn tất.

Khi ghi lỗi, dịch vụ giữ dữ liệu đã lưu để khôi phục và bỏ bước báo thành công. Việc ứng dụng bị buộc dừng nằm ngoài trường hợp kết thúc bình thường. Ba trạng thái phiên là chưa ghi, đang ghi và tạm dừng. Chốt phiên là một giai đoạn điều phối. Tạm dừng thủ công đóng đầu vào và Tiếp tục đợi lượt thu thập cũ hoàn tất. Tạm dừng tự động vẫn nghe nguồn vị trí để phát hiện di chuyển trở lại [16].

{{figure:2.6|states.png|Trạng thái phiên và giai đoạn chốt|Minh họa vòng đời ghi hoạt động [16].}}

## 2.10. Tối ưu truy vấn và xử lý tuyến

Đường đọc cũ lấy đủ tám trường của mỗi bản ghi điểm và chuyển đổi qua hai danh sách trước khi có tọa độ bản đồ. Đường đọc mới dùng phép chiếu để lấy hai trường vĩ độ và kinh độ, giữ cùng hoạt động và sắp theo thời điểm của điểm. Danh sách tọa độ được đưa đến màn hình ghi [16].



Với n hàng, số giá trị cột yêu cầu giảm từ 8n xuống 2n, tương đương 75%. Tỷ lệ này mô tả số giá trị logic yêu cầu. Số byte đọc từ đĩa, dung lượng heap và tỷ lệ giảm thời gian cần đo riêng. Hai bước tạo danh sách trung gian được bỏ. Tọa độ đầu ra và polyline vẫn cần tạo. Màn chi tiết cần độ cao, timestamp và tốc độ tiếp tục dùng dữ liệu đầy đủ.

Nếu Room phát lại m lần với nᵢ phần tử ở lần thứ i, số phần tử qua đường đọc có thành phần tỷ lệ với tổng nᵢ. Nếu mọi điểm đều phát xạ và tuyến tăng từ một lên n, tổng là n(n + 1)/2. Mô hình này lý giải động cơ giảm công việc trên mỗi hàng. Nó chưa bao hàm hợp nhất trạng thái, cache, sắp xếp hay chi phí vẽ.

## 2.11. Cập nhật giao diện và bản đồ

Khi hoạt động thay đổi, lớp trạng thái giao diện chuyển sang quan sát tuyến tương ứng. Bản đồ nhận danh sách tọa độ và làm mới đường vẽ. Việc phát trạng thái, cập nhật lớp bản đồ và bắt đầu vẽ xảy ra ở các thời điểm khác nhau [11, 16].

Bài đo đánh dấu lượt vẽ khi lớp bản đồ đã chứa điểm mới. Android FrameMetrics cung cấp thời lượng xử lý và ngân sách thời gian của khung hình ở cấp cửa sổ. Thời điểm khung hình thật sự được trình bày là một mốc riêng. Đo từ điểm GPS tới lúc trình bày cần liên kết bản cập nhật của tuyến với khung hình có chứa nó [12, 13, 16].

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
{{note:Tổng hợp kiến trúc và kết quả thực nghiệm [16, 17].}}

## 2.13. Tổng kết chương 2

Thiết kế giữ một collector xử lý theo phụ thuộc, tiếp nhận qua kênh hữu hạn và đóng đầu vào trước khi đợi chốt. Projection tách nhu cầu của đường bản đồ khỏi bản ghi GPS đầy đủ. Hai thay đổi được kiểm tra bằng các phép đối chứng riêng về tính toàn vẹn và hiệu năng.
