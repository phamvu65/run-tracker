# CHƯƠNG 2. CƠ SỞ LÝ THUYẾT VÀ THIẾT KẾ LẬP LỊCH ĐA LUỒNG

Chương này trình bày các khái niệm chuẩn về đa luồng, lập lịch và đồng bộ hóa. Các mục từ 2.5 phân tích cách những nguyên tắc đó được vận dụng vào pipeline GPS của RunTracker.

## 2.1. Cơ sở lý thuyết về đa luồng trong Android

### 2.1.1. Tiến trình, thread và luồng giao diện

Tiến trình chứa không gian địa chỉ và các tài nguyên của ứng dụng. Các luồng có ngăn xếp và trạng thái thực thi riêng, đồng thời chia sẻ nhiều dữ liệu trong tiến trình. Luồng chính Android xử lý hàng đợi sự kiện và cập nhật giao diện. Các luồng nền có thể đảm nhiệm tác vụ tính toán hoặc nhập xuất. Dịch vụ tiền cảnh giữ vòng đời công việc người dùng có thể nhận biết qua thông báo. Việc chọn ngữ cảnh thực thi là quyết định riêng của ứng dụng.

Luồng chính có vòng lặp lấy sự kiện từ hàng đợi. Nếu một lượt xử lý giữ luồng này quá lâu, sự kiện chạm và lần vẽ kế tiếp phải chờ. Tác vụ nền có thể chuẩn bị dữ liệu, còn việc cập nhật trực tiếp giao diện phải quay về luồng chính.

### 2.1.2. Tuần tự, đồng thời và song song

Xử lý tuần tự thực hiện các bước theo một thứ tự xác định. Xử lý đồng thời cho phép nhiều tác vụ cùng tiến triển trong một khoảng thời gian, kể cả khi chúng lần lượt dùng cùng một lõi. Xử lý song song xảy ra khi nhiều luồng thực thi cùng lúc trên các lõi khác nhau. Công việc có phụ thuộc dữ liệu cần giữ thứ tự ở đoạn phụ thuộc.

Bất đồng bộ mô tả việc bên gọi có thể tiếp tục làm việc trong khi chờ kết quả. Một thao tác có thể bất đồng bộ nhưng các phần việc bên trong vẫn được xử lý tuần tự. Ví dụ, nhận điểm mới và chờ ghi điểm trước có thể chồng lấn mà vẫn giữ thứ tự lưu.

### 2.1.3. CPU đa lõi, tranh chấp và chuyển ngữ cảnh

Nhiều lõi cho phép nhiều luồng chạy song song. Lợi ích phụ thuộc lượng việc độc lập. Tranh chấp bộ nhớ, bộ đệm, thiết bị nhập xuất và chi phí chuyển ngữ cảnh có thể làm giảm tốc độ đạt được. Việc tăng số luồng cần được cân nhắc cùng các phụ thuộc giữa công việc.

Tác vụ thiên về tính toán cần thời gian CPU, còn tác vụ thiên về nhập xuất thường chờ thiết bị hoặc dữ liệu. Tăng số luồng chỉ có thể rút ngắn phần việc chia được. Chuyển ngữ cảnh tốn thời gian lưu, khôi phục trạng thái và có thể làm giảm hiệu quả bộ nhớ đệm.

## 2.2. Cơ sở lý thuyết về lập lịch tác vụ

### 2.2.1. Mục tiêu của lập lịch

Lập lịch xác định công việc nào có thể chạy, khi nào và theo điều kiện nào. Mô hình tối thiểu dùng thời điểm xuất hiện, thời lượng phục vụ và quan hệ phụ thuộc. Thời gian đáp ứng của pipeline gồm thời gian chờ và thực thi tại nhiều chặng. Thiết kế cần xét cả những lần chờ lâu và điều kiện hoàn tất, vì cùng thời gian trung bình có thể đi kèm các mức khác nhau về p95 hoặc tỷ lệ lưu.

