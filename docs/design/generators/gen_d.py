from lib import *
from gen_a import TODAY_EVENTS,BL,OR,GR,PU,HST
from gen_b import SKY,SEA_STAR,BLU_STAR,sky_svg,factrow,seg_icon,SEA_ICON,SEASONS_UP,NAWH_LIST
from gen_c import srow,sec,val
import datetime as dt
from bands import top,row_bands,bc,BANDS,active,gen_card
W,H=840,720
def LK(T,name): return f'{name}{T["sfx"]}.dc.html'
def rail(T,active):
    items=[('LMonth','الشهر','cal'),('LWeek','الأسبوع','week'),('LYear','السنة',None),('LAgenda','الأجندة','agenda'),('LStars','النجوم','star')]
    out=''
    for k,lab,icn in items:
        icon=ic_year(24) if icn is None else ic(icn,24)
        on=(k==active)
        out+=f'<a href="{LK(T,k)}" aria-label="{lab}" style="display:flex;flex-direction:column;align-items:center;gap:4px;width:72px;color:{T["onacc"] if on else T["tx2"]}"><span style="width:56px;height:32px;border-radius:16px;background:{T["acc"] if on else "transparent"};display:flex;align-items:center;justify-content:center">{icon}</span><span style="font-size:11.5px;font-weight:{700 if on else 500};color:{T["tx"] if on else T["tx2"]}">{lab}</span></a>'
    gear=f'<a href="{LK(T,"LSettings")}" aria-label="الإعدادات" style="display:flex;flex-direction:column;align-items:center;gap:4px;width:72px;color:{T["tx2"]}"><span style="width:56px;height:32px;border-radius:16px;background:{T["acc"] if active=="LSettings" else "transparent"};display:flex;align-items:center;justify-content:center;color:{T["onacc"] if active=="LSettings" else T["tx2"]}">{ic("gear",24)}</span><span style="font-size:11.5px">الإعدادات</span></a>'
    fab=f'<a href="{LK(T,"LEditor")}" aria-label="حدث جديد" style="width:56px;height:56px;border-radius:20px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;box-shadow:{T["sh"]};margin-bottom:10px">{ic("plus",26,"currentColor",2.2)}</a>'
    return f'<div style="flex:none;width:88px;box-sizing:border-box;padding:18px 0;display:flex;flex-direction:column;align-items:center;gap:12px;border-inline-end:1px solid {T["line"]};background:{T["bg"]}">{fab}{out}<div style="flex:1"></div>{gear}</div>'
def lshell(T,title,rail_html,main,w=W,h=H):
    return shell(T,title,f'<div style="flex:1;display:flex;min-height:0">{rail_html}{main}</div>',h=h,w=w)
def bar(T,title,sub,extra=''):
    return f'<div style="flex:none;padding:16px 24px 8px;display:flex;align-items:center;gap:12px"><div style="flex:1;min-width:0"><div style="font-family:\'Amiri\',serif;font-size:34px;font-weight:700;line-height:1.2;color:{T["ac"]}">{title}</div><div style="font-size:13px;color:{T["tx2"]}">{sub}</div></div>{extra}<a href="{LK(T,"LMonth")}" aria-label="اليوم" style="width:44px;height:44px;border-radius:15px;border:1.5px solid {T["ac"]};color:{T["ac"]};display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:700">{n(25)}</a></div>'
def tchip(T,t,col):
    return f'<span style="display:block;height:17px;line-height:17px;border-radius:6px;background:{col}{"33" if T["dark"] else "24"};color:{T["tx"]};font-size:10px;font-weight:600;padding:0 5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{t}</span>'
def ev_card(T,e):
    title,time,col,place=e
    return f'<div style="display:flex;align-items:center;gap:10px;padding:10px 12px;border-radius:16px;background:{T["surf"]};border:1px solid {T["line"]}"><span style="flex:none;width:5px;align-self:stretch;border-radius:3px;background:{col}"></span><span style="flex:1;min-width:0"><span style="display:block;font-size:14px;font-weight:600">{title}</span><span style="display:block;font-size:12px;color:{T["tx2"]}">{time}</span></span></div>'

