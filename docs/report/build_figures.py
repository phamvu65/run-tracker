"""Render original RunTracker diagrams and charts backed by archived observations."""
from collections import Counter
from csv import DictReader
from math import atan2, ceil, cos, sin
from pathlib import Path
import os
import re

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from PIL import Image, ImageDraw, ImageFont

REPORT = Path(__file__).resolve().parent
FIGURES = REPORT / "figures"
DATA = REPORT.parent / "gps-optimization"
FIGURES.mkdir(exist_ok=True)
NAVY = "#17344D"
BLUE = "#226986"
TEAL = "#287B68"
GRAY = "#637181"
ORANGE = "#B04B32"
PALE = "#E9F2F6"
FONT_DIR = Path(os.environ.get("WINDIR", "C:/Windows")) / "Fonts"
UI = lambda size: ImageFont.truetype(str(FONT_DIR / "arial.ttf"), size)
UI_BOLD = lambda size: ImageFont.truetype(str(FONT_DIR / "arialbd.ttf"), size)
plt.rcParams.update({"font.family":"DejaVu Sans", "font.size":10, "axes.spines.top":False,
                     "axes.spines.right":False, "axes.labelcolor":NAVY, "text.color":NAVY,
                     "xtick.color":NAVY, "ytick.color":NAVY, "legend.frameon":False})

def canvas(height):
    image = Image.new("RGB", (1400, height), "white")
    return image, ImageDraw.Draw(image)

def center(draw, pos, text, font, fill=NAVY):
    draw.multiline_text(pos, text, font=font, fill=fill, anchor="mm", align="center", spacing=9)

def box(draw, x, y, width, height, label, sub=None, fill=PALE):
    draw.rounded_rectangle((x-width/2,y-height/2,x+width/2,y+height/2),
                           16, fill=fill, outline="#A8BEC9", width=2)
    center(draw,(x,y-21 if sub else y),label,UI_BOLD(34))
    if sub:
        center(draw,(x,y+30),sub,UI(27),GRAY)

def arrow(draw,start,end,color=BLUE):
    draw.line([start,end],fill=color,width=5)
    theta=atan2(end[1]-start[1],end[0]-start[0])
    draw.polygon([end,(end[0]-17*cos(theta+.49),end[1]-17*sin(theta+.49)),
                      (end[0]-17*cos(theta-.49),end[1]-17*sin(theta-.49))],fill=color)

def diagram(name, rows, footer=None):
    """Draw one labeled track per row. Arrows between boxes follow the data path."""
    image,d=canvas(204*len(rows)+(75 if footer else 10))
    for i,(heading, labels) in enumerate(rows):
        top=20+i*204
        d.text((30,top),heading,fill=GRAY,font=UI_BOLD(26))
        stride=1330/len(labels)
        width=stride-45
        for j,part in enumerate(labels):
            label,sub=part if isinstance(part,tuple) else (part,None)
            x=35+stride*(j+.5)
            y=top+105
            box(d,x,y,width,119,label,sub)
            if j and heading != "KẾT QUẢ PHÂN LOẠI":
                arrow(d,(x-stride+width/2+3,y),(x-width/2-7,y))
    if footer:
        center(d,(700,image.height-40),footer,UI(28),GRAY)
    image.save(FIGURES / name)

def sequence(name, messages, footer):
    image,d=canvas(142+len(messages)*105+82)
    lanes=(150,520,880,1250)
    for x,label in zip(lanes,("Màn ghi","Service / nguồn","Collector","Room")):
        box(d,x,53,267,104,label)
        d.line((x,108,x,image.height-91),fill="#CBD7DE",width=3)
    for idx,(a,b,text,is_error) in enumerate(messages):
        y=178+idx*105
        color=ORANGE if is_error else BLUE
        direction=1 if a<b else -1
        arrow(d,(lanes[a]+8*direction,y),(lanes[b]-8*direction,y),color)
        center(d,((lanes[a]+lanes[b])/2,y-27),text,UI(29),color)
    center(d,(700,image.height-44),footer,UI(28),GRAY)
    image.save(FIGURES / name)