Thời gian chờ tính từ khi công việc sẵn sàng đến khi bắt đầu thực hiện. Thông lượng là số công việc hoàn tất trong một đơn vị thời gian. Độ trễ đầu cuối đo từ đầu vào đến kết quả đã chọn, nên có thể tăng dù thông lượng trung bình vẫn đạt. Cần định rõ mốc đo và ưu tiên giữa độ phản hồi, công bằng và hạn hoàn thành.

### 2.2.2. Hệ điều hành và tầng ứng dụng

Hệ điều hành chọn luồng sẵn sàng cho CPU. Tầng ứng dụng đặt thứ tự, ràng buộc và ngữ cảnh cho các tác vụ của mình. Với coroutine, bộ điều phối phân công việc lên các luồng thực thi theo ngữ cảnh. Hình 2.1 minh họa các vai trò thường gặp trên Android.

Trong lập lịch có ngắt, bộ lập lịch có thể lấy lại CPU trước khi tác vụ kết thúc. Điều phối hợp tác phụ thuộc vào việc tác vụ tự nhường hoặc đi đến điểm tạm dừng. Coroutine có thể tạm dừng hợp tác, trong khi luồng hệ điều hành đang thực thi coroutine vẫn chịu lịch có ngắt của hệ điều hành.

{{figure:2.1|dispatch.png|Điều phối coroutine và các ngữ cảnh thực thi|Các nhóm tác vụ và ngữ cảnh thực thi tương ứng.}}

### 2.2.3. Các chính sách lập lịch liên quan

Bảng 2.1 tổng hợp các chính sách chuẩn. FIFO phục vụ theo thứ tự đến. Các chính sách theo độ dài dùng thời lượng ước tính hoặc thời lượng còn lại. Round Robin chia thời gian thành lát. Hàng đợi ưu tiên chọn theo mức ưu tiên, còn MLFQ điều chỉnh mức đó theo hành vi thực thi. Trong lập lịch thời gian thực, EDF chọn hạn hoàn thành gần nhất và Rate Monotonic gán ưu tiên cao hơn cho tác vụ tuần hoàn có chu kỳ ngắn hơn.

SJF (Shortest Job First) chọn công việc ngắn nhất đang chờ. Biến thể có ngắt SRTF (Shortest Remaining Time First) xét thời gian còn lại. MLFQ (Multi-Level Feedback Queue) điều chỉnh mức ưu tiên dựa trên hành vi thực thi. EDF (Earliest Deadline First) dùng hạn tuyệt đối của từng công việc, còn Rate Monotonic gán ưu tiên cố định theo chu kỳ. Bảo đảm thời hạn phụ thuộc các giả định như số lõi, khả năng ngắt và thời gian thực thi.

{{table:2.1|Các chính sách lập lịch chuẩn}}
| Chính sách | Quy tắc chọn | Điều kiện hoặc đánh đổi |
| --- | --- | --- |
| FIFO / FCFS | Tác vụ đến trước được phục vụ trước | Dễ theo dõi thứ tự. Việc dài có thể làm các việc sau chờ lâu |
| SJF / SRTF | Chọn thời gian thực thi hoặc thời gian còn lại ngắn nhất | Cần biết hoặc ước lượng chi phí. Việc dài có thể chờ lâu |
| Ưu tiên / MLFQ | Chọn mức ưu tiên cao nhất. MLFQ thay đổi mức dựa trên hành vi chạy | Cần cơ chế hạn chế việc ưu tiên thấp chờ quá lâu |
| Round Robin | Mỗi tác vụ sẵn sàng được cấp một lát thời gian theo vòng | Hỗ trợ khả năng đáp ứng. Lát quá ngắn làm tăng chi phí chuyển ngữ cảnh |
| EDF / Rate Monotonic | Hạn gần nhất hoặc chu kỳ ngắn nhất được ưu tiên | Khả năng đáp ứng hạn phụ thuộc mô hình và giả định của hệ thống |

