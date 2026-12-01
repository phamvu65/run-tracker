# CHƯƠNG 3. THỰC NGHIỆM VÀ PHÂN TÍCH ĐÁNH GIÁ

Chương này đánh giá quy trình chốt và chặng đọc tuyến bằng những kịch bản có thể tái lập. Kết quả được diễn giải cùng điều kiện đo, mẫu số và giới hạn. Phụ lục B hướng dẫn dựng và chạy lại thí nghiệm.

## 3.1. Môi trường thực nghiệm

Bảng 3.1 mô tả APK, công cụ và cấu hình có thể xác minh. AVD cấp bốn vCPU và 2.048 MiB RAM. Thông số từ cấu hình AVD là mức cấp phát. CPU dùng thực tế được đo tại tiến trình. Phiên 60 phút chạy trên AVD tạm cùng cấu hình, khác lần khởi động và có một khoảng máy chủ ngủ [16, 17].

{{table:3.1|Môi trường, công cụ và phiên bản}}
| Hạng mục | Cấu hình hoặc dấu vết |
| --- | --- |
| Máy chủ | Windows, Intel Core i5-10300H, khoảng 16 GB RAM theo kiểm kê máy. Không lưu mức tài nguyên khả dụng tại từng lượt |
| Thiết bị ảo | Medium Phone Android 36.1, API báo 36, x86_64, 4 vCPU, 2.048 MiB, màn 1.080 × 2.400, đồ họa phần mềm |
| Cấu hình build | Debug, compileSdk 35, targetSdk 35, minSdk 26 |
| Kotlin và UI | Kotlin 2.0.21, AGP 8.13.2, coroutine 1.9.0, Compose BOM 2024.09.00 |
| Lưu, vị trí và bản đồ | Room 2.7.1, Play services Location 21.3.0, osmdroid 6.1.20 |
| Công cụ | GpsPipelineBenchmarkTest, GpsStopIntegrationTest, RunTrackerTestRunner, adb, Gradle, CSV |
| Điện thoại thật | Chưa có kết quả GPS, năng lượng hoặc đồ họa |
{{note:Nguồn gradle/libs.versions.toml, app/build.gradle.kts, cấu hình AVD và hồ sơ thử nghiệm [16, 17].}}

## 3.2. Thiết kế và phương pháp

A tái hiện lỗi vòng đời. B sửa chốt và giữ đường đọc đầy đủ. C giữ giao thức chốt của B và dùng đường đọc tọa độ. Benchmark lặp chạy cùng APK để thay biến thể legacy và projected, nhờ đó hạn chế chênh lệch do build. Bảng 3.2 ghi biến và điều kiện kiểm soát.

{{table:3.2|Các mốc và biến thực nghiệm}}
| So sánh | Biến độc lập | Điều kiện kiểm soát |
| --- | --- | --- |
| A dc485a1 và B 5360871 | Hủy collector hoặc đóng và chờ | Cùng 5 fix hợp lệ, lượt ghi thứ hai bị giữ |
| B 4c214f3 và C c2b1048 | Đọc đủ cột hoặc projection | 24 điểm mới, cùng cỡ và nhịp |
| So sánh lặp 625f1a7 | Legacy/projected và cỡ tuyến | Cùng APK, service, Room, đồ họa. Đảo thứ tự theo lượt |
| Đổi nhịp | Chu kỳ 3 giây hoặc 1 giây | Projected, tuyến cuối 1.200, ba lượt mỗi nhịp |
| Phiên dài | Thời lượng và số điểm | Tắt màn hình, tuyến rỗng ban đầu, không gắn bản đồ |
{{note:Nguồn [16, 17]. Dấu mốc báo cáo là 6d9433f.}}

