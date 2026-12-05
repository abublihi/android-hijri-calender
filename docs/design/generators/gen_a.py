from lib import *
import datetime as dt

# ---- shared sample data (Saturday 5 Dec 2026 = 25 Jumada II 1448)
BL,OR,GR,PU=EVC['blue'],EVC['orange'],EVC['green'],EVC['purple']
TODAY_EVENTS=[('اجتماع الفريق','٩:٠٠ – ١٠:٠٠ ص',BL,'المكتب'),('غداء مع أحمد','١٢:٣٠ – ١:٣٠ م',GR,'مطعم الشرفة'),('موعد الطبيب','٥:٣٠ م',OR,'مستشفى الحبيب')]

def event_row(T,e,compact=False):
    title,time,col,place=e
    return f'''<a href="{link(T,"Event")}" style="display:flex;align-items:center;gap:12px;padding:10px 12px;border-radius:18px;background:{T["surf"]};border:1px solid {T["line"]}"><span style="flex:none;width:6px;align-self:stretch;border-radius:3px;background:{col}"></span><span style="flex:1;min-width:0"><span style="display:block;font-size:15px;font-weight:600;color:{T["tx"]};line-height:1.4">{title}</span><span style="display:block;font-size:12.5px;color:{T["tx2"]};line-height:1.4">{time}</span></span>{'' if compact else f'<span style="flex:none;font-size:12px;color:{T["tx2"]}">{place}</span>'}</a>'''

# ======================================================= MONTH
def month(T):
    dow=['السبت','الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة']
    wk=''.join(f'<div style="flex:1;text-align:center;font-size:11.5px;font-weight:500;color:{T["wk"] if i in (0,6) else T["tx2"]}">{d}</div>' for i,d in enumerate(dow))
    first=dt.date(2026,11,11)
    ev={22:[BL],25:[BL,GR,OR],20:[PU],27:[OR],28:[BL],12:[GR],5:[BL]}
    gold={13,14,15}; seasonstart={27}
    cells=''
    off=4
    total=off+29
    rows=(total+6)//7
    for r in range(rows):
        row=''
        for c in range(7):
            i=r*7+c-off+1
            if i<1 or i>29:
                row+='<div style="flex:1"></div>'; continue
            g=first+dt.timedelta(days=i-1)
            gs=n(g.day)
            weekend=(c==0 or c==6)
            numc=T['wk'] if weekend else T['tx']
            sel=(i==25)
            bg=f'background:{T["acc"]};' if sel else ''
            numhtml=f'<span style="width:30px;height:30px;border-radius:15px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:16px;font-weight:700">{n(i)}</span>' if sel else f'<span style="height:30px;display:flex;align-items:center;font-size:16.5px;font-weight:600;color:{numc}">{n(i)}</span>'
            bars=''.join(f'<span style="height:4px;border-radius:2px;background:{col}"></span>' for col in ev.get(i,[])[:3])
            dot=''
            if i in gold: dot=f'<span style="position:absolute;top:6px;inset-inline-start:7px;width:5px;height:5px;border-radius:3px;background:{T["gold"]}"></span>'
            if i in seasonstart: dot=f'<span style="position:absolute;top:5px;inset-inline-start:6px">{ic_star_f(8,T["sea"])}</span>'
            row+=f'<a href="{link(T,"Day")}" style="flex:1;height:64px;border-radius:16px;{bg}display:flex;flex-direction:column;align-items:center;padding-top:5px;box-sizing:border-box;position:relative">{dot}{numhtml}<span style="font-size:10px;line-height:1.3;color:{T["onacc"] if sel else T["tx2"]};margin-top:1px">{gs}</span><span style="display:flex;flex-direction:column;gap:2px;width:60%;margin-top:3px">{bars}</span></a>'
        cells+=f'<div style="display:flex;gap:2px;margin-bottom:2px">{row}</div>'
    sheet=f'''<div style="flex:1;margin-top:6px;background:{T["surf"]};border-radius:30px 30px 0 0;border-top:1px solid {T["line"]};padding:10px 16px 0;overflow:hidden;box-shadow:0 -6px 24px rgba(0,0,0,.05)">
<div style="width:36px;height:4px;border-radius:2px;background:{T["hi"]};margin:0 auto 10px"></div>
<div style="display:flex;align-items:baseline;justify-content:space-between"><div style="font-size:19px;font-weight:700">السبت {n(25)} جمادى الآخرة</div><div style="font-size:12.5px;color:{T["tx2"]}">{n(5)} ديسمبر ٢٠٢٦</div></div>
<div style="display:flex;gap:6px;margin:8px 0 10px">{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",ic_star_f(11,T["sea"]))}{chip(T,"الزبانا · "+n(12)+" من "+n(13),"st",ic("moon",12,T["st"],2.2))}</div>
<div style="display:flex;flex-direction:column;gap:8px">{event_row(T,TODAY_EVENTS[0],True)}{event_row(T,TODAY_EVENTS[1],True)}</div></div>'''
    body=appbar(T,'جمادى الآخرة ١٤٤٨','نوفمبر – ديسمبر ٢٠٢٦')+f'''<div style="flex:none;display:flex;padding:6px 12px 6px">{wk}</div><div style="flex:none;padding:0 12px">{cells}</div>{sheet}'''+navbar(T,'month')
    return shell(T,'الشهر',body)