## 2.3. Kotlin Coroutines và cơ chế điều phối

### 2.3.1. Coroutine, suspension và resumption

Coroutine là đơn vị công việc do thư viện điều phối. Khi chờ kết quả bất đồng bộ, coroutine có thể tạm dừng và nhường luồng cho công việc khác. Khi kết quả sẵn sàng, công việc tiếp tục theo ngữ cảnh điều phối. Khả năng tạm dừng và việc lựa chọn luồng thực thi là hai thuộc tính riêng.

Khi tạm dừng, coroutine giữ trạng thái để tiếp tục từ vị trí đang chờ. Một lời gọi chặn vẫn chiếm luồng trong thời gian chờ, kể cả khi nằm bên trong coroutine. Vì vậy tác vụ nhập xuất cần cơ chế bất đồng bộ hoặc ngữ cảnh phù hợp với thao tác chặn.

### 2.3.2. CoroutineScope, Job và Structured Concurrency

Phạm vi coroutine gắn vòng đời của công việc với thành phần chịu trách nhiệm. Một tác vụ có thể được theo dõi, chờ hoàn tất hoặc yêu cầu hủy. Đồng thời có cấu trúc tổ chức các tác vụ theo quan hệ cha–con để giới hạn tuổi thọ, truyền yêu cầu hủy và xử lý lỗi theo quy tắc của phạm vi.

Tác vụ cha thường đợi tác vụ con trước khi hoàn tất. Yêu cầu hủy có thể truyền xuống các tác vụ con, còn cách lan truyền lỗi phụ thuộc quy tắc giám sát. Hủy coroutine có tính hợp tác. Vòng tính toán dài cần có điểm kiểm tra hủy để phản hồi kịp thời. Tín hiệu đóng đầu vào và yêu cầu hủy tác vụ thu thập phục vụ hai trường hợp khác nhau.

### 2.3.3. Dispatchers.Main, Default và IO

Bộ điều phối Main dành cho luồng giao diện. Default phù hợp với công việc tính toán. IO dành cho các tác vụ nhập xuất chặn. Với thư viện cung cấp truy vấn bất đồng bộ như Room, thời điểm và ngữ cảnh chạy truy vấn còn do cơ chế của thư viện quyết định.

Một lần chuyển ngữ cảnh đưa công việc sang nơi thực thi phù hợp. Phần xử lý vẫn tuần tự nếu các bước còn phụ thuộc nhau. Khi công việc rất nhỏ hoặc lớp lưu trữ đã quản lý thực thi bất đồng bộ, cần tính đến chi phí chuyển thêm trước khi quyết định.

### 2.3.4. Channel, Flow và StateFlow

Kênh truyền phần tử giữa bên gửi và bên nhận. Flow biểu diễn luồng giá trị theo thời gian. StateFlow giữ trạng thái gần nhất để bên quan sát phản ánh trạng thái hiện hành. Khi cần giữ từng sự kiện, hệ thống phải quy định dung lượng đệm và cách xử lý lúc kênh đầy. Một bản trạng thái mới nhất có thể thay thế các giá trị hiển thị cũ nếu bản đó chứa thông tin cần thiết.

Kênh phù hợp với các sự kiện cần xử lý theo từng phần tử. Với trạng thái, bên quan sát chậm có thể bỏ qua giá trị trung gian và nhận giá trị mới nhất. Nếu một giá trị chứa toàn bộ tuyến hiện hành, lần cập nhật kế tiếp vẫn thể hiện các điểm đã có. Nếu mỗi giá trị chỉ chứa một điểm mới, bỏ giá trị trung gian có thể làm thiếu đoạn tuyến.

### 2.3.5. So sánh thread và coroutine

Bảng 2.2 thể hiện vai trò của thread và coroutine. Coroutine giúp tổ chức công việc bất đồng bộ theo trình tự dễ đọc. Việc xử lý song song thực tế vẫn phụ thuộc thread và lõi CPU.