Ở ca cỡ tuyến, phần đầu của tuyến nạp sẵn. Phép đo lịch sử dùng 24 điểm mới, 20 mẫu sau làm nóng. Phép đo lặp phát tám điểm mới và bỏ bốn mẫu đầu mỗi lượt. Phép đo cô lập xen kẽ hai biến thể, so toàn bộ tọa độ và giữ 30 mẫu mỗi biến thể sau làm nóng. Phiên dài bắt đầu với tuyến rỗng, phát điểm theo đồng hồ Android. Như vậy chiều dài đầu vào và thời lượng ghi là hai đại lượng thực nghiệm khác nhau.

Đổi nhịp giữ timestamp tổng hợp cách nhau 3 giây để cố định hành vi lọc. Nhịp 1 giây là tốc độ đưa mẫu vào service. Các quan sát trong cùng một phiên có thể liên hệ với nhau. Phân vị gộp dùng mô tả tập mẫu, kết hợp số lượt và miền p50 giữa các lượt để thấy dao động [17].

## 3.3. Chỉ số và cách tính

Gọi S là số lần thử gửi, A là số lần đã tiếp nhận, F là số điểm đã tiếp nhận nhưng bị lọc và W là số đã lưu. Tỷ lệ tiếp nhận là A/S, từ chối là (S − A)/S và lưu trên số hợp lệ đã nhận là W/(A − F). Tỷ lệ lọc trên đã nhận là F/A. Các công thức chỉ dùng khi mẫu số dương và nhân 100 để trình bày phần trăm.

Độ trễ là hiệu hai mốc theo đồng hồ monotonic. Sắp tăng dần n mẫu sau làm nóng, lấy hạng k = ⌈pn⌉ cho phân vị p. Báo cáo dùng p50, p95 và chỉ đưa p99 khi có ít nhất 100 mẫu. Thông lượng là số điểm trên thời lượng quan sát. CPU tiến trình được tích lũy trên nhiều thread nên có thể vượt thời gian một lõi. Bảng 3.3 xác định các mốc.

{{table:3.3|Các chỉ số và giới hạn mốc đo}}
| Chỉ số | Mốc hoặc định nghĩa | Đơn vị |
| --- | --- | --- |
| Chờ collector | Gửi fix đến lúc Flow test chuyển cho collector | ms |
| Số điểm chờ | Đã gửi thành công, chưa bắt đầu nhận ở collector | Điểm, ghi cực đại từng lượt |
| Đến append hoặc Room | Từ nhận tới vào Repository hoặc tới mốc lưu đã đo | ms |
| Ghi DAO và append | Vào tới ra của thao tác | ms |
| Đến ViewModel | Nhận fix đến observer nhận tuyến | ms |
| Đến lượt vẽ | Nhận fix tới OnDrawListener với điểm trong overlay | ms, chưa phải lúc trình bày |
| Finish | Gọi Stop đến tín hiệu hoàn tất | ms |
| CPU, PSS và frame | CPU tiến trình, PSS lấy mẫu, FrameMetrics cửa sổ | CPU-ms, MiB, ms |
{{note:Nguồn benchmark-method.md, mã kiểm thử và FrameMetrics [12, 16, 17].}}

Các observer và listener giao diện có ngữ cảnh khác nhau. Không lấy hiệu hai phân vị để suy ra chi phí một khâu. Đo đường riêng từ overlay đến trình bày cần ghép cùng bản cập nhật với khung hình tương ứng.

## 3.4. Tính toàn vẹn khi kết thúc

Kịch bản giữ lượt ghi thứ hai tạo khoảng để Finish đến khi còn điểm chờ. Nguồn cấp năm fix hợp lệ. Khi nhả lượt ghi, bài kiểm thử đợi tín hiệu hoàn tất, đọc Room rồi so timestamp, số điểm và quãng đường. Ở bản hiện tại, thao tác gửi bổ sung sau tín hiệu đóng trả trạng thái kênh đã đóng. Nó nằm ngoài năm fix đã được tiếp nhận [16, 17].

