from lib import *
from gen_b import SKY,SEA_STAR,BLU_STAR
from gen_a import BL,OR,GR,PU
CW,CH=80,88
def sz(c,r): return c*CW-8, r*CH-8
def crescent(color,size):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2a10 10 0 1 0 0 20a7.6 7.6 0 1 1 0-20z" fill="{color}"/></svg>'
def stf(c,s=14): return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="{c}" aria-hidden="true"><path d="{P["star"]}"/></svg>'
def glass(T,c,r,inner,pad=14,extra='',rad=None):
    w,h=sz(c,r)
    bg="rgba(22,28,25,.82)" if T['dark'] else "rgba(255,255,255,.84)"
    rr=rad if rad is not None else (22 if r==1 else 28)
    return f'<div style="width:{w}px;height:{h}px;box-sizing:border-box;border-radius:{rr}px;background:{bg};backdrop-filter:blur(16px);color:{T["tx"]};padding:{pad}px;overflow:hidden;position:relative;flex:none;{extra}">{inner}</div>'
def night(c,r,inner,pad=14):
    w,h=sz(c,r)
    return f'<div style="width:{w}px;height:{h}px;box-sizing:border-box;border-radius:{22 if r==1 else 28}px;background:{SKY};color:#fff;padding:{pad}px;overflow:hidden;position:relative;flex:none">{night_dots(c*7+r,max(6,c*r*5),w,h)}<div style="position:relative;height:100%">{inner}</div></div>'
def cap(T,t): return f'<div style="font-size:11px;color:#fff;background:rgba(0,0,0,.35);padding:2px 8px;border-radius:9px;margin-top:6px;display:inline-block">{t}</div>'
def item(T,w,inner,label): return f'<div style="display:flex;flex-direction:column;align-items:flex-start">{inner}{cap(T,label)}</div>'

def moon11(T): return glass(T,1,1,f'<div style="height:100%;display:flex;align-items:center;justify-content:center">{crescent(T["ac"],36)}</div>',8,rad=26)
def moon21(T): return glass(T,2,1,f'<div style="height:100%;display:flex;align-items:center;gap:10px">{crescent(T["ac"],30)}<span><span style="display:block;font-size:12px;color:{T["tx2"]}">آخر الهلال</span><span style="font-size:15px;font-weight:700">٢٥ جمادى الآخرة (٦)</span></span></div>',12)
def date21(T): return glass(T,2,1,f'<div style="height:100%;display:flex;flex-direction:column;justify-content:center"><span style="font-size:11.5px;color:{T["tx2"]}">السبت · ٥ ديسمبر (١٢)</span><span style="font-size:16px;font-weight:700;color:{T["ac"]}">{n(25)} جمادى الآخرة (٦)</span></div>',12)
def date41(T): return glass(T,4,1,f'<div style="height:100%;display:flex;align-items:center;gap:12px">{crescent(T["ac"],34)}<span style="flex:1"><span style="display:block;font-size:11.5px;color:{T["tx2"]}">السبت · ٥ ديسمبر (١٢) ٢٠٢٦</span><span style="font-size:19px;font-weight:700">{n(25)} جمادى الآخرة (٦) ١٤٤٨</span></span></div>',14)
def date22(T): return glass(T,2,2,f'<span style="position:absolute;top:14px;inset-inline-start:14px">{crescent(T["ac"],24)}</span><div style="font-size:12.5px;color:{T["tx2"]};text-align:end">السبت</div><div style="font-family:\'Amiri\',serif;font-size:68px;font-weight:700;line-height:1.05;color:{T["ac"]};text-align:center;margin-top:2px">{n(25)}</div><div style="font-size:13px;font-weight:700;text-align:center">جمادى الآخرة (٦) ١٤٤٨</div><div style="font-size:11px;color:{T["tx2"]};text-align:center">٥ ديسمبر (١٢) ٢٠٢٦</div>',14)
def date42(T): return glass(T,4,2,f'<div style="height:100%;display:flex;align-items:center;gap:16px"><span style="font-family:\'Amiri\',serif;font-size:92px;font-weight:700;line-height:1;color:{T["ac"]}">{n(25)}</span><span style="flex:1"><span style="display:block;font-size:12.5px;color:{T["tx2"]}">السبت</span><span style="display:block;font-size:20px;font-weight:700">جمادى الآخرة (٦) ١٤٤٨</span><span style="display:block;font-size:12px;color:{T["tx2"]};margin-bottom:6px">٥ ديسمبر (١٢) ٢٠٢٦</span>{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",stf(T["sea"],11))}</span><span style="align-self:flex-start">{crescent(T["ac"],26)}</span></div>',16)