Khi đợi một truy vấn bất đồng bộ, coroutine có thể tạm dừng để luồng từng chạy nó xử lý việc khác. Khi có kết quả, bộ điều phối lên lịch phần còn lại. Vì vậy có thể có nhiều coroutine đang chờ hơn số luồng đang thực thi.

{{table:2.2|Thread và coroutine trong pipeline GPS}}
| Khía cạnh | Thread | Coroutine |
| --- | --- | --- |
| Đơn vị | Luồng thực thi hệ điều hành | Tác vụ điều phối trên thread |
| Chờ | Lệnh chặn giữ thread trong khi chờ | Hàm suspend có thể nhường thread |
| Vòng đời | Do luồng hoặc bộ thực thi quản lý | Phạm vi, theo dõi tác vụ, chờ hoặc hủy |
| Song song | Có thể chạy trên nhiều lõi | Phụ thuộc dispatcher và thread sẵn sàng |
| Ví dụ | Luồng chính nhận sự kiện giao diện | Tác vụ tạm dừng trong khi đợi truy vấn |

## 2.4. Đồng bộ hóa

### 2.4.1. Race condition và tính nhất quán

Điều kiện tranh chấp xuất hiện khi kết quả phụ thuộc vào thứ tự xen kẽ chưa được kiểm soát giữa các tác vụ. Một thao tác nguyên tử tác động như một bước đơn trong phạm vi được bảo vệ. Với quy trình nhiều bước, mỗi bước có thể an toàn riêng lẻ nhưng toàn bộ quy trình vẫn cần một thứ tự đồng bộ rõ ràng.

Ví dụ, nếu bước tổng hợp đọc tuyến trước khi lượt ghi cuối hoàn tất, số liệu cuối có thể thiếu điểm dù từng thao tác đọc và ghi đều hợp lệ. Tính nhất quán đòi hỏi quy định quan hệ thứ tự giữa các bước, chẳng hạn ghi thành công phải xảy ra trước khi báo phiên hoàn tất.

### 2.4.2. Mutual exclusion, Mutex và Atomic

Loại trừ tương hỗ bảo vệ một vùng thao tác trên tài nguyên chung. Khóa tương hỗ dành cho coroutine có thể tạm dừng tác vụ đang chờ quyền truy cập. Biến nguyên tử phù hợp cho cập nhật nhỏ và độc lập. Một phương án khác là giao tài nguyên cho một tác vụ xử lý theo thứ tự, các tác vụ khác trao đổi qua thông điệp.

Khóa bảo vệ đoạn cần cập nhật nhiều dữ liệu cùng nhau. Thao tác nguyên tử phù hợp với một thay đổi đơn lẻ như tăng bộ đếm. Giữ khóa lâu làm tăng thời gian chờ. Khi nhiều tài nguyên dùng khóa, thứ tự khóa nhất quán giúp tránh tình huống các tác vụ chờ lẫn nhau.

### 2.4.3. Producer–Consumer và backpressure

Mô hình bên gửi – bên nhận tổ chức công việc qua kênh. Bên gửi cung cấp sự kiện, bên nhận xử lý ở tốc độ riêng. Với bộ đệm hữu hạn, khi bộ đệm đầy, chính sách có thể chờ, từ chối lượt gửi hoặc thay thế dữ liệu theo đặc tính của luồng. Hình 2.2 minh họa một kênh dùng gửi không chặn.

Áp lực ngược xuất hiện khi bên nhận xử lý chậm hơn tốc độ gửi trong một khoảng. Tạm dừng bên gửi giúp giới hạn tốc độ phát. Từ chối hoặc thay thế phần tử giữ bên gửi tiếp tục nhưng làm thay đổi tập dữ liệu được xử lý. Với tuyến cần ghi đầy đủ, chính sách phải phân biệt điểm đã được nhận, điểm bị từ chối và điểm bị loại theo bộ lọc.