{{table:3.4|Đối chứng Finish với năm fix hợp lệ}}
| Cấu hình | Đã nhận hợp lệ | Đã lưu | Tỷ lệ |
| --- | --- | --- | --- |
| A, hủy collector | 5 | 1 | 20% |
| B, đóng và đợi | 5 | 5 | 100% |
| C, giữ đường chốt của B | 5 | 5 | 100% |
{{note:Nguồn lịch sử A/B và kiểm thử tích hợp C [16, 17].}}

Hình 3.1 biểu diễn mức tăng 80 điểm phần trăm từ A sang bản sửa. Ở A, hủy collector cắt đường ghi của phần tử chưa hoàn tất. B đợi consumer hết phần tử sau khi đóng đầu vào rồi mới đọc dữ liệu Room để chốt. Kết quả áp dụng cho lần chạy có điều kiện kiểm thử đã nêu.

{{figure:3.1|finish-result.png|Tỷ lệ lưu trên năm điểm hợp lệ khi Finish|Nguồn ca A/B và kiểm thử C trong evidence.md [16, 17].}}

## 3.5. Pipeline ở điều kiện thông thường

Bảng 3.5 dùng một cặp ca lịch sử ở nhịp danh nghĩa 3 giây của mốc B. Cả hai ca lưu 24/24. Màn hình bật quan sát ViewModel. Màn hình tắt chạy không quan sát tuyến, nên không có số liệu ViewModel và lượt vẽ. Cỡ tuyến và thiết kế đo khác các lượt 1.200 điểm mới hơn.

{{table:3.5|Ca 24 điểm ở nhịp 3 giây, p95}}
| Trạng thái | Lưu | Ghi DAO (ms) | Append (ms) | Đến Room (ms) | Đến ViewModel (ms) |
| --- | --- | --- | --- | --- | --- |
| Bật, có quan sát | 24/24 | 43,89 | 49,58 | 50,15 | 66,99 |
| Tắt, không quan sát | 24/24 | 11,70 | 19,18 | 34,27 | Không đo |
{{note:Nguồn GpsBenchmark trong evidence.md. Mỗi ca có 20 mẫu sau làm nóng.}}

## 3.6. Tối ưu trên tuyến 600, 1.200 và 2.400 điểm

Ở lượt chính lịch sử, B và C lưu 24/24 điểm mới ở mỗi cỡ. P95 tới lượt vẽ ở 1.200 điểm giảm từ 531,19 xuống 121,66 ms. Đây là quan sát sơ bộ. Phép đo lặp chạy ba lượt mỗi bản ở 600 và 2.400, năm lượt ở 1.200, tổng 22. Tất cả lưu 8/8, không lọc hay từ chối, điểm chờ tối đa 1 [17].

{{table:3.6|Độ trễ trong đối chứng lặp cùng APK}}
| Cỡ tuyến | Lượt mỗi bản | ViewModel p50/p95 B → C (ms) | Lượt vẽ p50/p95 B → C (ms) |
| --- | --- | --- | --- |
| 600 | 3 | 28,71/220,14 → 45,17/253,66 | 42,29/202,32 → 67,74/219,88 |
| 1.200 | 5 | 84,49/186,59 → 92,94/213,53 | 75,62/182,66 → 113,11/204,19 |
| 2.400 | 3 | 146,92/269,21 → 157,22/210,35 | 125,76/262,42 → 143,47/202,26 |
{{note:Nguồn evaluation-samples.csv và evaluation-summary.csv, làm tròn hai chữ số.}}

{{figure:3.2|draw.png|P95 đến lượt vẽ theo cỡ tuyến trong đối chứng lặp|Tính từ CSV sau làm nóng. Tách khỏi hai lượt lịch sử [17].}}

