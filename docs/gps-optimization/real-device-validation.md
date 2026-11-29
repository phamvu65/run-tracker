# Kiểm chứng GPS trên điện thoại thật

Trạng thái hiện tại là **Pending Manual Validation**. Máy đo tự động hiện chỉ có Android Emulator.

## Chuẩn bị

1. Kết nối điện thoại qua USB, bật USB debugging, rồi chạy `adb devices -l` để lấy serial.
2. Ghi model, phiên bản Android, build type, commit, tần số màn hình và tình trạng pin. Dùng cùng điện thoại, quyền vị trí chính xác và cấu hình auto-pause cho hai bản đối chứng.
3. Tạo APK bằng `.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest`. Cài bằng `adb -s SERIAL install -r APK_PATH` trên điện thoại kiểm thử. Dùng `-s SERIAL` cho từng lệnh khi có cả emulator.
4. Chạy `GpsStopIntegrationTest` và các ca phát lại GPS trước khi ra ngoài. Kịch bản GPS giả phục vụ đối chứng độ trễ và tính toàn vẹn.

## Chạy ngoài trời

- Dùng một tuyến đã đo hoặc có mốc quãng đường đáng tin cậy, có vài đoạn rẽ và một đoạn tín hiệu yếu. Lặp lại mỗi bản trong điều kiện tương đương. Kiểm tra cả bật và tắt màn hình, chạy nền, tạm dừng, tiếp tục và kết thúc.
- Ghi thời điểm mất và bắt lại GPS, đoạn bị đứt, khoảng sai lệch so với mốc tham chiếu và kết quả lưu. Khi dùng GPX cá nhân để đối chiếu hình học, giữ file trên thiết bị hoặc kho riêng.
- Đo năng lượng trên điện thoại có công cụ đo hỗ trợ. Ghi điều kiện nhiệt, mạng, độ sáng, thời gian chạy và nguồn đo. Dùng số liệu cùng công cụ và cấu hình cho hai bản. Phần trăm pin hiển thị đơn lẻ chỉ dùng để mô tả, với độ phân giải của chỉ báo pin.

| Commit | Thiết bị / Android | Kịch bản | Lượt | Màn hình | Thời gian | Quãng đường tham chiếu / ghi được | Tuyến đứt | Năng lượng và phương pháp | Ghi chú |
|---|---|---|---:|---|---|---|---|---|---|
| | | | | | | | | | |

Dùng hai chế độ tự động để thu số liệu trên điện thoại kiểm thử. Chọn serial của thiết bị vật lý đã được phép chạy test.

```powershell
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device SERIAL -Mode Frequency -Repeats 3 -Points 24
.\docs\gps-optimization\run-gps-benchmark.ps1 -Device SERIAL -Mode Long -Minutes 30
```

Các lệnh phát GPS tổng hợp và ghi CSV trong `app/build/gps-research`. Chúng cấp quyền vị trí cho bản debug, tắt màn hình trong ca Long rồi bật lại ở cuối. Dùng cùng thiết bị để chạy thêm bản đối chứng và một buổi ngoài trời. Đo pin bằng công cụ hỗ trợ trên điện thoại khi thật sự cần kết luận năng lượng, ngoài phép đo CPU/PSS do kịch bản tự động cung cấp.