{{figure:2.2|queue.png|Mô hình bên gửi – bên nhận với bộ đệm hữu hạn|Minh họa gửi không chặn và đóng kênh.}}

### 2.4.4. Graceful shutdown

Dừng có trật tự xác định mốc ngừng nhận, cho phép xử lý các phần tử đã được chấp nhận và xác nhận trạng thái cuối. Với kênh đóng bình thường, các phần tử đã vào kênh vẫn có thể được lấy ra. Tác vụ tổng hợp cần chờ chặng xử lý hoàn tất trước khi báo thành công.

Hủy ngay phù hợp với công việc có thể bỏ, chẳng hạn cập nhật giao diện không còn hiển thị. Dừng có trật tự cần khi kết quả cuối phụ thuộc dữ liệu đang chờ. Nếu lưu thất bại hoặc tiến trình bị chấm dứt trước khi xong, điều kiện báo hoàn tất chưa được đáp ứng.

## 2.5. Thu thập và xử lý GPS

### 2.5.1. Location callback và foreground service

RunTracker dùng nguồn vị trí hợp nhất của Google Play services ở chế độ chính xác cao, với chu kỳ yêu cầu danh nghĩa 3 giây. Thời điểm cung cấp vị trí còn phụ thuộc thiết bị, quyền và điều kiện hệ thống. Dịch vụ tiền cảnh loại vị trí giữ phiên ghi theo điều kiện Android cho phép. Điểm đến được chuyển vào bộ đệm theo cơ chế gửi không chặn.

GNSS là tên chung của hệ thống định vị vệ tinh, trong đó GPS là một hệ thống. Nguồn vị trí hợp nhất có thể phối hợp nhiều tín hiệu. Mỗi mẫu có tọa độ, thời điểm đo và thông tin chất lượng nếu có. Thời điểm thiết bị đo vị trí và thời điểm ứng dụng nhận mẫu là hai mốc riêng trong phân tích độ trễ.



### 2.5.2. Lọc dữ liệu nhiễu

Bộ lọc dùng điểm hợp lệ cuối đã lưu làm mốc. Điểm bị loại nếu sai số vị trí vượt 25 m khi có thông tin sai số, thời điểm của điểm mới không lớn hơn điểm trước, hoặc tốc độ suy ra từ hai điểm vượt 7,0 m/s. Với điểm đầu tiên, điều kiện tốc độ giữa hai điểm chưa được áp dụng.

Lọc theo ngưỡng đánh đổi giữa giữ chi tiết tuyến và loại bỏ điểm sai. Ngưỡng chặt có thể bỏ điểm thật trong vùng tín hiệu yếu. Ngưỡng lỏng có thể giữ điểm nhảy vị trí và làm tăng quãng đường. Đánh giá độ chính xác của tuyến ngoài thực địa cần dữ liệu tham chiếu độc lập.



### 2.5.3. Quãng đường, tốc độ và pace

Quãng đường là tổng độ dài giữa các cặp điểm hợp lệ liên tiếp. Tốc độ của một đoạn bằng d / Δt khi Δt dương. Với đoạn có tốc độ từ 0,6 m/s, ứng dụng cộng thời gian tương ứng vào thời gian di chuyển. Nhịp độ chạy được biểu diễn bằng số phút trên một kilômét. Hai ngưỡng 7,0 m/s và 0,6 m/s lần lượt phục vụ loại nhiễu và nhận biết chuyển động.

Quãng đường và nhịp độ phụ thuộc tập điểm hợp lệ. Nếu khoảng thời gian giữa hai điểm bằng không hoặc âm, phép suy tốc độ không có ý nghĩa cho đoạn đó. Vì mỗi bước cần điểm hợp lệ liền trước, nếu xử lý dấu thời gian sai thứ tự thì kết quả lọc và tổng quãng đường có thể đổi.

## 2.6. Kiến trúc trước tối ưu