Hình 3.2 cho thấy p95 giảm ở 2.400 nhưng tăng ở hai cỡ còn lại. Tại 1.200 điểm, p50 từng lượt dao động 39,87–159,00 ms với B và 41,95–160,48 ms với C. Kết quả 531 → 122 ms không lặp lại. Cỡ tuyến, tải nền và lịch vẽ có thể ảnh hưởng cùng lúc. Vì phép đo đến lượt vẽ chứa nhiều chặng, kết luận hiệu năng cần dựa thêm vào đo riêng đoạn đọc.

Trong phép đo cô lập, hai đường trả danh sách tọa độ giống nhau. Trung vị đổi từ 7,23 xuống 4,77 ms ở 600 điểm, từ 9,00 xuống 5,40 ms ở 1.200 điểm và từ 10,47 xuống 5,84 ms ở 2.400 điểm. Mức giảm tương ứng khoảng 34%, 40% và 44%. Hình 3.3 là bằng chứng về công việc đọc và chuyển đổi, chưa bao gồm thời gian render.

{{figure:3.3|query.png|P50 đọc Room và chuyển đổi theo cỡ tuyến|30 mẫu mỗi biến thể, trích gps-route-read.log trong evidence.md [17].}}

## 3.7. Dữ liệu đến dồn dập

Bài thử giữ lượt ghi thứ hai rồi gửi dồn để tổng cộng 512 lần thử. Một điểm đã ghi, một điểm đang xử lý và 64 điểm chờ, tổng 66 điểm được nhận. Lúc nhả bộ ghi, Room lưu đúng 66 điểm theo timestamp và tọa độ kỳ vọng. Quãng đường cuối khớp kết quả tổng hợp từ Room [16, 17].

{{table:3.7|Các mẫu số của ca tải dồn}}
| Chỉ số | Công thức | Kết quả |
| --- | --- | --- |
| Tiếp nhận đầu vào | 66 / 512 | 12,89% |
| Từ chối đầu vào | 446 / 512 | 87,11% |
| Lưu điểm hợp lệ đã nhận | 66 / 66 | 100% |
{{note:Ca cố ý làm đầy bộ đệm. Tỷ lệ không đại diện cho quá tải khi chạy bình thường [17].}}

{{figure:3.4|burst.png|Lượt gửi bị từ chối và điểm được lưu khi tải dồn|Tổng hợp từ GpsStopIntegrationTest và kết quả 512 lượt [16, 17].}}

Hình 3.4 làm rõ đánh đổi của giới hạn bộ nhớ chờ. Chính sách giữ dữ liệu đã tiếp nhận và trả thất bại khi hết dung lượng. Điều kiện 446 lượt từ chối gắn với lần ghi bị giữ. Tải đều cho consumer thời gian giải phóng bộ đệm giữa các mẫu.

## 3.8. Mẫu bất thường và vòng đời

Kiểm thử xen điểm hợp lệ với điểm trùng timestamp, sai thứ tự, accuracy kém và bước nhảy bất thường. Room giữ bốn điểm kỳ vọng theo đúng timestamp và tọa độ. Quãng đường khớp RunAggregator.fromPoints. Mẫu bị lọc không đi vào mẫu số lưu điểm hợp lệ. Ca phục hồi cờ tín hiệu dùng nguồn giả ngắt rồi cấp lại một fix, kiểm tra cờ phục hồi và hai điểm được ghi. Đây là bằng chứng logic ứng dụng [16].

Kịch bản Pause/Resume giữ một lượt ghi cũ và kiểm tra lượt mới chưa bắt đầu cho tới khi lượt cũ kết thúc. Kịch bản Hủy đợi writer rồi xóa hoạt động. Kịch bản Finish đợi writer và kiểm tra kênh đã đóng sau ranh giới. Các ca đều được chạy với service và Room thật trong ứng dụng thử nghiệm.

## 3.9. Tần suất cao và phiên dài

