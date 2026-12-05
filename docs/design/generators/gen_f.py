from lib import *
from bands import *
from gen_g import month_grid
from gen_e import ev,stf
from gen_a import BL,GR,OR,PU
import datetime as dt
D=dt.date
def month_widget(T,wall,clean=False):
    bg="rgba(18,24,21,.88)" if T['dark'] else "rgba(255,255,255,.90)"
    wk=''.join(f'<div style="flex:1;text-align:center;font-size:11px;font-weight:500;color:{T["wk"] if i in (0,6) else T["tx2"]}">{d}</div>' for i,d in enumerate(DOW))
    dots={22:[BL],25:[BL,GR,OR],20:[PU],27:[OR],28:[BL],12:[GR],5:[BL],26:[PU]}
    if clean:
        titles={3:[('اجتماع',BL)],7:[('غداء',GR),('مراجعة',PU)],10:[('الطبيب',OR)],14:[('الفريق',BL)],17:[('تمرين',GR)],21:[('عشاء',OR)],24:[('تسليم',PU)],28:[('سفر',BL)]}
        grid=month_grid(T,D(2026,10,12),2,30,14,{},None,(13,14,15),ch=70,titles=titles)
    else:
        titles={22:[('الدراسة',BL)],27:[('التمرين',OR)],28:[('اجتماع',BL)],12:[('عشاء',GR)],5:[('مراجعة',BL)],20:[('تسليم',PU)]}
        grid=month_grid(T,D(2026,11,11),4,29,25,dots,27,(13,14,15),ch=64,titles=titles)
    def rng(r):
        fl,tx,acc=bc(T,r['k'])
        a=r['s'];b=r['e']
        return f'<span style="flex:1;display:flex;align-items:center;gap:8px;min-width:0;padding:8px 10px;border-radius:16px;background:{fl};color:{tx}"><span style="flex:none;width:8px;height:8px;border-radius:4px;background:{acc}"></span><span style="min-width:0"><span style="display:block;font-size:12.5px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{r["name"]}</span><span style="font-size:11px;opacity:.9">{n(a.day)}–{n(b.day)} {GMON[b.month-1]}</span></span></span>'
    ranges=''.join(rng(r) for r in [RANGES[1],RANGES[2]])
    w=f'''<div style="position:absolute;left:16px;right:16px;top:40px;height:700px;box-sizing:border-box;border-radius:36px;background:{bg};backdrop-filter:blur(18px);color:{T["tx"]};padding:16px 12px 14px;display:flex;flex-direction:column;overflow:hidden;box-shadow:0 18px 50px rgba(0,0,0,.25)">
<div style="display:flex;align-items:center;gap:8px;padding:0 6px"><div style="flex:1"><div style="font-family:'Amiri',serif;font-size:28px;font-weight:700;line-height:1.2;color:{T["ac"]}">{"جمادى الأولى (٥) ١٤٤٨" if clean else "جمادى الآخرة (٦) ١٤٤٨"}</div><div style="font-size:12.5px;color:{T["tx2"]}">{"أكتوبر (١٠) – نوفمبر (١١) ٢٠٢٦" if clean else "نوفمبر (١١) – ديسمبر (١٢) ٢٠٢٦"}</div></div><span style="flex:none;width:44px;height:44px;border-radius:22px;border:1.5px solid {T["ac"]};color:{T["ac"]};display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:700">{n(25)}</span><span style="flex:none;width:48px;height:48px;border-radius:24px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center">{ic("plus",26,"currentColor",2.2)}</span></div>
<div style="display:flex;gap:6px;padding:8px 6px 8px">{chip(T,"الوسم · "+n(10 if clean else 51)+" من "+n(52),"sea",stf(T["sea"],11))}{chip(T,("العواء · "+n(10)+" من "+n(13)) if clean else ("الزبانا · "+n(12)+" من "+n(13)),"st",ic("moon",12,T["st"],2.2))}</div>
<div style="display:flex;padding:0 0 4px">{wk}</div>
<div>{grid}</div>
{"" if clean else f'<div style="display:flex;gap:8px;margin-top:6px">{ranges}</div>'}
<div style="height:1px;background:{T["line"]};margin:10px 6px"></div>
<div style="padding:0 6px;display:flex;flex-direction:column;gap:9px"><div style="font-size:12px;font-weight:700;color:{T["tx2"]}">{"الأحد · "+n(14)+" جمادى الأولى (٥)" if clean else "اليوم · السبت "+n(25)}</div>{ev(T,"اجتماع الفريق","٩:٠٠ ص",BL)}{ev(T,"غداء مع أحمد","١٢:٣٠ م",GR)}{ev(T,"تمرين","٦:٠٠ م",GR) if clean else ""}</div></div>'''
    return shell(T,'ودجت الشهر · شاشة كاملة',w,extra_style=f'background:{wall}')
if __name__=='__main__':
    save('MonthWidget.dc.html',month_widget(LIGHT,'linear-gradient(180deg,#F4D2A8 0%,#D79A8E 42%,#6A6498 100%)'))
    save('MonthWidget-D.dc.html',month_widget(DARK,'linear-gradient(180deg,#0A1430 0%,#16365A 55%,#2A5A66 100%)'))
    save('MonthWidgetClean.dc.html',month_widget(LIGHT,'linear-gradient(180deg,#F4D2A8 0%,#D79A8E 42%,#6A6498 100%)',True))
    save('MonthWidgetClean-D.dc.html',month_widget(DARK,'linear-gradient(180deg,#0A1430 0%,#16365A 55%,#2A5A66 100%)',True))
    print('ok')