Đường dữ liệu cũ ở Hình 1.2 gồm nguồn vị trí, bộ đệm, chặng lọc, lưu và hiển thị. Lọc, cộng độ dài đoạn và chuyển đổi danh sách sử dụng CPU. Đọc và ghi chịu thêm chi phí của cơ sở dữ liệu. Dựng bản đồ cần luồng giao diện và hệ thống đồ họa. Vì các chặng có thể xen kẽ, độ trễ đến lượt vẽ cần được đo riêng với chi phí đọc dữ liệu.

Về mặt trình tự, luồng cũ có thể tính kết quả ngay khi chưa xác nhận hoàn tất chặng ghi. Về mặt chi phí, việc tái tạo toàn bộ danh sách đưa phần việc phụ thuộc chiều dài tuyến vào mỗi lần làm mới. Do hai nguyên nhân này tác động lên các đầu ra khác nhau, cần đối chứng riêng tính toàn vẹn và hiệu năng.

Ở cấu hình A, thao tác Kết thúc hủy tác vụ thu thập. Việc ghi đang chờ có thể bị hủy, trong khi các điểm còn trong kênh chưa được xử lý. Hình 2.3 thể hiện trình tự ở ca giữ lại lượt ghi thứ hai.



{{figure:2.3|finish-before.png|Trình tự Kết thúc ở cấu hình A khi lượt ghi bị giữ|Minh họa theo kịch bản đối chứng 5 điểm.}}

## 2.7. Thiết kế kiến trúc tối ưu

Hình 2.4 trình bày hai thay đổi. Đường chốt đóng đầu vào và đợi công việc đã nhận. Đường dữ liệu cho bản đồ dùng projection tọa độ thay hai bước chuyển danh sách. Đường ghi vẫn giữ một collector và ghi từng điểm. Đường đọc dùng snapshot toàn tuyến theo hoạt động.

Bộ đệm cho phép đường nhận và đường xử lý tiến triển với tốc độ khác nhau. Một tác vụ thu thập giữ quyền xử lý tuần tự ở đoạn lọc và ghi. Chặng hiển thị quan sát kết quả từ cơ sở dữ liệu với nhịp riêng. Cách tổ chức này giữ phụ thuộc cần thiết và để phần vẽ tiến triển độc lập với lượt ghi tiếp theo.

{{figure:2.4|to-be.png|Kiến trúc sau sửa Kết thúc và tối ưu truy vấn|Hai thay đổi trong thiết kế pipeline GPS.}}

Điểm được consumer xử lý qua Repository. Sau lần ghi, service cập nhật quãng đường và số lượng từ điểm đã nhận vào Room. Room có thể đánh thức luồng quan sát và ViewModel đưa dữ liệu lên bản đồ. Việc ghi tiếp không phải đợi bản đồ vẽ điểm trước. Tính đúng của dữ liệu lưu và độ kịp thời của giao diện được đánh giá theo hai tiêu chí.



## 2.8. Điều phối và quản lý hàng đợi GPS

Trong một khoảng, λ là số fix thử gửi mỗi giây, μ là tốc độ consumer hoàn thành. Nếu λ vượt μ trong một thời đoạn, số phần tử chờ tăng. Khi đến giới hạn K, producer có thể nhận thất bại. Trong ca tải dồn, lượt ghi thứ hai bị giữ, nên tốc độ hoàn thành tạm gần bằng 0. Một điểm đã ghi và một điểm đang xử lý nằm ngoài 64 vị trí chờ. Tổng tiếp nhận là 66. Chỉ số số điểm chờ trong phép đo đếm cao nhất số điểm đã đưa thành công vào kênh mà collector chưa bắt đầu nhận, kể cả điểm vừa được bàn giao.

