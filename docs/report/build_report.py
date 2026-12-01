"""Compile editable chapter Markdown, source excerpts and figures into the Word report."""
import argparse
from pathlib import Path
import re
import subprocess
import textwrap

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.opc.constants import RELATIONSHIP_TYPE as RT
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
FIGURES = HERE / "figures"
BASE = "6d9433fefc8f2e73f05ba59568c9d1d1309a5dd4"
KOTLIN = "app/src/main/java/com/example/runtracker/"
SERVICE = "tracking/LocationTrackingService.kt"
TITLE = ("TỐI ƯU LẬP LỊCH VÀ XỬ LÝ ĐA LUỒNG CHO LUỒNG DỮ LIỆU GPS "
         "TRONG ỨNG DỤNG CHẠY BỘ RUNTRACKER TRÊN ANDROID")
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--out", type=Path, default=HERE / "output/BaoCao_ToiUuPhanMemDiDong_RunTracker.docx")
args = parser.parse_args()

doc = Document()
styles = doc.styles
black = RGBColor(20,20,20)
pale = "EAF0F4"

def elem(tag, **attrs):
    node = OxmlElement("w:" + tag)
    for key,value in attrs.items():
        node.set(qn("w:" + key),str(value))
    return node

def font_style(name,size,bold=False,spacing=1.5,before=0,after=3,family="Times New Roman"):
    style = styles[name] if name in styles else styles.add_style(name,WD_STYLE_TYPE.PARAGRAPH)
    f=style.font
    f.name,f.size,f.bold,f.color.rgb=family,Pt(size),bold,black
    p=style.paragraph_format
    p.line_spacing,p.space_before,p.space_after=spacing,Pt(before),Pt(after)
    p.first_line_indent=Cm(0)
    rf=style.element.get_or_add_rPr().rFonts
    for k in ("asciiTheme","hAnsiTheme","eastAsiaTheme","cstheme"):
        rf.attrib.pop(qn("w:"+k),None)
    for k in ("ascii","hAnsi","eastAsia","cs"):
        rf.set(qn("w:"+k),family)
    style.element.get_or_add_rPr().append(elem("lang",val="vi-VN"))
    return style

s=font_style("Normal",13)
s.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY
s.paragraph_format.first_line_indent=Cm(.75)
for level, size in [(1,16),(2,14),(3,13)]:
    s=font_style(f"Heading {level}",size,True,1.19,0 if level==1 else 9,7)
    s.paragraph_format.keep_with_next=True
    s.paragraph_format.keep_together=True
    s.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER if level==1 else WD_ALIGN_PARAGRAPH.LEFT
for name,size in [("CoverLabel",16),("CoverTitle",20),("CoverDetail",14),
                  ("FrontTitle",16),("FrontEntry",16)]:
    s=font_style(name,size,name!="CoverDetail",1.14,0,6)
    s.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER
    s.paragraph_format.keep_with_next=(name in ("FrontTitle","FrontEntry"))
for name in ["CaptionFigure","CaptionTable"]:
    s=font_style(name,12,True,1.16,5,3)
    s.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.CENTER
    s.paragraph_format.keep_with_next=True
    s.paragraph_format.keep_together=True
font_style("SmallNote",11,False,1.19,2,5)
font_style("TableCell",11.5,False,1.15,3,4)
font_style("ReferenceItem",12,False,1.25,0,7)
font_style("CodeLine",9,False,1.03,0,0,"Consolas")
for name in ["TOC 1","TOC 2","Table of Figures"]:
    s=font_style(name,12.5,False,1.13,0,4)
    s.paragraph_format.left_indent=Cm(.65 if name=="TOC 2" else 0)
    s.paragraph_format.tab_stops.add_tab_stop(Cm(16),WD_TAB_ALIGNMENT.RIGHT,WD_TAB_LEADER.DOTS)
    s.paragraph_format.alignment=WD_ALIGN_PARAGRAPH.LEFT