# ---------------- Month (two-pane)
def lmonth(T):
    dow=['السبت','الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة']
    wk=''.join(f'<div style="flex:1;text-align:center;font-size:12px;font-weight:500;color:{T["wk"] if i in (0,6) else T["tx2"]}">{d}</div>' for i,d in enumerate(dow))
    first=dt.date(2026,11,11)
    ev={22:[('الدراسة',BL)],25:[('اجتماع الفريق',BL),('غداء مع أحمد',GR),('موعد الطبيب',OR)],20:[('تسليم',PU)],27:[('التمرين',OR)],28:[('اجتماع مشروع',BL)],12:[('عشاء',GR)],5:[('مراجعة',BL)]}
    rows=''
    off=4
    for r in range(5):
        row=''; dts=[]
        for c in range(7):
            i=r*7+c-off+1
            if i<1 or i>29: row+=f'<span style="flex:1;border-radius:14px;background:{T["surf2"]};opacity:.4"></span>'; dts.append(None); continue
            g=first+dt.timedelta(days=i-1); dts.append(g); sel=(i==25)
            numhtml=f'<span style="width:26px;height:26px;border-radius:13px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:700">{n(i)}</span>' if sel else f'<span style="height:26px;display:flex;align-items:center;font-size:15px;font-weight:600;color:{T["wk"] if c in (0,6) else T["tx"]}">{n(i)}</span>'
            es=ev.get(i,[]); chips=''.join(tchip(T,t,col) for t,col in es[:1])
            more=f'<span style="font-size:10px;color:{T["tx2"]};font-weight:600">+{n(len(es)-1)}</span>' if len(es)>1 else ''
            mark=f'<span style="position:absolute;top:5px;inset-inline-start:6px">{ic_star_f(9,T["sea"])}</span>' if i==27 else (f'<span style="position:absolute;top:8px;inset-inline-start:7px;width:5px;height:5px;border-radius:3px;background:{T["gold"]}"></span>' if i in (13,14,15) else '')
            bg=f'background:{T["acc"]};' if sel else f'background:{T["surf"]};border:1px solid {T["line"]};'
            row+=f'<a href="{LK(T,"LWeek")}" style="flex:1;min-width:0;border-radius:14px;{bg}box-sizing:border-box;padding:5px 4px;display:flex;flex-direction:column;gap:3px;position:relative;overflow:hidden"><span style="display:flex;align-items:center;justify-content:space-between;padding:0 3px">{numhtml}<span style="font-size:10px;color:{T["onacc"] if sel else T["tx2"]}">{n(g.day)}</span></span>{chips}{more}{mark}</a>'
        rows+=f'<div style="flex:1;display:flex;gap:4px;min-height:0;position:relative">{row}{row_bands(T,dts,h=16,bottom=4,fs=10)}</div>'
    grid=f'<div style="flex:1;min-width:0;display:flex;flex-direction:column;padding:0 16px 18px 12px"><div style="display:flex;padding:4px 0 6px">{wk}</div><div style="flex:1;display:flex;flex-direction:column;gap:4px;min-height:0">{rows}</div></div>'
    side=f'''<div style="flex:none;width:272px;box-sizing:border-box;margin:8px 0 18px 18px;border-radius:30px;background:{T["surf"]};border:1px solid {T["line"]};padding:18px 16px;display:flex;flex-direction:column;gap:12px;overflow:hidden">
<div><div style="font-size:13px;color:{T["tx2"]}">السبت · ٥ ديسمبر ٢٠٢٦</div><div style="font-family:'Amiri',serif;font-size:30px;font-weight:700;line-height:1.2;color:{T["ac"]}">{n(25)} جمادى الآخرة</div></div>
<div style="display:flex;flex-wrap:wrap;gap:6px">{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",ic_star_f(11,T["sea"]))}{chip(T,"الزبانا · "+n(12)+" من "+n(13),"st",ic("moon",12,T["st"],2.2))}</div>
<div style="display:flex;flex-direction:column;gap:8px">{''.join(gen_card(T,r,dt.date(2026,12,5)) for r in active(dt.date(2026,12,5)))}{''.join(ev_card(T,e) for e in TODAY_EVENTS)}</div>
<div style="flex:1"></div>
<div style="padding:12px 14px;border-radius:20px;background:{T["seac"]};color:{T["sea"]}"><div style="font-size:13px;font-weight:700">المربعانية بعد يومين</div><div style="font-size:12px">٧ ديسمبر · ٤٠ يومًا</div></div></div>'''
    main=f'<div style="flex:1;min-width:0;display:flex;flex-direction:column">{bar(T,"جمادى الآخرة ١٤٤٨","نوفمبر – ديسمبر ٢٠٢٦")}<div style="flex:1;display:flex;min-height:0">{grid}{side}</div></div>'
    return lshell(T,'الشهر · شاشة كبيرة',rail(T,'LMonth'),main)