Trong mô hình hàng đợi, số phần tử chờ thay đổi theo số lượt nhận trừ số lượt bắt đầu xử lý. Bộ đệm lớn hơn hấp thụ đợt dồn dài hơn nhưng có thể tăng bộ nhớ dùng và thời gian chờ của điểm cuối. Tốc độ đến trung bình thấp hơn tốc độ phục vụ trung bình vẫn có thể đi kèm quá tải ngắn hạn khi lượt ghi bị giữ.

Mô hình tốc độ giải thích ca tải dồn trong từng khoảng. Nhịp nhận vị trí, chi phí ghi và công việc đồ họa có thể biến thiên. Hai nhịp đều và một ca đầy kênh chưa xác định tốc độ phục vụ cực đại hoặc xác suất từ chối dài hạn. Phép thử phân biệt bộ đệm đầy với kênh đã đóng để diễn giải đúng nguyên nhân của các lượt bị từ chối.

## 2.9. Đồng bộ khi kết thúc phiên

Khi người dùng chọn Kết thúc, dịch vụ theo dõi ghi nhận thời điểm kết thúc và đóng đầu vào GPS. Tác vụ thu thập xử lý tiếp các điểm đã vào kênh. Dịch vụ đợi các lượt ghi hoàn tất, kiểm tra lỗi rồi tổng hợp tuyến từ Room trước khi báo thành công. Với Hủy, dịch vụ đợi chặng ghi rồi xóa hoạt động. Hình 2.5 minh họa đường Kết thúc thành công.

Kết thúc có điều kiện thành công rõ ràng. Cần lưu đủ các điểm hợp lệ đã tiếp nhận, giữ đúng thứ tự và tính số liệu từ tuyến đã ghi. Thời gian chốt có thể tăng theo công việc tồn đọng. Tín hiệu báo hoàn tất chỉ có giá trị khi các điều kiện đó đã được xác nhận.

{{figure:2.5|finish-after.png|Trình tự Kết thúc sau khi sửa lỗi|Minh họa theo quy trình đóng đầu vào, đợi và tổng hợp.}}



Quy trình dựa trên ba quan hệ thứ tự. Đóng kênh phân biệt các lượt đã được nhận với lượt đến sau. Tác vụ thu thập tiếp tục lọc và đợi lượt ghi của những điểm còn trong kênh. Bước tổng hợp chỉ bắt đầu khi tác vụ đó hoàn tất. Vì vậy, khi phiên chốt thành công, các điểm hợp lệ đã tiếp nhận và xử lý thành công đã có trong Room trước tín hiệu hoàn tất.

Khi ghi lỗi, dịch vụ giữ dữ liệu đã lưu để khôi phục và bỏ bước báo thành công. Việc ứng dụng bị buộc dừng nằm ngoài trường hợp kết thúc bình thường. Ba trạng thái phiên là chưa ghi, đang ghi và tạm dừng. Chốt phiên là một giai đoạn điều phối. Tạm dừng thủ công đóng đầu vào và Tiếp tục đợi lượt thu thập cũ hoàn tất. Tạm dừng tự động vẫn nghe nguồn vị trí để phát hiện di chuyển trở lại.

{{figure:2.6|states.png|Trạng thái phiên và giai đoạn chốt|Minh họa vòng đời ghi hoạt động.}}

## 2.10. Tối ưu truy vấn và xử lý tuyến

Đường đọc cũ lấy đủ tám trường của mỗi bản ghi điểm và chuyển đổi qua hai danh sách trước khi có tọa độ bản đồ. Đường đọc mới dùng phép chiếu để lấy hai trường vĩ độ và kinh độ, giữ cùng hoạt động và sắp theo thời điểm của điểm. Danh sách tọa độ được đưa đến màn hình ghi.

Trong truy vấn quan hệ, phép chọn giữ các hàng thỏa điều kiện, còn phép chiếu lấy các cột cần thiết. Hai cấu hình so sánh giữ cùng tập hàng và thứ tự. Việc giảm cột có thể giảm ánh xạ và cấp phát đối tượng, trong khi đường quan sát vẫn có thể đọc lại toàn bộ tập kết quả khi bảng liên quan thay đổi.