# ======================================================= YEAR
HST=[(6,16,30),(7,16,29),(8,14,30),(9,13,29),(10,12,30),(11,11,29),(12,10,30),(1,9,29),(2,7,30),(3,9,29),(4,7,30),(5,7,29)]
def year(T):
    cards=''
    for mi,(m,d0,ln) in enumerate(HST):
        y=2026 if m>=6 else 2027
        start=dt.date(y,m,d0)
        off=(start.weekday()+2)%7   # Saturday=0
        cur=(mi==5)
        hdr=f'<div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:5px"><span style="font-size:13px;font-weight:700;color:{T["onacc"] if cur else T["tx"]}">{HMON[mi]}</span><span style="font-size:9px;color:{T["onacc"] if cur else T["tx2"]}">{n(ln)}</span></div>'
        cells=''
        for i in range(off+ln):
            if i<off: cells+='<span></span>'; continue
            d=i-off+1; c=i%7
            col=T['wk'] if c in (0,6) else (T['onacc'] if cur else T['tx'])
            if cur and d==25: cells+=f'<span style="width:15px;height:15px;border-radius:8px;background:{T["ac"]};color:{T["onac"]};font-size:9px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(d)}</span>'
            elif mi==8 and d==1: cells+=f'<span style="width:15px;height:15px;border-radius:5px;background:{T["goldc"]};color:{T["gold"]};font-size:9px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(d)}</span>'
            else: cells+=f'<span style="width:15px;height:15px;font-size:9.5px;font-weight:500;color:{col};display:flex;align-items:center;justify-content:center">{n(d)}</span>'
        bg=T['acc'] if cur else T['surf']
        cards+=f'<a href="{link(T,"Month")}" style="display:block;background:{bg};border-radius:20px;padding:10px 8px 8px;border:1px solid {T["line"] if not cur else T["ac"]}">{hdr}<div style="display:grid;grid-template-columns:repeat(7,15px);gap:1px 0;justify-content:center">{cells}</div></a>'
    body=appbar(T,'١٤٤٨ هـ','٢٠٢٦ – ٢٠٢٧ م')+f'<div style="flex:1;padding:6px 14px 0;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;align-content:start;overflow:hidden">{cards}</div>'+navbar(T,'year',fab=False)
    return shell(T,'السنة',body)

# ======================================================= AGENDA
def agenda_day(T,num,dow,greg,items,today=False,season=None,entry=None,occ=None):
    numc=T['ac'] if today else T['tx']
    col=f'''<div style="flex:none;width:58px;text-align:center"><div style="font-family:'Amiri',serif;font-size:34px;font-weight:700;line-height:1;color:{numc}">{n(num)}</div><div style="font-size:12px;font-weight:600;color:{T["ac"] if today else T["tx2"]};margin-top:2px">{dow}</div><div style="font-size:11px;color:{T["tx2"]}">{greg}</div></div>'''
    inner=''
    if occ: inner+=f'<div>{chip(T,occ,"gold",ic("moon",12,T["gold"],2.2))}</div>'
    if season: inner+=f'<div style="font-size:12.5px;color:{T["sea"]};font-weight:500">{season}</div>'
    if entry: inner+=f'''<div style="display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:18px;background:{T["seac"]};color:{T["sea"]}"><span style="flex:none;width:36px;height:36px;border-radius:12px;background:{T["surf"]};display:flex;align-items:center;justify-content:center">{ic("star",20,T["sea"],1.8)}</span><span style="flex:1"><span style="display:block;font-size:15px;font-weight:700">دخول المربعانية</span><span style="display:block;font-size:12px">٤٠ يومًا · أبرد أيام الشتاء</span></span></div>'''
    for e in items: inner+=event_row(T,e,True)
    bg=f'background:{T["surf2"]};' if today else ''
    return f'<div style="display:flex;gap:12px;padding:12px 10px;border-radius:24px;{bg}">{col}<div style="flex:1;display:flex;flex-direction:column;gap:8px;min-width:0">{inner}</div></div>'