Hai nhịp chạy ba lượt mỗi nhịp, 12 fix mỗi lượt, bỏ bốn mẫu làm nóng. Sáu lượt lưu 72/72 và điểm chờ tối đa 1. Thông lượng quan sát khoảng 0,33 và 0,98–0,99 điểm/giây từ 11 khoảng cấp mẫu đến khi lượt cuối ổn định. Chờ collector tăng, nhưng các ca đo chưa có tồn đọng kéo dài [17].

{{table:3.8|Đổi nhịp cấp GPS, p50/p95}}
| Chặng | 3 giây (ms) | 1 giây (ms) |
| --- | --- | --- |
| Chờ collector | 1,31 / 3,90 | 1,53 / 8,76 |
| Nhận đến append | 1,63 / 4,40 | 1,86 / 8,86 |
| Ghi DAO | 6,85 / 18,90 | 10,72 / 32,62 |
| Append đầy đủ | 13,81 / 33,61 | 23,03 / 53,94 |
| Nhận đến Room | 15,17 / 34,81 | 24,83 / 54,97 |
| Nhận đến ViewModel | 121,91 / 214,99 | 147,33 / 290,41 |
| Nhận đến lượt vẽ | 112,51 / 196,81 | 149,35 / 241,21 |
{{note:Nguồn evaluation-samples.csv và evaluation-summary.csv [17].}}

{{figure:3.5|frequency.png|P95 ở ba mốc khi thay đổi nhịp cấp|Dữ liệu ba lượt mỗi nhịp cho tuyến 1.200 điểm [17].}}

CPU tiến trình khoảng 718–726 và 1.645–1.727 CPU-ms trên mỗi giây tường khi đổi từ 3 giây sang 1 giây. CPU gồm service, Room, bản đồ và instrumentation. PSS cuối khoảng 137–140 MiB ở hai nhóm. P95 thời lượng frame cấp cửa sổ khoảng 110–114 và 115–120 ms. Các kết quả này mô tả emulator đồ họa phần mềm dưới hai mức tải. Số báo cáo bị bỏ trong FrameMetrics khác với số frame bị rớt [12, 17].

{{table:3.9|Hai phiên dài tắt màn hình, nhịp 3 giây}}
| Chỉ số | 30 phút | 60 phút theo Android |
| --- | --- | --- |
| Điểm lưu theo thứ tự | 601/601 | 1.201/1.201 |
| Đến Room p50/p95/p99 (ms) | 15,35 / 39,44 / 85,97 | 10,70 / 34,78 / 133,74 |
| Điểm chờ tối đa | 1 | 1 |
| Finish (ms) | 774,61 | 474,56 |
| CPU tích lũy (s) | 51,15 | 48,39 |
| PSS đầu / cuối (MiB) | 117,77 / 108,88 | 111,96 / 106,45 |
{{note:Nguồn các tệp real-time-* [17]. Lượt 60 phút gián đoạn máy chủ khoảng 14 phút 38 giây.}}

{{figure:3.6|long-latency.png|P95 đến Room theo các khoảng 10 phút trong hai lượt dài|Tính từ CSV sau làm nóng, gộp mẫu ở biên cuối vào khoảng cuối [17].}}

Ở lượt 30 phút, p95 theo ba khoảng là 31,44, 50,56 và 28,21 ms. Lượt 60 phút có p95 134,52 ms ở khoảng đầu, sau đó từ 17,49 đến 34,05 ms. Trong lượt 60 phút, Windows ngủ khoảng 14 phút 38 giây. Android cấp 3.600,05 giây và toàn bài instrumentation có thời gian tường khoảng 4.478,40 giây. CSV tài nguyên còn 20 mẫu từ phút thứ sáu. CPU trung bình tương đương khoảng 2,84% và 1,34% một lõi tính theo cửa sổ Android. PSS quan sát được chưa tăng dần trong các lượt. Lấy mẫu rời rạc có thể bỏ qua đỉnh.

## 3.10. Tổng hợp kiểm thử