Với n hàng, số giá trị cột yêu cầu giảm từ 8n xuống 2n, tương đương 75%. Tỷ lệ này mô tả số giá trị logic yêu cầu. Số byte đọc từ đĩa, dung lượng heap và tỷ lệ giảm thời gian cần đo riêng. Hai bước tạo danh sách trung gian được bỏ. Tọa độ đầu ra và polyline vẫn cần tạo. Màn chi tiết cần độ cao, timestamp và tốc độ tiếp tục dùng dữ liệu đầy đủ.

Nếu Room phát lại m lần với nᵢ phần tử ở lần thứ i, số phần tử qua đường đọc có thành phần tỷ lệ với tổng nᵢ. Nếu mọi điểm đều phát xạ và tuyến tăng từ một lên n, tổng là n(n + 1)/2. Mô hình này lý giải động cơ giảm công việc trên mỗi hàng. Nó chưa bao hàm hợp nhất trạng thái, cache, sắp xếp hay chi phí vẽ.

## 2.11. Cập nhật giao diện và bản đồ

Khi hoạt động thay đổi, lớp trạng thái giao diện chuyển sang quan sát tuyến tương ứng. Bản đồ nhận danh sách tọa độ và làm mới đường vẽ. Việc phát trạng thái, cập nhật lớp bản đồ và bắt đầu vẽ xảy ra ở các thời điểm khác nhau.

Khung hình được chuẩn bị theo nhịp làm tươi của màn hình. Một lượt vẽ có thể chậm vì luồng chính đang xử lý việc khác, vì thao tác đồ họa hoặc vì khung hình chờ khâu trình bày. Do đó cần đo riêng thời điểm có dữ liệu, thời điểm vẽ và thời điểm khung hình xuất hiện nếu muốn quy lợi ích về đúng chặng.

Bài đo đánh dấu lượt vẽ khi lớp bản đồ đã chứa điểm mới. Android FrameMetrics cung cấp thời lượng xử lý và ngân sách thời gian của khung hình ở cấp cửa sổ. Thời điểm khung hình thật sự được trình bày là một mốc riêng. Đo từ điểm GPS tới lúc trình bày cần liên kết bản cập nhật của tuyến với khung hình có chứa nó.

## 2.12. Đánh giá phương án tối ưu

Bảng 2.3 ghi quyết định theo độ đúng, độ trễ, thông lượng, chi phí bộ nhớ và bảo trì. Giữ collector đơn và ghi từng điểm phù hợp khi tải đều đã đo không tích tụ. Tách worker hoặc batch cần tiêu chí mới về thứ tự, flush, khôi phục và thời gian chờ.

Có thể nhóm quyết định theo phần việc tác động. Đổi bộ đệm ảnh hưởng tiếp nhận. Đổi cách ghi ảnh hưởng độ trễ lưu và chốt phiên. Đổi truy vấn ảnh hưởng khối lượng đọc. Đổi nhịp hiển thị ảnh hưởng độ mới của bản đồ. Phép đối chứng giữ cố định các chặng còn lại để đánh giá từng thay đổi.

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
{{note:Tổng hợp kiến trúc và kết quả thực nghiệm.}}

## 2.13. Tổng kết chương 2

Thiết kế giữ một collector xử lý theo phụ thuộc, tiếp nhận qua kênh hữu hạn và đóng đầu vào trước khi đợi chốt. Projection tách nhu cầu của đường bản đồ khỏi bản ghi GPS đầy đủ. Hai thay đổi được kiểm tra bằng các phép đối chứng riêng về tính toàn vẹn và hiệu năng.

Các lý thuyết ở chương này xác định thứ tự, nơi chạy và điều kiện hoàn tất của từng chặng. Kết quả ở chương sau dùng các mốc tương ứng để kiểm tra việc giữ điểm, chi phí đọc và độ trễ quan sát.