def stars21(T): return night(2,1,f'<div style="height:100%;display:flex;align-items:center;gap:8px">{stf(SEA_STAR,18)}<span><span style="display:block;font-size:11px;color:{SEA_STAR}">الوسم</span><span style="font-size:14px;font-weight:700">{n(51)} من {n(52)}</span></span></div>',12)
def stars41(T): return night(4,1,f'<div style="height:100%;display:flex;flex-direction:column;justify-content:center;gap:5px"><div style="display:flex;justify-content:space-between;align-items:baseline"><span style="font-family:\'Amiri\',serif;font-size:24px;font-weight:700">الوسم</span><span style="font-size:12px;color:{BLU_STAR};font-weight:600">نوء الزبانا · {n(12)}/{n(13)}</span></div><div style="height:5px;border-radius:3px;background:rgba(255,255,255,.2)"><div style="width:98%;height:100%;border-radius:3px;background:{SEA_STAR}"></div></div></div>',14)
def stars22(T): return night(2,2,f'<div style="font-size:12px;color:{SEA_STAR};font-weight:600;display:flex;align-items:center;gap:5px">{stf(SEA_STAR,13)}الموسم</div><div style="font-family:\'Amiri\',serif;font-size:36px;font-weight:700;line-height:1.2">الوسم</div><div style="height:5px;border-radius:3px;background:rgba(255,255,255,.2);margin:2px 0 8px"><div style="width:98%;height:100%;border-radius:3px;background:{SEA_STAR}"></div></div><div style="font-size:11.5px;color:#C9D6EA">اليوم {n(51)} من {n(52)}</div><div style="font-size:12.5px;color:{BLU_STAR};font-weight:600;margin-top:10px">نوء الزبانا</div>',16)
def stars42(T): return night(4,2,f'<div style="height:100%;display:flex;gap:14px"><div style="flex:1"><div style="font-size:12px;color:{SEA_STAR};font-weight:600">الموسم · اليوم {n(51)} من {n(52)}</div><div style="font-family:\'Amiri\',serif;font-size:40px;font-weight:700;line-height:1.2">الوسم</div><div style="height:5px;border-radius:3px;background:rgba(255,255,255,.2);margin:4px 0 8px"><div style="width:98%;height:100%;border-radius:3px;background:{SEA_STAR}"></div></div><div style="font-size:12px;color:#C9D6EA">المربعانية بعد يومين</div></div><div style="width:1px;background:rgba(255,255,255,.18)"></div><div style="flex:1"><div style="font-size:12px;color:{BLU_STAR};font-weight:600">النوء · {n(12)} من {n(13)}</div><div style="font-family:\'Amiri\',serif;font-size:34px;font-weight:700;line-height:1.2">الزبانا</div><div style="font-size:12px;color:#DCE6F5;margin-top:6px">يطلع: الزبانا</div><div style="font-size:12px;color:#DCE6F5">يغيب: الثريا</div></div></div>',16)

