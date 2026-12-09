# Tiến độ tối ưu GPS của RunTracker

Kế hoạch gốc lưu cục bộ tại [WORKPLAN.md](WORKPLAN.md). Nhánh thực hiện là `codex/gps-session-finish`.

| Task | Nội dung | Trạng thái | Validation | Commit | Blocker |
|---|---|---|---|---|---|
| 01 | Audit và đối chứng | Completed | HEAD và origin khớp trước triển khai. Build, lint và APK test đạt. JVM 221 đạt, 1 bỏ qua. | B: `4c214f3` | |
| 02 | Đo pipeline đến bản đồ | Completed với giới hạn đo | Có chờ collector, ghi DAO, ViewModel, lượt vẽ và FrameMetrics cấp cửa sổ. | Đối chứng lặp | Chưa ghép điểm với frame trình bày. |
| 03 | Tuyến dài và kiểm thử tải | Completed với giới hạn đo | Hai nhịp lưu 72/72 điểm. Phiên tắt màn hình lưu 601/601 và 1.201/1.201 điểm theo thứ tự. | `625f1a7`, `ad27ff5`, báo cáo 60 phút | Lượt 60 phút có gián đoạn ngủ máy chủ. |
| 04 | Phân tích điểm nghẽn | Completed | Đã đo riêng đọc Room, CPU/PSS và frame cấp cửa sổ, xác định tải lặp do toàn tuyến. | Đối chứng lặp | |
| 05 | Chiến lược lập lịch | Completed | Đã chọn giữ collector tuần tự, ghi ngay và bỏ chuyển đổi tuyến trung gian. | `c2b1048` | |
| 06 | Triển khai tối ưu | Completed | Room trả tọa độ cho bản đồ. Build, lint, JVM và 6 ca Android đạt. | `c2b1048` | |
| 07 | Hồi quy và tải | Completed | 6 ca service đạt, gồm 66/66 điểm đã nhận khi tải dồn, từ chối sau khi đóng đầu vào và phục hồi cờ tín hiệu với nguồn giả. | Kiểm thử Finish | GPS ngoài trời theo task 09. |
| 08 | Đối chứng | Completed | 22 lượt, 248 mẫu thô gồm cả đổi nhịp. Phép đo cô lập giảm p50 đọc và chuyển đổi 34–44%. | Đối chứng lặp | Độ trễ đến lượt vẽ không cải thiện nhất quán. |
| 09 | Thiết bị thật | Pending Manual Validation | ADB hiện chỉ có emulator. | | Cần điện thoại và phép đo ngoài trời. |
| 10 | Tài liệu đề tài | Completed | Có kiến trúc, phương pháp, kết quả, dữ liệu mẫu, hướng dẫn thiết bị thật và tóm tắt. | | |
| 11 | Nghiệm thu | Sẵn sàng nghiệm thu kỹ thuật trên emulator | Build hai APK, lint, 221 JVM đạt (1 bỏ qua), Android 7/7 và hai lượt dài đạt. | `c684eb1`, `ad27ff5`, báo cáo 60 phút | Điện thoại ở task 09. Kết luận hiệu năng theo giới hạn tại bảng kết quả. |

## Đợt bổ sung lập lịch ghi GPS

Chính sách mới ghi ngay khi chỉ có một điểm. Nếu hàng đợi đã có thêm điểm, tác vụ ghi lấy tối đa 8 điểm theo thứ tự nhận và gọi Room một lần cho cả lô. Tác vụ không chờ gom đủ lô. Khi tạm dừng tự động, từng điểm được đánh giá riêng để phát hiện lúc người dùng di chuyển trở lại. Kết thúc và tạm dừng thủ công tiếp tục chờ xử lý hết phần đã tiếp nhận.

Ca tải dồn giữ lượt ghi thứ hai để tạo tồn đọng, sau đó đối chiếu số lượt ghi, số điểm và thứ tự trong Room. Phép đối chứng riêng phát cùng 64 điểm đã sẵn sàng vào Room trong bộ nhớ, xen kẽ chế độ ghi từng điểm với lô 8. Mốc đo là từ lúc bắt đầu ghi đến lúc hoàn thành điểm tương ứng. Phép đo này đánh giá riêng đường ghi Room ở tải dồn.

- Tải dồn trên AVD API 36.1 thử gửi 512 điểm. Hàng đợi tiếp nhận 66 và từ chối 446 khi đầy. Sau khi nhả lượt ghi, Room lưu đúng thứ tự 66/66 điểm đã nhận qua 10 lượt ghi, gồm 2 lượt đơn và 8 lô. Ghi từng điểm với cùng số mẫu đủ điều kiện sẽ cần 66 lượt.
- Đối chứng Room thực hiện 7 cặp và lấy cặp đầu để làm nóng. Trong 6 cặp còn lại, cả hai cách đều lưu đúng thứ tự 64/64 điểm. Ghi từng điểm gọi 64 lần và ghi theo lô gọi 8 lần. Trung vị thời gian ghi hết 64 điểm là 2,202 giây với ghi từng điểm và 0,299 giây với lô 8. Trung vị của p95 thời gian hoàn tất điểm qua các lượt là 2,096 giây và 0,299 giây. [Số liệu từng lượt](gps-write-batch-replay.csv)
- Kiểm chứng ngày 09/12/2026 gồm build hai APK, lint, 221 ca JVM đạt với 1 ca bỏ qua và 7/7 ca Android trong nhóm chốt phiên. Số đo thời gian phụ thuộc máy ảo và Room trong bộ nhớ. Cần phép đo riêng để định lượng ảnh hưởng đến độ trễ hiển thị, nhịp GPS đều hoặc pin điện thoại.
