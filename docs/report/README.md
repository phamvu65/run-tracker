# Báo cáo tối ưu phần mềm di động RunTracker

- Bản Word trong output/.
- Nội dung có thể chỉnh sửa trong chapters/. Các chỉ dẫn hình, bảng và mã được build_report.py xử lý.
- REPORT_PLAN.md và REPORT_PROGRESS.md lưu phạm vi và checkpoint.
- sources.md, references.md và evidence.md đối chiếu mã, dữ liệu và tài liệu tham khảo.
- figures/ chứa sơ đồ, biểu đồ và ảnh emulator. Biểu đồ dùng CSV trong docs/gps-optimization và các dòng log chọn trong evidence.md.

Chạy từ thư mục gốc repository trên Windows với Python có python-docx, Pillow và matplotlib. Hai gói đầu dùng cho Word. matplotlib dùng khi dựng lại biểu đồ. Sơ đồ truy cập font Arial của Windows. Các ảnh chụp và logo đã có trong thư mục figures.

    python docs/report/build_figures.py
    python docs/report/build_report.py
    .\docs\report\update_fields.ps1 -Path .\docs\report\output\BaoCao_ToiUuPhanMemDiDong_RunTracker.docx

Script trích mã minh chứng trực tiếp bằng git show tại dấu mốc đã lưu. Cần clone có lịch sử chứa các commit 6d9433f và dc485a1. Bước cuối dùng Microsoft Word; có thể mở file và cập nhật ba mục lục bằng F9 nếu không chạy script.

Khi chỉnh thông tin người viết hoặc thêm hình/bảng, cập nhật các trường trong Word trước khi nộp. Ảnh trong báo cáo minh họa trên thiết bị ảo với dữ liệu tổng hợp. Kho này không chứa số đo pin hay GPS ngoài trời.
