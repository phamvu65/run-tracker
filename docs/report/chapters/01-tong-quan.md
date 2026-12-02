# CHƯƠNG 1. TỔNG QUAN VỀ ĐỀ TÀI

Chương này phân tích RunTracker như một hệ thống nhận sự kiện liên tục. Bài toán được mô tả bằng dữ liệu, phụ thuộc và điều kiện chốt để lựa chọn giải pháp và thiết kế phép đo.

## 1.1. Bối cảnh nghiên cứu

Thiết bị di động tích hợp cảm biến vị trí, bản đồ và bộ nhớ lưu trữ nên có thể ghi lại các buổi chạy trong một ứng dụng. Dữ liệu vị trí là một chuỗi mẫu có timestamp, tọa độ và thông tin chất lượng. Số mẫu tăng theo thời lượng và phục vụ nhiều mục đích như tính quãng đường, hiển thị tương quan vị trí và lưu lịch sử hoạt động. Một điểm xuất hiện trên giao diện có thể vẫn cần được xác nhận bởi khâu lưu trữ.

Trên Android, luồng chính xử lý sự kiện giao diện và callback được đăng ký cho looper chính. Công việc chạy lâu trên ngữ cảnh này có thể làm tăng độ trễ phản hồi. Chuyển phần tính toán sang ngữ cảnh khác giải phóng Main, nhưng các chặng vẫn chia sẻ CPU, bộ nhớ và cơ sở dữ liệu. Khi nhiều tác vụ tăng đồng thời, chi phí phối hợp và sao chép danh sách có thể làm giảm lợi ích của việc thêm worker. Định vị liên tục còn sử dụng năng lượng của thiết bị. Các hướng dẫn nền tảng xem độ chính xác, tần suất và thời gian hoạt động của yêu cầu vị trí là các yếu tố cần cân nhắc [1, 9, 15].

Tính toàn vẹn là điều kiện trước khi so sánh hiệu năng. Một hệ thống trả tín hiệu Kết thúc sớm có thể trông nhanh trong phép đo nhưng kết quả còn thiếu điểm. Thời điểm báo hoàn tất của đề tài gắn với điều kiện lưu và chốt thành công. Độ trễ được đánh giá ở các chặng có mốc quan sát riêng để phân biệt hàng đợi, thao tác ghi và hiển thị.

## 1.2. Tổng quan ứng dụng RunTracker

RunTracker có màn hình ghi hoạt động chạy bộ. Dịch vụ theo dõi giữ vòng đời phiên, nhận vị trí từ Google Play services và cập nhật trạng thái. Điểm hợp lệ được ghi vào Room. Lớp truy cập dữ liệu cung cấp tọa độ cho lớp trạng thái giao diện. Đường chạy được vẽ trên bản đồ osmdroid trong màn hình Compose. Hình 1.1 thể hiện các thành phần chính [16].

{{figure:1.1|architecture.png|Các thành phần liên quan đến ghi tuyến trong RunTracker|Sơ đồ kiến trúc pipeline GPS của RunTracker [16].}}

Dịch vụ theo dõi nhận điểm, chuyển sang chặng lọc và lưu, rồi cập nhật trạng thái sau khi ghi thành công. Chặng hiển thị quan sát dữ liệu đã lưu và chuyển tọa độ lên bản đồ. Các lệnh Bắt đầu, Tạm dừng, Tiếp tục, Kết thúc và Hủy đi từ giao diện đến dịch vụ theo dõi. Phép thử thay nguồn vị trí bằng dữ liệu tổng hợp, đồng thời sử dụng dịch vụ, bộ lọc và cơ sở dữ liệu của ứng dụng.

Chỉ số chạy được cập nhật từ các cặp điểm hợp lệ liên tiếp. Quãng đường tăng theo độ dài các đoạn. Quy tắc chuyển động sử dụng tỷ số quãng đường trên thời gian để cộng thời gian di chuyển. Khi đóng phiên, ứng dụng tổng hợp lại từ dữ liệu đã lưu. Quyết định kỹ thuật quan trọng là số liệu cuối phải dựa trên tuyến đã ghi.

## 1.3. Hiện trạng và những vấn đề tồn tại

### 1.3.1. Đường đi của một điểm trước khi tối ưu