def setup(section,start=None,fmt="decimal"):
    section.page_width,section.page_height=Cm(21),Cm(29.7)
    section.left_margin,section.right_margin=Cm(3),Cm(2)
    section.top_margin,section.bottom_margin=Cm(2),Cm(2)
    section.footer_distance=Cm(1)
    pg=section._sectPr.find(qn("w:pgNumType"))
    if pg is not None:
        section._sectPr.remove(pg)
    if start is not None:
        section._sectPr.insert_element_before(elem("pgNumType",fmt=fmt,start=start),"w:cols","w:docGrid")
        section.footer.is_linked_to_previous=False
        p=section.footer.paragraphs[0]
        p.alignment=WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.first_line_indent=Cm(0)
        field(p,"PAGE","i" if fmt=="lowerRoman" else "1")

def field(paragraph,instruction,placeholder=""):
    paragraph.add_run()._r.append(elem("fldChar",fldCharType="begin"))
    t=elem("instrText")
    t.set("{http://www.w3.org/XML/1998/namespace}space","preserve")
    t.text=" "+instruction+" "
    paragraph.add_run()._r.append(t)
    paragraph.add_run()._r.append(elem("fldChar",fldCharType="separate"))
    if placeholder:
        paragraph.add_run(placeholder)
    paragraph.add_run()._r.append(elem("fldChar",fldCharType="end"))

def external(paragraph,label,url):
    h=elem("hyperlink")
    h.set(qn("r:id"),paragraph.part.relate_to(url,RT.HYPERLINK,is_external=True))
    r=elem("r")
    rp=elem("rPr")
    rp.append(elem("color",val="255370"))
    rp.append(elem("u",val="single"))
    t=elem("t")
    t.text=label
    r.extend([rp,t])
    h.append(r)
    paragraph._p.append(h)

def line(text,style=None,break_before=False):
    p=doc.add_paragraph(text,style)
    if break_before:
        p.paragraph_format.page_break_before=True
    return p

def front(text,entry=False,new=False):
    return line(text,"FrontEntry" if entry else "FrontTitle",new)

def image(filename,alt,maxw=14.6,maxh=11.8):
    file=FIGURES/filename
    with Image.open(file) as raster:
        w,h=raster.size
    p=doc.add_paragraph()
    p.alignment=WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.first_line_indent=Cm(0)
    p.paragraph_format.space_after=Pt(3)
    p.paragraph_format.line_spacing=1.04
    p.paragraph_format.keep_with_next=True
    shape=p.add_run().add_picture(str(file),width=Cm(min(maxw,maxh*w/h)))
    shape._inline.docPr.set("descr",alt)
    return p

def chart(number,filename,label,source,maxh=11.8):
    image(filename,label,maxh=maxh)
    line(f"Hình {number}. {label}","CaptionFigure")
    p=line(source,"SmallNote")
    p.alignment=WD_ALIGN_PARAGRAPH.CENTER

def table(rows,widths=None):
    count=len(rows[0])
    assert all(len(row)==count for row in rows)
    widths=widths or ({2:(5.1,10.9),3:(4.1,5.9,6.0),
                      4:(3.0,3.7,3.7,5.6),5:(3.3,2.1,3.2,3.3,4.1),
                      6:(3.1,2.2,2.6,2.6,2.6,2.9)}[count])
    t=doc.add_table(rows=0,cols=count)
    t.style="Table Grid"
    t.alignment=WD_TABLE_ALIGNMENT.CENTER
    t.autofit=False
    for col,width in zip(t.columns,widths):
        col.width=Cm(width)
    for i,values in enumerate(rows):
        row=t.add_row()
        trpr=row._tr.get_or_add_trPr()
        trpr.append(elem("cantSplit"))
        if i==0:
            trpr.append(elem("tblHeader"))
        for cell,value,width in zip(row.cells,values,widths):
            cell.width=Cm(width)
            cell.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER
            p=cell.paragraphs[0]
            p.style="TableCell"
            p.alignment=WD_ALIGN_PARAGRAPH.RIGHT if re.fullmatch(r"[0-9.,/% +→–-]+",value) else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.keep_with_next=i==0
            p.add_run(value).bold=i==0
            if i==0:
                cell._tc.get_or_add_tcPr().append(elem("shd",fill=pale))
    return t