# ---------------- Week
def lweek(T):
    HH=44; start=8; hrs=10
    days=[('السبت',25,'٥ ديسمبر',True),('الأحد',26,'٦',False),('الاثنين',27,'٧',False),('الثلاثاء',28,'٨',False),('الأربعاء',29,'٩',False),('الخميس',1,'١٠',False),('الجمعة',2,'١١',False)]
    heads=''
    for d,num,g,today in days:
        star=f'<span style="position:absolute;top:2px;inset-inline-start:6px">{ic_star_f(10,T["sea"])}</span>' if d=='الاثنين' else ''
        heads+=f'<div style="flex:1;text-align:center;position:relative;padding:4px 0">{star}<div style="font-size:11.5px;color:{T["wk"] if d in ("السبت","الجمعة") else T["tx2"]}">{d}</div><div style="display:inline-flex;width:38px;height:38px;border-radius:19px;align-items:center;justify-content:center;font-family:\'Amiri\',serif;font-size:24px;font-weight:700;{"background:"+T["ac"]+";color:"+T["onac"]+";" if today else "color:"+T["tx"]+";"}">{n(num)}</div><div style="font-size:10.5px;color:{T["tx2"]}">{g}</div></div>'
    allday=f'<div style="flex:none;display:flex;padding:0 0 6px 16px;gap:0"><span style="width:48px"></span><div style="flex:1;display:flex">{"".join(f"<div style=\"flex:1;padding:0 2px\">{x}</div>" for x in ["","","","","",tchip(T,"سفر إلى جدة",PU).replace("height:17px","height:20px").replace("line-height:17px","line-height:20px"),""])}</div></div>'
    lines=''
    for h in range(start,start+hrs+1):
        lab=n(h if h<=12 else h-12)+(' ص' if h<12 else ' م')
        lines+=f'<div style="position:absolute;top:{(h-start)*HH}px;left:0;right:0;border-top:1px solid {T["line"]}"><span style="position:absolute;top:-8px;inset-inline-start:0;width:44px;font-size:10.5px;color:{T["tx2"]};background:{T["bg"]}">{lab}</span></div>'
    cols=''
    evs={0:[(9,0,10,0,'اجتماع الفريق',BL),(12,30,13,30,'غداء',GR),(17,30,18,0,'الطبيب',OR)],1:[(10,0,11,30,'مراجعة التقرير',PU)],2:[(16,0,17,0,'التمرين',GR)],4:[(11,0,12,0,'اجتماع مشروع',BL)]}
    for ci in range(7):
        blocks=''
        for sh,sm,eh,em,t,col in evs.get(ci,[]):
            top=(sh-start+sm/60)*HH; ht=((eh*60+em)-(sh*60+sm))/60*HH
            blocks+=f'<a href="{LK(T,"LAgenda")}" style="position:absolute;top:{top+1:.0f}px;height:{ht-2:.0f}px;left:2px;right:2px;border-radius:10px;background:{col}{"33" if T["dark"] else "26"};border:1.5px solid {col}88;padding:3px 6px;box-sizing:border-box;overflow:hidden;font-size:11px;font-weight:600;color:{T["tx"]}">{t}</a>'
        bg=f'background:{T["acc"]}55;' if ci==0 else ''
        cols+=f'<div style="flex:1;position:relative;border-inline-start:1px solid {T["line"]};{bg}">{blocks}</div>'
    nowtop=(11+20/60-start)*HH
    now=f'<div style="position:absolute;top:{nowtop:.0f}px;inset-inline-start:48px;width:{(W-88-16-16-48)//7}px;height:2px;background:{T["wk"]}"></div>'
    grid=f'<div style="flex:1;margin:0 16px;position:relative;min-height:0;overflow:hidden"><div style="position:absolute;inset:8px 0 0 0">{lines}<div style="position:absolute;top:0;bottom:0;inset-inline-start:48px;inset-inline-end:0;display:flex">{cols}</div>{now}</div></div>'
    head=f'<div style="flex:none;display:flex;padding:0 16px"><span style="width:48px"></span><div style="flex:1;display:flex">{heads}</div></div>'
    seg_=f'<div style="width:220px">{seg(T,["أسبوع","يوم"],0,40)}</div>'
    main=f'<div style="flex:1;min-width:0;display:flex;flex-direction:column">{bar(T,"٢٥ جمادى الآخرة – ٢ رجب","٥ – ١١ ديسمبر ٢٠٢٦",seg_)}{head}{allday}{grid}</div>'
    return lshell(T,'الأسبوع · شاشة كبيرة',rail(T,'LWeek'),main)