Hình 1.2 trình bày quy trình ban đầu. Nguồn vị trí chuyển mẫu vào một kênh có bộ đệm. Một tác vụ thu thập lấy điểm theo thứ tự và chuyển cho chặng lọc, ghi dữ liệu. Khi cơ sở dữ liệu thay đổi, chặng hiển thị đọc lại toàn bộ tuyến rồi chuyển đổi qua các danh sách trung gian. Khối lượng công việc ở chặng này tăng theo kích thước tuyến, kể cả khi chỉ có thêm một điểm [16].

{{figure:1.2|as-is.png|Luồng ghi và đọc tuyến trước tối ưu|Kiến trúc của cấu hình đối chứng trước tối ưu [16].}}

Ở phép đo lịch sử, tuyến kết thúc tại 600, 1.200 và 2.400 điểm. Room phát 27 lần trong mỗi ca. Số phần tử qua các lần phát tương ứng là 15.300, 30.900 và 62.100. Lượng phần tử tăng khoảng bốn lần khi cỡ tuyến tăng từ 600 lên 2.400. Chỉ số này phản ánh lượng công việc trong đường đọc. Độ trễ quan sát còn chịu tác động của lập lịch, truy vấn và đồ họa [17].

### 1.3.2. Ranh giới vòng đời và tình huống tải dồn

Ở cấu hình A, thao tác Kết thúc hủy tác vụ thu thập trong khi có thể còn điểm đang ghi và điểm chờ trong bộ đệm. Khi tổng hợp từ Room, kết quả chỉ chứa các điểm đã lưu xong. Trong ca giữ lượt ghi thứ hai, A lưu 1/5 điểm hợp lệ [16, 17].

Tải dồn là vấn đề riêng của bộ đệm hữu hạn. Khi tốc độ gửi tạm thời vượt tốc độ phục vụ, vị trí chưa được xử lý tích tụ. Khi hàng đợi đầy, lần gửi bị từ chối. Bảng 1.1 phân biệt việc từ chối tại đầu vào, loại mẫu bởi bộ lọc và mất dữ liệu đã tiếp nhận trong lỗi Kết thúc.

{{table:1.1|Vấn đề, nguyên nhân và bằng chứng}}
| Vấn đề | Nguyên nhân cần kiểm tra | Bằng chứng RunTracker |
| --- | --- | --- |
| Thiếu điểm lúc chốt | Hủy collector khi còn ghi hoặc còn điểm chờ | A lưu 1/5 trong ca giữ lượt ghi thứ hai |
| Công việc đọc tăng theo tuyến | Đọc toàn tuyến và chuyển đổi qua đối tượng trung gian | Ba cỡ tuyến phát tổng 15.300 đến 62.100 phần tử |
| Từ chối khi quá tải | Bộ đệm hữu hạn và lần ghi bị giữ | 446/512 lượt bị từ chối, 66 lượt được tiếp nhận |
| Độ trễ đến lượt vẽ biến động | Đọc, quan sát và vẽ cùng góp vào mốc đo | Các lượt B/C đổi xu hướng giữa các cỡ tuyến |
{{note:Nguồn đối chiếu [16, 17]. Chương 3 trình bày điều kiện đo và mẫu số.}}

## 1.4. Phát biểu bài toán

Đầu vào trực tuyến gồm chuỗi điểm F = (f₁, f₂, …), lệnh vòng đời và trạng thái đang ghi. Mỗi fᵢ mang vị trí, timestamp và trường đo chất lượng nếu nguồn cung cấp. Đầu ra gồm trạng thái phiên trực tiếp, tuyến hiển thị, các điểm đã lưu và kết quả tổng hợp khi hoạt động đóng thành công.

Với mỗi điểm, Eᵢ là việc gửi vào bộ đệm, Qᵢ là lúc collector nhận, Pᵢ là lọc theo điểm hợp lệ cuối, Wᵢ là ghi điểm hợp lệ và Uᵢ là quan sát danh sách cho giao diện. Với đường dữ liệu bình thường, Eᵢ đi trước Qᵢ, Pᵢ và Wᵢ. Pᵢ còn phụ thuộc dữ liệu hợp lệ hiện có trong Room. Uᵢ dựa trên lần phát có dữ liệu đã lưu. Nhiều lần ghi có thể dẫn đến số lần quan sát khác số mẫu nếu trạng thái được hợp nhất hoặc giao diện xử lý theo nhịp riêng.