def listing(text,title=None,url=None):
    if title:
        p=line(title,"SmallNote")
        if url:
            p.add_run("  ")
            external(p,"Đối chiếu mã nguồn",url)
        p.paragraph_format.keep_with_next=True
    p=line(text,"CodeLine")
    p.paragraph_format.keep_together=True
    p.paragraph_format.space_after=Pt(7)
    p._p.get_or_add_pPr().append(elem("shd",fill="F2F4F6"))

def source(path,rev=BASE):
    return subprocess.check_output(["git","show",f"{rev}:{KOTLIN}{path}"],cwd=ROOT,encoding="utf-8").splitlines()

def marker(lines,text):
    return next(i for i,entry in enumerate(lines) if text in entry)

def extract(lines,start,len_after):
    i=marker(lines,start)
    return textwrap.dedent("\n".join(lines[i:i+len_after]))

def code_block(key):
    client="tracking/LocationClient.kt"
    filter_path="domain/tracking/GpsTrackFilter.kt"
    dao="data/local/dao/ActivityDao.kt"
    path,rev=SERVICE,BASE
    if key=="callback":
        path=client
        src=source(path)
        text=(extract(src,"override fun onLocationResult",7)
              .replace(') Log.w("FusedLocationClient"', ')\n            Log.w("FusedLocationClient"')
              +"\n\n"+extract(src,"val stopHandle",1))
        label="Trích mã 2.1. Tiếp nhận fix và đóng nguồn khi stopInput hoàn tất"
    elif key=="filter":
        path=filter_path
        src=source(path)
        text=extract(src,"for (point in candidates",18).replace(" / 1000.0"," /\n            1000.0")
        label="Trích mã 2.2. Các điều kiện trong GpsTrackFilter.sanitize"
    elif key=="legacy":
        rev="dc485a1"
        text=extract(source(path,rev),"private fun stopCollecting",5)
        label="Trích mã 2.3. Lệnh hủy collector ở mốc A"
    elif key=="collect":
        src=source(path)
        text=extract(src,"val previous = locationJob",10)+"\n    // …\n    "+extract(src,".collect { event",1)
        label="Trích mã 2.4. Collector đợi lượt thu thập trước và xử lý từng fix"
    elif key=="finish":
        src=source(path)
        i=marker(src,"private fun finish(discard")
        block=src[i:marker(src,"// ---- Thu thập vị trí")]
        text=(extract(block,"private fun finish",4)+"\n    // …\n    "+
              extract(block,"locationJob?.join()",1)+"\n    // …\n    "+
              extract(block,"routeWriteFailure?.let",3)+"\n    // …\n    "+
              extract(block,"if (!discard) session.activityFinished",1))
        label="Trích mã 2.5. Các mốc đóng, chờ, tổng hợp và báo hoàn tất"
    elif key=="queries":
        path=dao
        src=source(path)
        pos=marker(src,"fun observeRoutePoints")
        text=textwrap.dedent("\n".join(src[pos-1:pos+5]))
        label="Trích mã 2.6. DAO đọc đầy đủ và truy vấn chiếu vĩ độ, kinh độ"
    else:
        raise ValueError(key)
    if key != "queries":
        label+=" (rút gọn)"
    url=f"https://github.com/phamvu65/run-tracker/blob/{rev}/{KOTLIN}{path}"
    listing(text,label,url)

def similar_screens():
    files = [("tracking.png", "(a) Màn hình ghi hoạt động"),
             ("benchmark-map.png", "(b) Bản đồ trong ca đo dùng TrackingMap")]
    if not all((FIGURES / name).exists() for name, _ in files):
        raise FileNotFoundError("Missing verified emulator captures")
    line("Hình 3.7 trình bày hai ảnh emulator. Ảnh (a) minh họa các lệnh vòng đời. "
         "Ảnh (b) chụp đường chạy tổng hợp từ ca mapWith600Points trên TrackingMap.")
    t = doc.add_table(rows=1, cols=2)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    t.rows[0]._tr.get_or_add_trPr().append(elem("cantSplit"))
    for cell, (name, label) in zip(t.rows[0].cells, files):
        cell.width = Cm(8)
        p = cell.paragraphs[0]
        p.style = "SmallNote"
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.keep_with_next = True
        shape = p.add_run().add_picture(str(FIGURES / name), width=Cm(4.55))
        shape._inline.docPr.set("descr", label)
        p = cell.add_paragraph(label, "SmallNote")
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.keep_with_next = True
    line("Hình 3.7. Màn ghi và bản đồ kiểm thử trên Android Emulator", "CaptionFigure")
    p = line("Ảnh adb. Tuyến trong ca benchmark là dữ liệu tổng hợp. "
             "Bản đồ giữ ghi công OpenStreetMap. Xem evidence.md.", "SmallNote")
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER

def add_chapter(filename,new_page):
    source_lines=(HERE/"chapters"/filename).read_text(encoding="utf-8-sig").splitlines()
    i=0
    while i < len(source_lines):
        text=source_lines[i].strip()
        i+=1
        if not text:
            continue
        if text.startswith("#"):
            symbol,title=text.split(" ",1)
            p=doc.add_heading(title,len(symbol))
            if len(symbol)==1 and new_page:
                p.paragraph_format.page_break_before=True
        elif text.startswith("{{figure:"):
            chart(*text.removeprefix("{{figure:").removesuffix("}}").split("|"))
        elif text.startswith("{{table:"):
            number,label=text.removeprefix("{{table:").removesuffix("}}").split("|")
            line(f"Bảng {number}. {label}","CaptionTable")
            rows=[]
            while i<len(source_lines) and source_lines[i].lstrip().startswith("|"):
                values=[item.strip() for item in source_lines[i].strip()[1:-1].split("|")]
                if not all(re.fullmatch(r"[:\-]+",value) for value in values):
                    rows.append(values)
                i+=1
            table(rows)
        elif text.startswith("{{note:"):
            line(text.removeprefix("{{note:").removesuffix("}}"),"SmallNote")
        elif text.startswith("{{code:"):
            code_block(text.removeprefix("{{code:").removesuffix("}}"))
        elif text.startswith("{{literal:"):
            listing(text.removeprefix("{{literal:").removesuffix("}}").replace(" / ","\n"))
        elif text=="{{optional-ui}}":
            similar_screens()
        else:
            line(text)

doc.core_properties.title=TITLE
doc.core_properties.subject="Báo cáo môn học Tối ưu phần mềm di động"
doc.core_properties.author=""
doc.core_properties.keywords="RunTracker, Kotlin, GPS, Android, lập lịch, coroutine, Room"
setup(doc.sections[0])
for title in ("BAN CƠ YẾU CHÍNH PHỦ","HỌC VIỆN KỸ THUẬT MẬT MÃ","KHOA CÔNG NGHỆ THÔNG TIN"):
    line(title,"CoverLabel")
p=image("academy-logo.png","Logo Học viện Kỹ thuật Mật mã",maxw=3.9,maxh=3.7)
p.paragraph_format.space_before=Pt(16)
p.paragraph_format.space_after=Pt(15)
line("BÁO CÁO MÔN HỌC","CoverLabel")
line("TỐI ƯU PHẦN MỀM DI ĐỘNG","CoverLabel")
p=line("ĐỀ TÀI","CoverLabel")
p.paragraph_format.space_before=Pt(21)
p=line("TỐI ƯU LẬP LỊCH VÀ XỬ LÝ ĐA LUỒNG\nCHO LUỒNG DỮ LIỆU GPS TRONG ỨNG DỤNG\nCHẠY BỘ RUNTRACKER TRÊN ANDROID","CoverTitle")
p.paragraph_format.space_after=Pt(23)
for text in ("Giáo viên hướng dẫn: ThS. Lê Bá Cường","Nhóm thực hiện: [Điền thông tin]",
             "Sinh viên thực hiện: [Họ tên – Mã sinh viên]","Lớp: [Điền thông tin]"):
    line(text,"CoverDetail")
p=line("HÀ NỘI – 2026","CoverLabel")
p.paragraph_format.space_before=Pt(44)