def ev(T,t,tm,col): return f'<div style="display:flex;align-items:center;gap:10px"><span style="width:6px;height:30px;border-radius:3px;background:{col};flex:none"></span><span style="flex:1;min-width:0"><span style="display:block;font-size:13.5px;font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{t}</span></span><span style="font-size:12px;color:{T["tx2"]}">{tm}</span></div>'
def event22(T): return glass(T,2,2,f'<div style="font-size:11.5px;font-weight:700;color:{T["ac"]}">التالي · بعد ٣٠ دقيقة</div><div style="font-size:30px;font-weight:700;margin-top:6px;line-height:1.1">١٢:٣٠</div><div style="font-size:11px;color:{T["tx2"]}">م</div><div style="font-size:15px;font-weight:700;margin-top:8px">غداء مع أحمد</div><div style="font-size:12px;color:{T["tx2"]}">مطعم الشرفة</div>',16)
def event42(T): return glass(T,4,2,f'<div style="font-size:12.5px;font-weight:700;color:{T["ac"]};margin-bottom:8px">الأحداث القادمة</div><div style="display:flex;flex-direction:column;gap:10px">{ev(T,"اجتماع الفريق","٩:٠٠ ص",BL)}{ev(T,"غداء مع أحمد","١٢:٣٠ م",GR)}{ev(T,"موعد الطبيب","٥:٣٠ م",OR)}</div>',16)
def agenda43(T): return glass(T,4,3,f'<div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:8px"><span style="font-size:14px;font-weight:700;color:{T["ac"]}">الأجندة</span><span style="width:32px;height:32px;border-radius:16px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center">{ic("plus",18,"currentColor",2.2)}</span></div><div style="font-size:12px;font-weight:700;color:{T["tx2"]};margin-bottom:4px">اليوم · السبت {n(25)}</div><div style="display:flex;flex-direction:column;gap:8px">{ev(T,"اجتماع الفريق","٩:٠٠ ص",BL)}{ev(T,"غداء مع أحمد","١٢:٣٠ م",GR)}{ev(T,"موعد الطبيب","٥:٣٠ م",OR)}</div><div style="font-size:12px;font-weight:700;color:{T["tx2"]};margin:8px 0 4px">الأحد · {n(26)}</div>{ev(T,"مراجعة التقرير","١٠:٠٠ ص",PU)}',16)
def agenda44(T): return glass(T,4,4,f'<div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:8px"><span style="font-size:14px;font-weight:700;color:{T["ac"]}">الأجندة</span><span style="width:32px;height:32px;border-radius:16px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center">{ic("plus",18,"currentColor",2.2)}</span></div><div style="font-size:12px;font-weight:700;color:{T["tx2"]};margin-bottom:4px">اليوم · السبت {n(25)} · الوسم {n(51)}/{n(52)}</div><div style="display:flex;flex-direction:column;gap:8px">{ev(T,"اجتماع الفريق","٩:٠٠ ص",BL)}{ev(T,"غداء مع أحمد","١٢:٣٠ م",GR)}{ev(T,"موعد الطبيب","٥:٣٠ م",OR)}</div><div style="font-size:12px;font-weight:700;color:{T["tx2"]};margin:10px 0 4px">الإثنين · {n(27)}</div><div style="padding:8px 10px;border-radius:14px;background:{T["seac"]};color:{T["sea"]};font-size:12.5px;font-weight:700;margin-bottom:6px">دخول المربعانية · ٤٠ يومًا</div>{ev(T,"التمرين","٦:٠٠ م",GR)}<div style="font-size:12px;font-weight:700;color:{T["tx2"]};margin:10px 0 4px">الخميس · غرة رجب</div>{ev(T,"سفر إلى جدة","طوال اليوم",PU)}',16)

def mgrid(T,rows_h,big=True,cols_w=None):
    cells=''
    for i,t in enumerate(['س','ح','ن','ث','ر','خ','ج']): cells+=f'<span style="text-align:center;font-size:10.5px;color:{T["wk"] if i in (0,6) else T["tx2"]}">{t}</span>'
    for i in range(4): cells+='<span></span>'
    for d in range(1,30):
        c=(d+3)%7
        if d==25: cells+=f'<span style="height:{rows_h}px;border-radius:{rows_h//2}px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:700">{n(d)}</span>'
        else:
            ev_=f'<span style="position:absolute;bottom:0;width:4px;height:4px;border-radius:2px;background:{BL}"></span>' if d in (12,20,22,27) else ''
            cells+=f'<span style="height:{rows_h}px;position:relative;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;color:{T["wk"] if c in (0,6) else T["tx"]}">{n(d)}{ev_}</span>'
    return f'<div style="display:grid;grid-template-columns:repeat(7,1fr);gap:1px 0">{cells}</div>'
def month_hdr(T,small=False):
    return f'<div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:4px"><span style="font-family:\'Amiri\',serif;font-size:{19 if small else 22}px;font-weight:700;color:{T["ac"]}">جمادى الآخرة (٦) ١٤٤٨</span><span style="width:32px;height:32px;border-radius:16px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center">{ic("plus",18,"currentColor",2.2)}</span></div>'
def month43(T): return glass(T,4,3,month_hdr(T,True)+mgrid(T,26),12)
def month44(T): return glass(T,4,4,month_hdr(T)+mgrid(T,34)+f'<div style="display:flex;gap:6px;margin-top:10px">{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",stf(T["sea"],11))}{chip(T,"الزبانا","st")}</div>',14)
def month64(T):
    side=f'<div style="width:1px;background:{T["line"]}"></div><div style="width:170px;display:flex;flex-direction:column;gap:8px"><div style="font-size:12.5px;font-weight:700;color:{T["ac"]}">السبت · {n(25)} جمادى الآخرة (٦)</div>{ev(T,"اجتماع","٩:٠٠",BL)}{ev(T,"غداء","١٢:٣٠",GR)}{ev(T,"الطبيب","٥:٣٠",OR)}<div style="margin-top:auto">{chip(T,"الوسم · "+n(51)+"/"+n(52),"sea",stf(T["sea"],11))}</div></div>'
    return glass(T,6,4,f'<div style="height:100%;display:flex;gap:14px"><div style="flex:1;min-width:0">{month_hdr(T)}{mgrid(T,34)}</div>{side}</div>',14)