# ---------------- Agenda + event
def lagenda(T):
    from gen_a import agenda_day
    li=agenda_day(T,25,'السبت','٥ ديسمبر',TODAY_EVENTS,True,'الوسم · ٥١ من ٥٢ · الزبانا')+agenda_day(T,26,'الأحد','٦ ديسمبر',[('مراجعة التقرير الشهري','١٠:٠٠ ص',PU,'')],False,'آخر أيام الوسم')+agenda_day(T,27,'الاثنين','٧ ديسمبر',[('التمرين','٦:٠٠ م',GR,'')],False,None,True)
    left=f'<div style="flex:none;width:370px;display:flex;flex-direction:column">{bar(T,"الأجندة","الأحداث القادمة")}<div style="flex:1;padding:0 12px;overflow:hidden;display:flex;flex-direction:column;gap:2px">{li}</div></div>'
    def ir(icon,t,s):
        return f'<div style="display:flex;align-items:center;gap:12px;padding:11px 16px"><span style="flex:none;width:38px;height:38px;border-radius:13px;background:{T["surf2"]};color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</span><span><span style="display:block;font-size:15px;font-weight:600">{t}</span><span style="font-size:12.5px;color:{T["tx2"]}">{s}</span></span></div>'
    sep=f'<div style="height:1px;background:{T["line"]};margin:0 16px"></div>'
    det=f'''<div style="flex:1;min-width:0;margin:8px 0 18px 18px;border-radius:32px;background:{T["surf"]};border:1px solid {T["line"]};overflow:hidden;display:flex;flex-direction:column"><div style="background:{BL}{"33" if T["dark"] else "22"};padding:18px 24px 20px"><div style="display:flex;align-items:center"><span style="flex:1;display:flex;align-items:center;gap:8px;font-size:13px;color:{T["tx2"]}"><span style="width:12px;height:12px;border-radius:6px;background:{BL}"></span>أحداث العمل</span><span style="width:44px;height:44px;display:flex;align-items:center;justify-content:center">{ic("edit",22)}</span><span style="width:44px;height:44px;display:flex;align-items:center;justify-content:center;color:{T["wk"]}">{ic("trash",22)}</span></div><div style="font-family:'Amiri',serif;font-size:42px;font-weight:700;line-height:1.25">اجتماع الفريق</div></div>
{ir(ic("clock",20),"السبت ٢٥ جمادى الآخرة ١٤٤٨","٩:٠٠ – ١٠:٠٠ ص · ٥ ديسمبر ٢٠٢٦")}{sep}{ir(ic("repeat",20),"يتكرر كل أسبوع","حتى ٣١ ديسمبر")}{sep}{ir(ic("bell",20),"قبل ١٠ دقائق","وقبل يوم واحد")}{sep}{ir(ic("pin",20),"المكتب · الطابق الثالث","الرياض")}
<div style="margin:12px 16px;padding:12px 16px;border-radius:20px;background:{T["surf2"]};font-size:14px;line-height:1.7">مراجعة خطة الربع القادم وتوزيع المهام. إحضار تقرير المبيعات.</div></div>'''
    main=f'<div style="flex:1;min-width:0;display:flex">{left}{det}</div>'
    return lshell(T,'الأجندة · شاشة كبيرة',rail(T,'LAgenda'),main)