Khi người dùng yêu cầu Kết thúc, gọi C là thời điểm kênh đóng, J là thời điểm collector kết thúc và S là thời điểm phát tín hiệu hoàn tất. Trình tự mục tiêu là C trước J, J trước S. Với một lần gửi thành công, nếu điểm qua bộ lọc và phiên chốt thành công, lượt lưu tương ứng phải hoàn thành trước S. Khi bộ đệm đầy hoặc kênh đã đóng, kết quả gửi cho biết điểm nằm ngoài tập đã tiếp nhận. Khi ghi lỗi, nhánh báo thành công không được sử dụng.

Tầng ứng dụng quyết định các quan hệ trên và giới hạn lượng công việc chờ trong bộ nhớ. Các mục tiêu đo gồm giảm trễ ở chặng đủ bằng chứng và hạn chế xử lý dư thừa trong khi duy trì thứ tự. Việc phân lịch thread vật lý cho CPU vẫn thuộc hệ điều hành [1, 2].

## 1.5. Mục tiêu nghiên cứu

Nghiên cứu thứ nhất kiểm chứng cơ chế đóng đầu vào và chờ collector. Điều kiện đạt trong kiểm thử là đủ số điểm hợp lệ đã nhận, đúng timestamp và báo hoàn tất sau phần ghi. Nghiên cứu thứ hai đo tác động của truy vấn chiếu hai cột. Điều kiện về tính đúng là danh sách tọa độ khớp đường đọc đầy đủ. Thành công về hiệu năng được đánh giá ở chặng đọc cô lập và đối chứng riêng với độ trễ giao diện.

Nghiên cứu bổ sung so sánh hai nhịp cấp, quan sát điểm chờ, kiểm thử khi bộ ghi bị giữ và đo phiên dài tắt màn hình. Các kịch bản này xác định phạm vi tải đã kiểm chứng. Ngưỡng tải chấp nhận được trong thực nghiệm cần được mô tả cùng nhịp, tính chất dữ liệu, thiết bị và tiêu chí đạt.

## 1.6. Đối tượng và phạm vi nghiên cứu

Đối tượng là pipeline GPS tầng ứng dụng của RunTracker, từ nguồn vị trí đến chặng lưu, kết thúc phiên và hiển thị trên bản đồ. Hai phép đối chứng tập trung vào trình tự đồng bộ và khối lượng đọc. GPS ngoài trời, độ chính xác định vị vật lý và mức tiêu thụ pin trên điện thoại nằm ngoài phạm vi. Phép đo tắt màn hình kiểm tra hành vi của dịch vụ trên emulator với đầu vào tổng hợp.

## 1.7. Phương pháp nghiên cứu

Nghiên cứu bắt đầu từ cấu hình A và tái hiện tình huống còn lượt ghi khi người dùng chọn Kết thúc. Cấu hình B sửa quy trình chốt. Cấu hình C giữ quy trình chốt của B và thay đường đọc đầy đủ bằng đường chỉ đọc tọa độ. Các phép đo lặp giữ cùng gói cài đặt và đầu vào. Một phép đo cô lập đánh giá chi phí đọc và chuyển đổi tọa độ [16, 17].

Mẫu thô, lượt làm nóng, tổng điểm, số lượt lặp và sự cố môi trường được lưu theo kịch bản. Dữ liệu lịch sử được dùng để đặt giả thuyết. Kết luận chính ưu tiên phép đo đối chứng lặp, phép đo cô lập và ca kiểm thử có điều kiện đạt rõ.

## 1.8. Tổng kết chương 1

Hai điểm cần can thiệp là ranh giới chốt khi việc ghi đang chờ và lượng dữ liệu đọc, chuyển đổi cho đường vẽ trực tiếp. Mô hình phụ thuộc giải thích vì sao một phần xử lý cần tuần tự trong khi callback, ghi và quan sát giao diện vẫn có thể tiến triển đồng thời. Chương 2 phát triển thiết kế theo các quan hệ đó.
