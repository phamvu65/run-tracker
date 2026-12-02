# Báo cáo tối ưu phần mềm di động RunTracker

- Bản Word trên Git trong output/ dùng bìa mẫu. Bản cá nhân hóa có thể lưu riêng khi điền thông tin bìa.
- Nội dung có thể chỉnh sửa trong chapters/. build_report.py bố trí đoạn văn, hình, bảng và tài liệu tham khảo.
- REPORT_PLAN.md và REPORT_PROGRESS.md lưu phạm vi và checkpoint.
- sources.md, references.md và evidence.md đối chiếu mã, dữ liệu và tài liệu tham khảo.
- figures/ chứa sơ đồ, biểu đồ và ảnh emulator. Biểu đồ dùng CSV trong docs/gps-optimization và các dòng log chọn trong evidence.md.

Chạy từ thư mục gốc repository trên Windows với Python có python-docx, Pillow và matplotlib. Hai gói đầu dùng cho Word. matplotlib dùng khi dựng lại biểu đồ. Sơ đồ truy cập font Arial của Windows. Các ảnh chụp và logo đã có trong thư mục figures.

    python docs/report/build_figures.py
    python docs/report/build_report.py
    .\docs\report\update_fields.ps1 -Path .\docs\report\output\BaoCao_ToiUuPhanMemDiDong_RunTracker.docx

Bước cuối dùng Microsoft Word. Có thể mở file và cập nhật mục lục, danh mục hình và danh mục bảng bằng F9.

Khi chỉnh thông tin người viết hoặc thêm hình/bảng, cập nhật các trường trong Word trước khi nộp. Ảnh trong báo cáo minh họa trên thiết bị ảo với dữ liệu tổng hợp. Kho này không chứa số đo pin hay GPS ngoài trời.