# ---------------- Stars + details
def lstars(T):
    rows=''
    for name,rng,ln,sts,state in SEASONS_UP[:4]:
        cur=state=='cur'
        rows+=f'<a href="{LK(T,"LStars")}" style="display:flex;align-items:center;gap:12px;padding:11px 14px;border-radius:20px;background:{T["seac"] if cur else T["surf"]};border:1px solid {T["line"] if not cur else "transparent"}"><span style="flex:none;width:42px;height:42px;border-radius:14px;background:{T["surf"] if cur else T["surf2"]};display:flex;align-items:center;justify-content:center">{seg_icon(SEA_ICON[name],T["sea"] if state else T["tx2"])}</span><span style="flex:1;min-width:0"><span style="display:flex;align-items:center;gap:8px"><span style="font-size:16px;font-weight:700">{name}</span>{chip(T,"الآن","sea") if cur else (chip(T,"بعد يومين","n") if state=="next" else "")}</span><span style="display:block;font-size:12px;color:{T["tx2"]}">{rng} · {ln}</span></span></a>'
    left=f'''<div style="flex:none;width:340px;display:flex;flex-direction:column"><div style="flex:none;padding:16px 24px 8px"><div style="font-family:'Amiri',serif;font-size:34px;font-weight:700;line-height:1.2;color:{T["ac"]}">النجوم</div><div style="font-size:13px;color:{T["tx2"]}">التقويم التراثي · {n(25)} جمادى الآخرة (٦) ١٤٤٨</div></div>
<div style="flex:1;padding:4px 12px 0;display:flex;flex-direction:column;gap:10px;overflow:hidden"><div style="position:relative;border-radius:26px;background:{SKY};color:#fff;padding:16px 18px;overflow:hidden">{night_dots(9,22,310,150)}<div style="position:relative;font-size:12px;font-weight:600;color:{SEA_STAR}">الموسم الحالي · اليوم {n(51)} من {n(52)}</div><div style="position:relative;font-family:'Amiri',serif;font-size:38px;font-weight:700;line-height:1.2">الوسم</div><div style="position:relative;height:5px;border-radius:3px;background:rgba(255,255,255,.18);margin:2px 0 8px"><div style="width:98%;height:100%;border-radius:3px;background:{SEA_STAR}"></div></div><div style="position:relative;font-size:13px;font-weight:600;color:{BLU_STAR}">النوء: الزبانا · اليوم {n(12)} من {n(13)}</div></div>{seg(T,["المواسم","الأنواء"],0,40)}{rows}</div></div>'''
    hero=f'<div style="flex:none;position:relative;background:{SKY};color:#fff;padding:18px 24px 18px;overflow:hidden">{night_dots(11,26,420,120)}<div style="position:relative;display:flex;align-items:center;gap:10px"><span style="font-family:\'Amiri\',serif;font-size:46px;font-weight:700;line-height:1.2;flex:1">الزبانا</span><span style="font-size:12px;font-weight:600;padding:5px 12px;border-radius:13px;background:rgba(255,198,107,.2);color:{SEA_STAR}">نوء · الوسم</span></div><div style="position:relative;font-size:13px;color:#C9D6EA">اليوم {n(12)} من {n(13)} · ينتهي {n(6)} ديسمبر</div></div>'
    sky=f'<div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px;overflow:hidden"><div style="padding:12px 16px 8px;display:flex;align-items:center;justify-content:space-between"><span style="font-size:16px;font-weight:700">السماء</span><span style="width:170px">{seg(T,["الفجر","بعد المغرب"],0,36)}</span></div>{sky_svg(420,190)}<div style="display:flex">{"".join(f"<div style=\"flex:1\">{x}</div>" for x in [factrow(T,ic("up",18,T["st"],2.2),"يطلع في الشرق","الزبانا",T["st"]),factrow(T,ic("down",18,T["st"],2.2),"يغيب في الغرب","الثريا",T["st"])])}</div></div>'
    desc=f'<div style="border:1.5px dashed {T["hi"] if not T["dark"] else T["tx2"]};border-radius:22px;padding:12px 16px;color:{T["tx2"]};font-size:13.5px;line-height:1.7"><span style="font-size:14px;font-weight:700;color:{T["tx"]}">ما اشتهر به</span> · [وصف النوء من المصادر]</div>'
    right=f'<div style="flex:1;min-width:0;margin:8px 0 18px 18px;border-radius:32px;background:{T["bg"]};border:1px solid {T["line"]};overflow:hidden;display:flex;flex-direction:column">{hero}<div style="flex:1;padding:12px 16px 0;display:flex;flex-direction:column;gap:10px;overflow:hidden">{sky}{desc}</div></div>'
    return lshell(T,'النجوم · شاشة كبيرة',rail(T,'LStars'),f'<div style="flex:1;min-width:0;display:flex">{left}{right}</div>')