def week64(T):
    # week strip + agenda for foldable
    days=''
    for d,num,today in [('س',25,1),('ح',26,0),('ن',27,0),('ث',28,0),('ر',29,0),('خ',1,0),('ج',2,0)]:
        days+=f'<span style="flex:1;text-align:center"><span style="display:block;font-size:10.5px;color:{T["tx2"]}">{d}</span><span style="display:inline-flex;width:34px;height:34px;border-radius:17px;align-items:center;justify-content:center;font-family:\'Amiri\',serif;font-size:20px;font-weight:700;{"background:"+T["ac"]+";color:"+T["onac"]+";" if today else ""}">{n(num)}</span></span>'
    return glass(T,6,3,f'<div style="font-size:14px;font-weight:700;color:{T["ac"]};margin-bottom:6px">٢٥ جمادى الآخرة (٦) – ٢ رجب (٧)</div><div style="display:flex">{days}</div><div style="display:flex;gap:16px;margin-top:10px"><div style="flex:1;display:flex;flex-direction:column;gap:8px">{ev(T,"اجتماع الفريق","٩:٠٠ ص",BL)}{ev(T,"غداء مع أحمد","١٢:٣٠ م",GR)}</div><div style="flex:1;display:flex;flex-direction:column;gap:8px">{ev(T,"موعد الطبيب","٥:٣٠ م",OR)}{ev(T,"التمرين · الإثنين","٦:٠٠ م",GR)}</div></div>',14)

def gallery(T,wall):
    def row(label,items):
        its=''.join(item(T,0,w,l) for w,l in items)
        return f'<div><div style="display:inline-block;font-size:13px;font-weight:700;color:#fff;background:rgba(0,0,0,.42);padding:4px 12px;border-radius:12px;margin-bottom:10px">{label}</div><div style="display:flex;gap:14px;align-items:flex-start">{its}</div></div>'
    body=f'''<div style="padding:40px 40px;display:flex;flex-direction:column;gap:26px"><div style="font-family:'Amiri',serif;font-size:48px;font-weight:700;color:#fff;text-shadow:0 2px 12px rgba(0,0,0,.35)">التطبيقات المصغرة · كل الأحجام</div>
{row("صف واحد · ١×١ و٢×١ و٤×١",[(moon11(T),"١×١ الهلال"),(moon21(T),"٢×١ الهلال"),(date21(T),"٢×١ التاريخ"),(stars21(T),"٢×١ الموسم"),(date41(T),"٤×١ التاريخ"),(stars41(T),"٤×١ الموسم والنوء")])}
{row("صفان · ٢×٢ و٤×٢",[(date22(T),"٢×٢ التاريخ"),(stars22(T),"٢×٢ الموسم"),(event22(T),"٢×٢ الحدث التالي"),(date42(T),"٤×٢ التاريخ"),(stars42(T),"٤×٢ الموسم والنوء")])}
{row("٤×٢ و٤×٣",[(event42(T),"٤×٢ الأحداث القادمة"),(month43(T),"٤×٣ الشهر"),(agenda43(T),"٤×٣ الأجندة")])}
{row("٤×٤ والشاشات القابلة للطي · ٦ أعمدة",[(month44(T),"٤×٤ الشهر"),(agenda44(T),"٤×٤ الأجندة"),(month64(T),"٦×٤ الشهر مع لوحة اليوم"),])}
{row("٦×٣ للشاشة القابلة للطي",[(week64(T),"٦×٣ الأسبوع والأحداث")])}</div>'''
    return head('كل أحجام التطبيقات المصغرة',1320,1800)+f'<div style="width:1320px;height:1800px;box-sizing:border-box;background:{wall};color:#fff;font-family:\'IBM Plex Sans Arabic\',system-ui,sans-serif;direction:rtl;overflow:hidden">{body}</div>\n'+tail(1320,1800)

if __name__=='__main__':
    save('WidgetsAll.dc.html',gallery(LIGHT,'linear-gradient(180deg,#F4D2A8 0%,#D79A8E 40%,#6A6498 100%)'))
    save('WidgetsAll-D.dc.html',gallery(DARK,'linear-gradient(180deg,#0A1430 0%,#16365A 55%,#2A5A66 100%)'))
    print('ok')