def agenda(T):
    days=agenda_day(T,25,'السبت','٥ ديسمبر',TODAY_EVENTS[:2]+[TODAY_EVENTS[2]],True,'الوسم · ٥١ من ٥٢ · الزبانا')
    days+=agenda_day(T,26,'الأحد','٦ ديسمبر',[('مراجعة التقرير الشهري','١٠:٠٠ ص',PU,'')],False,'آخر أيام الوسم')
    days+=agenda_day(T,27,'الاثنين','٧ ديسمبر',[('التمرين','٦:٠٠ م',GR,'')],False,None,True)
    days+=agenda_day(T,1,'الخميس','١٠ ديسمبر',[],False,None,False,'غرة رجب ١٤٤٨')
    body=appbar(T,'الأجندة','الأحداث القادمة',today=True)+f'<div style="flex:1;padding:4px 10px 0;overflow:hidden;display:flex;flex-direction:column;gap:2px">{days}</div>'+navbar(T,'agenda')
    return shell(T,'الأجندة',body)

# ======================================================= DAY
def day(T):
    H=46; start=8
    hours=''
    for h in range(start,19):
        lab=n(h if h<=12 else h-12)+(' ص' if h<12 else ' م')
        hours+=f'<div style="position:absolute;top:{(h-start)*H}px;left:0;right:0;height:{H}px;border-top:1px solid {T["line"]}"><span style="position:absolute;top:-9px;inset-inline-start:0;font-size:11px;color:{T["tx2"]};background:{T["bg"]};padding-inline-end:6px">{lab}</span></div>'
    def block(sh,sm,eh,em,title,col):
        top=(sh-start+sm/60)*H; ht=((eh*60+em)-(sh*60+sm))/60*H
        return f'<a href="{link(T,"Event")}" style="position:absolute;top:{top+1:.0f}px;height:{ht-2:.0f}px;inset-inline-start:52px;inset-inline-end:0;border-radius:14px;background:{col}22;border:1.5px solid {col}66;padding:6px 12px;box-sizing:border-box;overflow:hidden"><span style="display:block;font-size:14px;font-weight:600;color:{T["tx"]}">{title}</span></a>'
    blocks=block(9,0,10,0,'اجتماع الفريق',BL)+block(12,30,13,30,'غداء مع أحمد',GR)+block(17,30,18,0,'موعد الطبيب',OR)
    nowtop=(11+20/60-start)*H
    now=f'<div style="position:absolute;top:{nowtop:.0f}px;left:0;right:0;height:2px;background:{T["wk"]}"><span style="position:absolute;inset-inline-end:-4px;top:-4px;width:10px;height:10px;border-radius:5px;background:{T["wk"]}"></span></div>'
    hd=f'''<div style="flex:none;padding:14px 20px 4px;display:flex;align-items:center;gap:6px"><a href="{link(T,"Month")}" aria-label="رجوع" style="flex:none;width:44px;height:44px;margin-inline-start:-8px;display:flex;align-items:center;justify-content:center">{ic("back",24)}</a><div style="flex:1"></div><span style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("chevr",22)}</span><span style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("chevl",22)}</span></div>
<div style="flex:none;padding:0 22px 10px"><div style="font-family:'Amiri',serif;font-size:38px;font-weight:700;line-height:1.2;color:{T["ac"]}">السبت {n(25)} جمادى الآخرة</div><div style="font-size:14px;color:{T["tx2"]}">{n(5)} ديسمبر ٢٠٢٦ · ١٤٤٨ هـ</div><div style="display:flex;gap:6px;margin-top:10px">{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",ic_star_f(11,T["sea"]))}{chip(T,"الزبانا · "+n(12)+" من "+n(13),"st",ic("moon",12,T["st"],2.2))}</div></div>'''
    tl=f'<div style="flex:1;margin:0 14px;position:relative;overflow:hidden"><div style="position:relative;height:{11*H}px;margin-top:8px">{hours}{blocks}{now}</div></div>'
    return shell(T,'اليوم',hd+tl+navbar(T,'month'))

if __name__=='__main__':
    for T in (LIGHT,DARK):
        s=T['sfx']
        save(f'Month{s}.dc.html',month(T)); save(f'Year{s}.dc.html',year(T)); save(f'Agenda{s}.dc.html',agenda(T)); save(f'Day{s}.dc.html',day(T))
    print('ok')