Bảng 3.10 phân biệt kết quả hồi quy ở checkpoint với các lần đo benchmark. Bảy ca Android gồm sáu ca tích hợp service và một ca đọc tuyến không gắn bản đồ. Các lượt theo cỡ, theo nhịp và phiên dài được thực hiện riêng.

{{table:3.10|Kiểm thử và nghiệm thu kỹ thuật}}
| Nhóm | Kết quả | Nguồn |
| --- | --- | --- |
| Build và lint | APK debug, APK kiểm thử và lint đạt | PROGRESS.md, log build và lint |
| JVM | 221 đạt, 1 bỏ qua, 0 lỗi | Báo cáo XML testDebugUnitTest |
| Android | 7/7 ở lượt hồi quy cuối | 6 ca service và compareRouteReadWithoutMap |
| Theo cỡ tuyến | Ba cỡ B và C đạt, 22 lượt lặp lưu đủ | CSV và evaluation-runs.txt |
| Stress và vòng đời | 66/66 đã nhận, kiểm tra Pause/Resume/Finish/Hủy | GpsStopIntegrationTest |
| Phiên dài | Hai lượt giữ đủ số điểm và thứ tự | CSV 30 và 60 phút, ghi chú gián đoạn |
{{note:Nguồn [16, 17] và evidence.md.}}

## 3.11. Minh chứng trực quan

Biểu đồ ở các mục trên dựng từ CSV hoặc số liệu trong log được trích lại. Phụ lục C liệt kê đường kiểm chứng. Ảnh giao diện minh họa tách khỏi số liệu benchmark và ghi rõ điều kiện chụp.

{{optional-ui}}

## 3.12. Đánh giá tổng hợp trước và sau tối ưu

Bảng 3.11 dùng mốc A/B cho câu hỏi Finish và B/C cho chi phí đọc. Việc tách hai phép so sánh giữ vai trò của từng thay đổi.

{{table:3.11|Tổng hợp các kết quả trước và sau tối ưu}}
| Tiêu chí | Trước | Sau | Chênh lệch và giới hạn |
| --- | --- | --- | --- |
| Toàn vẹn khi Finish | A lưu 1/5 | B và C lưu 5/5 | +80 điểm phần trăm trong ca giữ ghi |
| Đọc tuyến | B lấy 8 cột và hai bước đổi danh sách | C lấy 2 cột | Giảm 75% giá trị cột. Trung vị đọc giảm 34–44% |
| Đến lượt vẽ ở 1.200 điểm | B p95 182,66 ms | C p95 204,19 ms | +21,53 ms ở cỡ này. Hướng thay đổi tùy cỡ |
| Tải dồn | Chưa có phép đối chứng A/B cùng tải này | 66/66 điểm đã nhận lưu | 446 lượt từ chối trước lọc |
| Vòng đời | A hủy collector khi dừng | Đóng và đợi trước chốt | Kiểm thử Pause, Resume, Finish, Hủy |
| CPU, PSS, năng lượng | Chưa có cặp A/C cùng điều kiện | Có quan sát theo tải và phiên | Mô tả tải. Năng lượng chưa đo |
{{note:Nguồn [16, 17].}}

Việc chờ trước khi báo Finish đổi một phần thời gian chốt lấy khả năng giữ dữ liệu đã nhận. Giới hạn bộ đệm giữ lượng chờ hữu hạn nhưng từ chối khi đầy. Projection cải thiện một chặng có thể cô lập, trong khi polyline vẫn sử dụng toàn bộ danh sách. Lợi ích và đánh đổi này được đánh giá bằng các chỉ số riêng.

## 3.13. Tổng kết chương 3

Đối chứng xác nhận quy trình Finish và mức giảm chi phí đọc tuyến. Các ca 1 Hz, tải dồn và tắt màn hình xác định phạm vi tải đã kiểm chứng. Độ trễ đến lượt vẽ còn biến thiên. Phép đo trình bày frame, phiên 60 phút không gián đoạn và điều kiện thiết bị thật vẫn có các giới hạn đã ghi.