# ---------------- Year
def lyear(T):
    cards=''
    for mi,(m,d0,ln) in enumerate(HST):
        y=2026 if m>=6 else 2027
        start=dt.date(y,m,d0); off=(start.weekday()+2)%7; cur=(mi==5)
        cells=''
        for i in range(off+ln):
            if i<off: cells+='<span></span>'; continue
            d=i-off+1; c=i%7
            col=T['wk'] if c in (0,6) else (T['onacc'] if cur else T['tx'])
            g=start+dt.timedelta(days=d-1); rg=top(g); stl=''
            if rg:
                fl,tx_,_=bc(T,rg['k']); pv=top(g-dt.timedelta(days=1)); nx=top(g+dt.timedelta(days=1)); jS=(pv is rg and c>0); jE=(nx is rg and c<6); rs_=0 if jS else 8; re2=0 if jE else 8
                stl=f'background:{fl};border-radius:{re2}px {rs_}px {rs_}px {re2}px;'; col=tx_
            if cur and d==25: cells+=f'<span style="width:22px;height:22px;border-radius:11px;background:{T["ac"]};color:{T["onac"]};font-size:11.5px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(d)}</span>'
            elif mi==8 and d==1: cells+=f'<span style="width:22px;height:22px;border-radius:7px;background:{T["goldc"]};color:{T["gold"]};font-size:11.5px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(d)}</span>'
            else: cells+=f'<span style="height:22px;font-size:11.5px;font-weight:500;color:{col};{stl}display:flex;align-items:center;justify-content:center">{n(d)}</span>'
        cards+=f'<a href="{LK(T,"LMonth")}" style="display:block;background:{T["acc"] if cur else T["surf"]};border-radius:22px;padding:10px 10px 8px;border:1px solid {T["ac"] if cur else T["line"]}"><div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:4px"><span style="font-size:14px;font-weight:700;color:{T["onacc"] if cur else T["tx"]}">{HMON[mi]}</span><span style="font-size:10.5px;color:{T["onacc"] if cur else T["tx2"]}">{n(ln)}</span></div><div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:1px 0">{cells}</div></a>'
    def lg(k,t):
        fl,tx_,ac_=bc(T,k)
        return f'<span style="display:inline-flex;align-items:center;gap:6px;height:30px;padding:0 12px;border-radius:15px;background:{fl};color:{tx_};font-size:12px;font-weight:700"><span style="width:8px;height:8px;border-radius:4px;background:{ac_}"></span>{t}</span>'
    legend=f'<div style="display:flex;gap:6px">{lg("hol","العطل الرسمية")}{lg("sch","الدراسي")}{lg("exam","الاختبارات")}{lg("ram","رمضان")}</div>'
    main=f'<div style="flex:1;min-width:0;display:flex;flex-direction:column">{bar(T,"١٤٤٨ هـ","٢٠٢٦ – ٢٠٢٧ م",legend)}<div style="flex:1;padding:4px 20px 0;display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:10px;align-content:start;overflow:hidden">{cards}</div></div>'
    return lshell(T,'السنة · شاشة كبيرة',rail(T,'LYear'),main)