diagram("architecture.png", [
    ("GHI VỊ TRÍ", [("Fused Location","Nguồn vị trí"),("Dịch vụ theo dõi","Quản lý phiên ghi"),("Lớp dữ liệu","Lọc / chuyển đổi"),("Room","Tuyến và hoạt động")]),
    ("QUAN SÁT TUYẾN", [("Truy vấn tuyến","Quan sát dữ liệu"),("Lớp dữ liệu","Dữ liệu bản đồ"),("ViewModel","Trạng thái bản đồ"),("Bản đồ","Tuyến trực tiếp")]),
], "Lệnh vòng đời đi từ màn ghi đến dịch vụ theo dõi.")
diagram("as-is.png", [
    ("ĐƯỜNG GHI", [("Callback","Luồng chính"),("Kênh đệm","Gửi không chặn"),("Collector","Một điểm mỗi lần"),("Room","Ghi từng điểm")]),
    ("ĐƯỜNG ĐỌC CŨ", [("Room","Đọc đầy đủ"),("Bản ghi điểm","Đủ 8 trường"),("Dữ liệu miền","Danh sách trung gian"),("Tọa độ","Dựng lại tuyến")]),
], "Lệnh Kết thúc ở A hủy collector khi có thể còn điểm chờ.")
diagram("dispatch.png", [
    ("ĐIỀU PHỐI Ở TẦNG ỨNG DỤNG", [("Main","Callback và UI"),("Default","Tác vụ tính toán"),("Nhập xuất","Truy vấn bất đồng bộ")]),
    ("ĐƠN VỊ HỆ ĐIỀU HÀNH LẬP LỊCH", [("Main thread","Looper và giao diện"),("Worker pool","Tiếp tục coroutine"),("Luồng truy vấn","Thực thi truy vấn")]),
], "Luồng phía trên mô tả các chặng ứng dụng, phía dưới mô tả ngữ cảnh thực thi.")
diagram("queue.png", [
    ("ĐƯỜNG GỬI THÀNH CÔNG", [("Producer","Callback GPS"),("Kênh hữu hạn","Giới hạn dung lượng"),("Consumer","Lọc rồi ghi")]),
    ("KẾT QUẢ PHÂN LOẠI", [("Đã nhận","Gửi thành công"),("Bộ đệm đầy","Từ chối, ghi cảnh báo"),("Kênh đã đóng","Từ chối sau ranh giới")]),
], "Hàng dưới liệt kê ba kết quả của cùng một thao tác gửi.")
diagram("to-be.png", [
    ("GHI THEO THỨ TỰ", [("Callback","Main"),("Bộ đệm","Gửi không chặn"),("Collector","Default"),("Room","Lọc và lưu")]),
    ("ĐỌC CHO MÀN GHI", [("Projection","Vĩ độ và kinh độ"),("ViewModel","Tuyến theo phiên"),("Polyline","Danh sách toàn tuyến")]),
    ("KẾT THÚC PHIÊN", [("Đóng đầu vào","Ngừng nhận GPS"),("Đợi collector","Hoàn tất các lượt ghi"),("Chốt từ Room","Sau đó báo hoàn tất")]),
])
sequence("finish-before.png", [
    (2,3,"Ghi điểm thứ nhất",False),
    (2,3,"Ghi điểm thứ hai bị giữ",True),
    (0,1,"Yêu cầu Kết thúc",False),
    (1,2,"Hủy tác vụ thu thập",True),
    (1,3,"Tổng hợp từ dữ liệu đang có",True),
    (1,0,"Báo hoàn tất",False),
], "Trong ca đối chứng, Room chỉ có điểm đầu khi bản A hoàn tất.")
sequence("finish-after.png", [
    (2,3,"Lượt ghi thứ hai đang chờ",True),
    (0,1,"Yêu cầu Kết thúc",False),
    (1,2,"Đóng nguồn, đợi collector",False),
    (2,3,"Ghi tiếp những điểm hợp lệ đã nhận",False),
    (2,1,"Hoàn tất xử lý điểm chờ",False),
    (1,3,"Chốt từ Room",False),
    (1,0,"Báo phiên hoàn tất",False),
], "Tín hiệu thành công nằm sau lưu và chốt, với điều kiện ghi thành công.")
image,d=canvas(440)
for x,label,sub in [(220,"CHƯA GHI","Chưa ghi"),(700,"ĐANG GHI","Đang thu thập"),
                    (1180,"TẠM DỪNG","Tạm dừng")]:
    box(d,x,98,290,112,label,sub)
arrow(d,(368,85),(545,85))
center(d,(455,49),"Bắt đầu",UI(28))
arrow(d,(849,85),(1025,85))
center(d,(938,49),"Tạm dừng",UI(28))
arrow(d,(1025,135),(850,135))
center(d,(938,174),"Tiếp tục",UI(28))
box(d,700,326,414,121,"Giai đoạn chốt phiên","Đóng sớm, đợi rồi chốt hoặc xóa")
arrow(d,(700,158),(700,261))
center(d,(493,214),"Kết thúc / Hủy",UI(31))
d.line(((493,326),(220,326)),fill=BLUE,width=5)
arrow(d,(220,326),(220,157))
center(d,(378,373),"Dọn trạng thái",UI(28))
d.line(((1180,158),(1180,326)),fill=BLUE,width=5)
arrow(d,(1180,326),(911,326))
center(d,(1050,373),"Kết thúc / Hủy",UI(28))
image.save(FIGURES/"states.png")

def read_csv(name):
    with (DATA/name).open(encoding="utf-8-sig", newline="") as source:
        return list(DictReader(source))

def rank(values,p):
    values=sorted(values)
    return values[ceil(len(values)*p)-1]

def ms(rows, key, p):
    return rank([int(r[key]) for r in rows if r[key]],p)/1e6

def vn(value):
    return f"{value:.2f}".replace(".",",")