setup(doc.add_section(WD_SECTION.NEW_PAGE),1,"lowerRoman")
front("LỜI CẢM ƠN",entry=True)
line("Chúng em xin cảm ơn ThS. Lê Bá Cường đã hướng dẫn trong môn Tối ưu phần mềm di động. Qua đề tài, nhóm vận dụng kiến thức về lập lịch, coroutine và đồng bộ hóa để phân tích một đường xử lý dữ liệu trong ứng dụng Android.")
line("Nhóm mong nhận được góp ý về cách giới hạn kết luận, tổ chức thí nghiệm đối chứng và trình bày kết quả.")
front("TÓM TẮT",entry=True)
line("RunTracker thu thập, lọc và ghi điểm GPS trong lúc hiển thị tuyến chạy. Khi người dùng kết thúc và Room đang ghi, việc hủy collector có thể làm thiếu các điểm đã tiếp nhận. Báo cáo phân tích quy trình đóng nguồn, đợi collector rồi chốt từ Room. Kiểm thử giữ lượt ghi thứ hai cho kết quả lưu tăng từ 1/5 lên 5/5 điểm hợp lệ.")
line("Luồng bản đồ dùng projection vĩ độ và kinh độ để giảm công việc đọc và chuyển đổi. Trên tuyến 600–2.400 điểm, trung vị đọc và chuyển đổi giảm 34–44% trong phép đo cô lập. Độ trễ đến lượt vẽ chưa cải thiện nhất quán trong các lượt đối chứng. GPS tổng hợp trên emulator được dùng để kiểm soát điều kiện. Các kết luận giới hạn trong pipeline phần mềm, gồm tải dồn, đổi nhịp và hai phiên tắt màn hình.")
line("Từ khóa  Android, GPS, Room, Kotlin coroutines, lập lịch, đồng bộ hóa.","SmallNote")
front("MỤC LỤC",new=True)
field(doc.add_paragraph(style="TOC 1"),r'TOC \o "1-2" \t "FrontEntry,1" \h \z',"Cập nhật mục lục")
front("DANH MỤC HÌNH VẼ",new=True)
field(doc.add_paragraph(style="Table of Figures"),r'TOC \t "CaptionFigure,1" \h \z',"Cập nhật danh mục hình")
front("DANH MỤC BẢNG BIỂU",new=True)
field(doc.add_paragraph(style="Table of Figures"),r'TOC \t "CaptionTable,1" \h \z',"Cập nhật danh mục bảng")
front("DANH MỤC TỪ VIẾT TẮT")
table([
    ["Viết tắt","Ý nghĩa","Viết tắt","Ý nghĩa"],
    ["ADB","Android Debug Bridge","GNSS","Global Navigation Satellite System"],
    ["AGP","Android Gradle Plugin","GPS","Global Positioning System"],
    ["AVD","Android Virtual Device","I/O","Input/Output"],
    ["DAO","Data Access Object","JVM","Java Virtual Machine"],
    ["FIFO","First In, First Out","PSS","Proportional Set Size"],
    ["UI","User Interface","",""]
],(2.2,5.8,2.2,5.8))

setup(doc.add_section(WD_SECTION.NEW_PAGE),1)
for index,name in enumerate(("00-mo-dau.md","01-tong-quan.md","02-co-so-va-thiet-ke.md",
                             "03-thuc-nghiem.md","04-ket-luan.md")):
    add_chapter(name,bool(index))
p=doc.add_heading("TÀI LIỆU THAM KHẢO",1)
p.paragraph_format.page_break_before=True
for row in (HERE/"references.md").read_text(encoding="utf-8-sig").splitlines():
    m=re.fullmatch(r"(\d+)\.\s+(.+?)(?:\s+(https?://\S+))?",row.strip())
    if not m:
        continue
    number,citation,url=m.groups()
    p=line(f"[{number}] {citation}","ReferenceItem")
    if url:
        p.add_run(" ")
        external(p,"Truy cập nguồn",url)
add_chapter("05-phu-luc.md",True)
args.out.parent.mkdir(parents=True,exist_ok=True)
doc.save(args.out)
print(args.out.resolve())