# ---------------- Settings
def lsettings(T):
    cats=[('التقويم','cal',0),('البلد والأسبوع','flag',0),('تقويم النجوم','star',1),('المظهر','theme',0),('التذكيرات','bell',0),('النسخ الاحتياطي','cloud',0),('حول التطبيق','info',0)]
    li=''.join(f'<div style="display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:22px;{"background:"+T["acc"]+";color:"+T["onacc"]+";" if a else "color:"+T["tx"]+";"}"><span style="width:36px;height:36px;border-radius:12px;background:{T["surf"] if a else T["surf2"]};display:flex;align-items:center;justify-content:center;color:{T["ac"] if a else T["tx2"]}">{ic(i,20)}</span><span style="flex:1;font-size:15.5px;font-weight:{700 if a else 500}">{t}</span></div>' for t,i,a in cats)
    left=f'<div style="flex:none;width:300px;display:flex;flex-direction:column"><div style="flex:none;padding:16px 24px 8px;font-family:\'Amiri\',serif;font-size:34px;font-weight:700;color:{T["ac"]}">الإعدادات</div><div style="padding:6px 12px;display:flex;flex-direction:column;gap:4px">{li}</div></div>'
    pane=sec(T,'تقويم النجوم',srow(T,ic('star',20),'المرجع','تقويم أم القرى · ٢٨ نوءًا و١٢ موسمًا',val(T,''),True)+srow(T,ic('sparkle',20),'إظهار الموسم','في الشهر والأجندة واليوم',switch(T,True))+srow(T,ic('moon',20),'إظهار النوء','يضيف نوء اليوم إلى السطر',switch(T,False))+srow(T,ic('star',20),'بطاقة دخول الموسم','تظهر في أول يوم من كل موسم',switch(T,True))+srow(T,ic('loc',20),'موقع السماء','عاصمة الدولة، أو موقعك الحالي',val(T,'موقعي')))
    prev=f'<div style="padding:14px 16px;border-radius:24px;background:{T["surf2"]}"><div style="font-size:12px;color:{T["tx2"]};margin-bottom:8px">معاينة اليوم في الأجندة</div><div style="font-size:12.5px;color:{T["sea"]};font-weight:500;margin-bottom:6px">الوسم · ٥١ من ٥٢</div><div style="padding:10px 12px;border-radius:16px;background:{T["surf"]};font-size:14px;font-weight:600">اجتماع الفريق</div></div>'
    right=f'<div style="flex:1;min-width:0;padding:56px 24px 0 24px;display:flex;flex-direction:column;gap:16px;overflow:hidden">{pane}{prev}</div>'
    return lshell(T,'الإعدادات · شاشة كبيرة',rail(T,'LSettings'),f'<div style="flex:1;min-width:0;display:flex">{left}{right}</div>')

# ---------------- Editor dialog
def leditor(T):
    def row(icon,t,s=None,tr=''):
        ss=f'<span style="display:block;font-size:12.5px;color:{T["tx2"]}">{s}</span>' if s else ''
        return f'<div style="display:flex;align-items:center;gap:12px;padding:10px 16px"><span style="flex:none;width:38px;height:38px;border-radius:13px;background:{T["surf2"]};color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</span><span style="flex:1"><span style="display:block;font-size:15px;font-weight:600">{t}</span>{ss}</span>{tr}</div>'
    colors=''.join(f'<span style="width:30px;height:30px;border-radius:15px;background:{c};{"box-shadow:0 0 0 3px "+T["surf"]+",0 0 0 5px "+c+";" if i==0 else ""}"></span>' for i,c in enumerate(EVC.values()))
    dlg=f'''<div style="position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:600px;border-radius:34px;background:{T["surf"]};box-shadow:0 24px 80px rgba(0,0,0,.35);overflow:hidden"><div style="display:flex;align-items:center;gap:8px;padding:14px 16px 0"><a href="{LK(T,"LMonth")}" aria-label="إغلاق" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center">{ic("close",24)}</a><span style="flex:1;font-size:18px;font-weight:700">حدث جديد</span><a href="{LK(T,"LMonth")}" style="height:44px;padding:0 26px;border-radius:22px;background:{T["ac"]};color:{T["onac"]};font-size:15px;font-weight:700;display:flex;align-items:center">حفظ</a></div>
<div style="padding:6px 24px 4px;font-family:'Amiri',serif;font-size:36px;font-weight:700">اجتماع الفريق<span style="display:inline-block;width:2px;height:32px;background:{T["ac"]};vertical-align:middle;margin-inline-start:2px"></span></div><div style="height:2px;background:{T["ac"]};margin:0 24px 8px;border-radius:1px"></div>
<div style="display:flex;gap:12px;padding:0 12px 12px"><div style="flex:1;border-radius:24px;border:1px solid {T["line"]};overflow:hidden">{row(ic("clock",20),"السبت ٢٥ جمادى الآخرة","٩:٠٠ – ١٠:٠٠ ص · ٥ ديسمبر")}<div style="height:1px;background:{T["line"]}"></div>{row(ic("repeat",20),"التكرار","لا يتكرر")}<div style="height:1px;background:{T["line"]}"></div>{row(ic("bell",20),"قبل ١٠ دقائق")}</div><div style="flex:1;border-radius:24px;border:1px solid {T["line"]};overflow:hidden">{row(ic("pin",20),"الموقع")}<div style="height:1px;background:{T["line"]}"></div>{row(ic("note",20),"ملاحظات")}<div style="height:1px;background:{T["line"]}"></div><div style="padding:12px 16px"><div style="font-size:12.5px;color:{T["tx2"]};margin-bottom:8px;font-weight:600">اللون</div><div style="display:flex;gap:8px">{colors}</div></div></div></div></div>'''
    behind=lmonth(T)
    # reuse month as backdrop: embed its inner by regenerating body
    body=behind.split('<div style="width:840px;height:720px',1)[1]
    return None