def plot(name, labels, series, ylabel, max_y=None, decimals=0):
    fig,ax=plt.subplots(figsize=(7.0,3.0),layout="constrained")
    width=.72/len(series)
    for i,(label, values, color) in enumerate(series):
        positions=[x+(i-(len(series)-1)/2)*width for x in range(len(labels))]
        bars=ax.bar(positions,values,width*.94,color=color,label=label)
        texts=[f"{v:.{decimals}f}".replace(".",",") for v in values]
        ax.bar_label(bars,labels=texts,padding=3,fontsize=9)
    ax.set_xticks(range(len(labels)),labels)
    ax.set_ylabel(ylabel)
    ax.set_ylim(0,max_y or max(max(v) for _,v,_ in series)*1.20)
    ax.grid(axis="y",alpha=.19)
    ax.set_axisbelow(True)
    if len(series)>1:
        ax.legend(loc="upper center",bbox_to_anchor=(.5,1.14),ncol=len(series))
    fig.savefig(FIGURES/name,dpi=220,facecolor="white")
    plt.close(fig)

rows=read_csv("evaluation-samples.csv")
summary=read_csv("evaluation-summary.csv")
runs=Counter(r["run"] for r in rows)
assert len(rows)==248 and Counter(runs.values())=={8:22,12:6},runs
case=[r for r in rows if r["warmup"]=="false" and runs[r["run"]]==8]
frequency=[r for r in rows if r["warmup"]=="false" and runs[r["run"]]==12]
sizes=("600","1200","2400")
labels=("600 điểm","1.200 điểm","2.400 điểm")
variants=("legacy","projected")
def computed(values, key, **filters):
    selected=[r for r in values if all(r[k]==v for k,v in filters.items())]
    aliases={"variant":"Variant","route_points":"RoutePoints","interval_ms":"IntervalMs"}
    corroborating=[r for r in summary if r["Measure"]==key and
                   all(r[aliases[k]]==v for k,v in filters.items()) and
                   int(r["Samples"])==len(selected)]
    p95=ms(selected,key,.95)
    assert len(corroborating)==1 and abs(p95-float(corroborating[0]["P95Ms"]))<.001,(key,filters)
    return p95

evidence=(REPORT/"evidence.md").read_text(encoding="utf-8-sig")
query=re.findall(r"route_points=(\d+) n=30 legacy_p50_ms=([.\d]+) projected_p50_ms=([.\d]+)",evidence)
assert [r[0] for r in query]==list(sizes)
plot("finish-result.png",["A: hủy collector","B: đóng và chờ","C: bản tối ưu"],
     [("Tỷ lệ lưu",[100*1/5,100*5/5,100*5/5],BLUE)],"Tỷ lệ lưu (%)",117)
plot("burst.png",["Lượt thử gửi","Điểm được nhận","Lượt từ chối","Điểm đã lưu"],
     [("Lượt hoặc điểm",[512,66,446,66],BLUE)],"Số lượt hoặc điểm",600)
plot("draw.png",labels,[(f"{name}",[
    computed(case,"receive_to_draw_traversal_ns",variant=variant,route_points=size,interval_ms="3000")
    for size in sizes],color) for name,variant,color in zip(("B: đọc đầy đủ","C: projection"),variants,(GRAY,TEAL))],
    "P95 đến lượt vẽ (ms)",310,2)
plot("query.png",labels,[("B: đọc đầy đủ",[float(r[1]) for r in query],GRAY),
                        ("C: projection",[float(r[2]) for r in query],TEAL)],"P50 đọc và chuyển đổi (ms)",13,2)
measures=("queue_wait_ns","receive_to_store_ns","receive_to_draw_traversal_ns")
plot("frequency.png",["Chờ collector","Đến Room","Đến lượt vẽ"],[
    (label,[computed(frequency,key,variant="projected",route_points="1200",interval_ms=pace)
            for key in measures],color)
    for label,pace,color in (("3 giây","3000",GRAY),("1 giây","1000",TEAL))],"P95 (ms)",286,2)
fig,ax=plt.subplots(figsize=(7.0,3.0),layout="constrained")
for minute,color in [(30,BLUE),(60,ORANGE)]:
    long=[r for r in read_csv(f"real-time-{minute}m.csv") if r["warmup"]=="false"]
    n=minute//10
    assert len(long)==minute*20-3
    groups=[[] for _ in range(n)]
    for r in long:
        groups[min(n-1,int(r["index"])//200)].append(r)
    p95=[ms(group,"receive_to_store_ns",.95) for group in groups]
    print(f"{minute} phút: " + ", ".join(vn(x) for x in p95))
    ax.plot(range(1,n+1),p95,marker="o",color=color,linewidth=2,label=f"Phiên {minute} phút")
ax.set(xlabel="Khoảng 10 phút theo thứ tự",ylabel="P95 đến Room (ms)",xticks=list(range(1,7)),ylim=(0,150))
ax.legend(loc="upper right")
ax.grid(alpha=.18)
fig.savefig(FIGURES/"long-latency.png",dpi=220,facecolor="white")
plt.close(fig)
print("Checked 248 raw samples and their charted p95 values against evaluation-summary.csv.")