def leditor2(T):
    base=lmonth(T)
    i=base.index('<div style="width:840px;height:720px'); j=base.index('</div>\n</x-dc>')
    inner=base[i:j]
    # inner is the full root div content without its closing; add dim + dialog before closing
    return base[:j]+f'<div style="position:absolute;inset:0;background:{T["dim"]}"></div>'+_dlg(T)+base[j:]

def _dlg(T):
    def row(icon,t,s=None):
        ss=f'<span style="display:block;font-size:12.5px;color:{T["tx2"]}">{s}</span>' if s else ''
        return f'<div style="display:flex;align-items:center;gap:12px;padding:10px 16px"><span style="flex:none;width:38px;height:38px;border-radius:13px;background:{T["surf2"]};color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</span><span style="flex:1"><span style="display:block;font-size:15px;font-weight:600">{t}</span>{ss}</span></div>'
    colors=''.join(f'<span style="width:30px;height:30px;border-radius:15px;background:{c};{"box-shadow:0 0 0 3px "+T["surf"]+",0 0 0 5px "+c+";" if i==0 else ""}"></span>' for i,c in enumerate(EVC.values()))
    ln=f'<div style="height:1px;background:{T["line"]}"></div>'
    return f'''<div style="position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:600px;border-radius:34px;background:{T["surf"]};color:{T["tx"]};box-shadow:0 24px 80px rgba(0,0,0,.35);overflow:hidden"><div style="display:flex;align-items:center;gap:8px;padding:14px 16px 0"><a href="{LK(T,"LMonth")}" aria-label="إغلاق" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center">{ic("close",24)}</a><span style="flex:1;font-size:18px;font-weight:700">حدث جديد</span><a href="{LK(T,"LMonth")}" style="height:44px;padding:0 26px;border-radius:22px;background:{T["ac"]};color:{T["onac"]};font-size:15px;font-weight:700;display:flex;align-items:center">حفظ</a></div>
<div style="padding:6px 24px 4px;font-family:'Amiri',serif;font-size:36px;font-weight:700">اجتماع الفريق<span style="display:inline-block;width:2px;height:32px;background:{T["ac"]};vertical-align:middle;margin-inline-start:2px"></span></div><div style="height:2px;background:{T["ac"]};margin:0 24px 8px;border-radius:1px"></div>
<div style="display:flex;gap:12px;padding:0 12px 14px"><div style="flex:1;border-radius:24px;border:1px solid {T["line"]};overflow:hidden">{row(ic("clock",20),"السبت ٢٥ جمادى الآخرة","٩:٠٠ – ١٠:٠٠ ص · ٥ ديسمبر")}{ln}{row(ic("repeat",20),"التكرار","لا يتكرر")}{ln}{row(ic("bell",20),"قبل ١٠ دقائق")}</div><div style="flex:1;border-radius:24px;border:1px solid {T["line"]};overflow:hidden">{row(ic("pin",20),"الموقع")}{ln}{row(ic("note",20),"ملاحظات")}{ln}<div style="padding:12px 16px"><div style="font-size:12.5px;color:{T["tx2"]};margin-bottom:8px;font-weight:600">اللون</div><div style="display:flex;gap:8px">{colors}</div></div></div></div></div>'''

if __name__=='__main__':
    for T in (LIGHT,DARK):
        s=T['sfx']
        for nm,fn in [('LMonth',lmonth),('LWeek',lweek),('LAgenda',lagenda),('LStars',lstars),('LYear',lyear),('LSettings',lsettings),('LEditor',leditor2)]:
            save(f'{nm}{s}.dc.html',fn(T))
    print('ok')
