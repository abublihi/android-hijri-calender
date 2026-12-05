from lib import *
from gen_a import TODAY_EVENTS,event_row,agenda_day,BL,OR,GR,PU,HST
from gen_b import SKY,SEA_STAR,BLU_STAR
from gen_c import srow,sec,val
import gen_d
import datetime as dt
P['layers']='M12 3l9 5-9 5-9-5zM3 12.5l9 5 9-5M3 17l9 5 9-5'
from bands import *
D=dt.date
def month_grid(T,first,off,ndays,sel,dots,star_day=None,white=(),ch=68,link_to='Day',titles=None):
    rows=''; nr=(off+ndays+6)//7
    for r in range(nr):
        row=''; dates=[]
        for c in range(7):
            i=r*7+c-off+1
            if i<1 or i>ndays: row+='<div style="flex:1"></div>'; dates.append(None); continue
            g=first+dt.timedelta(days=i-1); dates.append(g)
            weekend=(c==0 or c==6); sl=(i==sel)
            tr=top(g)
            numc=T['wk'] if weekend else T['tx']
            if tr and tr['k']=='hol': numc=bc(T,'hol')[1] if not T['dark'] else bc(T,'hol')[1]
            numhtml=(f'<span style="width:30px;height:30px;border-radius:15px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:16px;font-weight:700">{n(i)}</span>' if sl and False else f'<span style="height:30px;display:flex;align-items:center;font-size:16.5px;font-weight:600;color:{numc}">{n(i)}</span>')
            if g==D(2026,12,5): numhtml=f'<span style="width:30px;height:30px;border-radius:15px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:16px;font-weight:700">{n(i)}</span>'
            bg=f'background:{T["acc"]};' if sl else ''
            dd=''.join(f'<span style="width:5px;height:5px;border-radius:3px;background:{col}"></span>' for col in dots.get(i,[])[:3])
            pill=''
            if titles and not tr and titles.get(i):
                tt,tc=titles[i][0]; extra=f' +{n(len(titles[i])-1)}' if len(titles[i])>1 else ''
                dd=''; pill=f'<span style="position:absolute;left:3px;right:3px;bottom:3px;height:15px;box-sizing:border-box;border-radius:8px;background:{tc}{"40" if T["dark"] else "26"};color:{T["tx"]};font-size:9.5px;font-weight:600;padding:0 5px;display:flex;align-items:center;white-space:nowrap;overflow:hidden">{tt}{extra}</span>'
            mark=''
            if star_day==i: mark=f'<span style="position:absolute;top:5px;inset-inline-start:6px">{ic_star_f(8,T["sea"])}</span>'
            elif i in white: mark=f'<span style="position:absolute;top:6px;inset-inline-start:7px;width:5px;height:5px;border-radius:3px;background:{T["gold"]}"></span>'
            row+=f'<a href="{link(T,link_to)}" style="flex:1;height:{ch}px;border-radius:16px;{bg}display:flex;flex-direction:column;align-items:center;padding-top:4px;box-sizing:border-box;position:relative">{mark}{numhtml}<span style="display:flex;align-items:center;justify-content:center;gap:4px;height:12px"><span style="font-size:10px;line-height:1.2;color:{T["onacc"] if sl else T["tx2"]}">{n(g.day)}</span>{dd}</span>{pill}</a>'
        rows+=f'<div style="position:relative;display:flex;gap:2px;margin-bottom:2px">{row}{row_bands(T,dates)}</div>'
    return rows

MNUM=lambda mi: ''

def appbar_l(T,title,sub,layers=True,size=30):
    acts=f'<a href="{link(T,"Layers")}" aria-label="الطبقات" style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};color:{T["tx"]};display:flex;align-items:center;justify-content:center">{ic("layers",22)}</a>' if layers else ''
    acts+=f'<a href="{link(T,"Month")}" aria-label="اليوم" style="width:44px;height:44px;border-radius:15px;border:1.5px solid {T["ac"]};color:{T["ac"]};display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:700">{n(25)}</a>'
    acts+=f'<a href="{link(T,"Settings")}" aria-label="الإعدادات" style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};color:{T["tx"]};display:flex;align-items:center;justify-content:center">{ic("gear",22)}</a>'
    return f'<div style="flex:none;padding:16px 16px 6px 16px;display:flex;align-items:center;gap:8px"><div style="flex:1;min-width:0"><div style="font-family:\'Amiri\',serif;font-size:{size}px;font-weight:700;line-height:1.25;color:{T["ac"]};white-space:nowrap">{title}</div><div style="font-size:12.5px;color:{T["tx2"]}">{sub}</div></div><div style="display:flex;gap:6px">{acts}</div></div>'

def month_page(T,title,sub,first,off,ndays,sel,dots,sel_date,sel_title,sel_greg,star_day,white,chips,gens,events,nav='month',name='الشهر',titles=None,extra=''):
    wk=''.join(f'<div style="flex:1;text-align:center;font-size:11.5px;font-weight:500;color:{T["wk"] if i in (0,6) else T["tx2"]}">{d}</div>' for i,d in enumerate(DOW))
    grid=month_grid(T,first,off,ndays,sel,dots,star_day,white,titles=titles)
    sheet=f'''<div style="flex:1;margin-top:4px;background:{T["surf"]};border-radius:30px 30px 0 0;border-top:1px solid {T["line"]};padding:8px 16px 0;overflow:hidden;box-shadow:0 -6px 24px rgba(0,0,0,.05)"><div style="width:36px;height:4px;border-radius:2px;background:{T["hi"]};margin:0 auto 8px"></div>
<div style="display:flex;align-items:baseline;justify-content:space-between"><div style="font-size:18px;font-weight:700">{sel_title}</div><div style="font-size:12.5px;color:{T["tx2"]}">{sel_greg}</div></div>
<div style="display:flex;gap:6px;margin:6px 0 8px">{chips}</div>
<div style="display:flex;flex-direction:column;gap:6px">{''.join(gen_card(T,r,sel_date) for r in gens)}{extra}{''.join(event_row(T,e,True) for e in events)}</div></div>'''
    body=appbar_l(T,title,sub)+f'<div style="flex:none;display:flex;padding:4px 12px 4px">{wk}</div><div style="flex:none;padding:0 12px">{grid}</div>{sheet}'+navbar(T,nav)
    return shell(T,name,body)

def month(T):
    first=D(2026,11,11)
    dots={22:[BL],25:[BL,GR,OR],20:[PU],27:[OR],28:[BL],12:[GR],5:[BL],26:[PU]}
    chips=chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",ic_star_f(11,T["sea"]))+chip(T,"الزبانا · "+n(12)+" من "+n(13),"st",ic("moon",12,T["st"],2.2))
    gens=active(D(2026,12,5))
    return month_page(T,'جمادى الآخرة ١٤٤٨','نوفمبر – ديسمبر ٢٠٢٦',first,4,29,25,dots,D(2026,12,5),'السبت '+n(25)+' جمادى الآخرة','٥ ديسمبر ٢٠٢٦',27,(13,14,15),chips,gens,TODAY_EVENTS[:1],titles={22:[('الدراسة',BL)],27:[('التمرين',OR)],28:[('اجتماع مشروع',BL)],12:[('عشاء',GR)],5:[('مراجعة',BL)],20:[('تسليم',PU)]})

def month_sel(T):
    first=D(2026,11,11)
    dots={25:[BL,GR,OR],26:[PU]}
    titles={22:[('الدراسة',BL)],27:[('التمرين',OR)],28:[('اجتماع مشروع',BL)],12:[('عشاء',GR)],5:[('مراجعة',BL)],20:[('تسليم',PU)]}
    chips=chip(T,"المربعانية · "+n(1)+" من "+n(39),"sea",ic_star_f(11,T["sea"]))+chip(T,"الإكليل · "+n(1)+" من "+n(13),"st",ic("moon",12,T["st"],2.2))
    extra=f'<div style="display:flex;align-items:center;gap:12px;padding:9px 12px;border-radius:18px;background:{T["seac"]};color:{T["sea"]}"><span style="flex:none;width:34px;height:34px;border-radius:12px;background:{T["surf"]};display:flex;align-items:center;justify-content:center">{ic("star",18,T["sea"],1.8)}</span><span style="flex:1"><span style="display:block;font-size:14.5px;font-weight:700">دخول المربعانية</span><span style="font-size:12px">٣٩ يومًا · أبرد أيام الشتاء</span></span></div>'
    return month_page(T,'جمادى الآخرة ١٤٤٨','نوفمبر – ديسمبر ٢٠٢٦',first,4,29,27,dots,D(2026,12,7),'الاثنين '+n(27)+' جمادى الآخرة','٧ ديسمبر ٢٠٢٦ · بعد يومين',27,(13,14,15),chips,[],[('التمرين','٦:٠٠ م',GR,'')],name='الشهر · يوم آخر محدد',titles=titles,extra=extra)

def month_eid(T):
    first=D(2027,3,9)
    dots={3:[GR],10:[BL],12:[PU],16:[OR]}
    chips=chip(T,"عيد الفطر · اليوم "+n(2)+" من "+n(4),"gold",ic("flag",12,T["gold"],2.2))
    gens=active(D(2027,3,10))
    return month_page(T,'شوال ١٤٤٨','مارس – أبريل ٢٠٢٧',first,3,29,2,dots,D(2027,3,10),'الأربعاء '+n(2)+' شوال','١٠ مارس ٢٠٢٧',None,(13,14,15),chips,gens,[('زيارة العائلة','٧:٠٠ م',GR,'')],name='الشهر · العيد',titles={3:[('عشاء',GR)],16:[('اجتماع',OR)]})

def month_clean(T):
    first=D(2026,10,12)
    dots={}
    titles={3:[('اجتماع',BL)],7:[('غداء',GR),('مراجعة',PU)],10:[('الطبيب',OR)],14:[('اجتماع الفريق',BL)],17:[('تمرين',GR)],21:[('عشاء',OR)],24:[('تسليم',PU)],28:[('سفر',BL)]}
    chips=chip(T,'الوسم · '+n(10)+' من '+n(52),'sea',ic_star_f(11,T['sea']))+chip(T,'العواء · '+n(10)+' من '+n(13),'st',ic('moon',12,T['st'],2.2))
    return month_page(T,'جمادى الأولى ١٤٤٨','أكتوبر – نوفمبر ٢٠٢٦',first,2,30,14,dots,D(2026,10,25),'الأحد '+n(14)+' جمادى الأولى','٢٥ أكتوبر ٢٠٢٦',None,(13,14,15),chips,[],[('اجتماع الفريق','٩:٠٠ – ١٠:٠٠ ص',BL,'')],name='الشهر · بدون أحداث عامة',titles=titles)

# ---------------------------------------------------------------- YEAR
def year(T):
    cards=''
    for mi,(m,d0,ln) in enumerate(HST):
        y=2026 if m>=6 else 2027
        start=D(y,m,d0); off=(start.weekday()+2)%7; cur=(mi==5)
        hdr=f'<div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:5px"><span style="font-size:13px;font-weight:700;color:{T["onacc"] if cur else T["tx"]}">{HMON[mi]}<span style="font-size:10px;font-weight:500">{MNUM(mi)}</span></span><span style="font-size:9px;color:{T["onacc"] if cur else T["tx2"]}">{n(ln)}</span></div>'
        cells=''
        for i in range(off+ln):
            if i<off: cells+='<span></span>'; continue
            d=i-off+1; c=i%7; g=start+dt.timedelta(days=d-1)
            r=top(g); col=T['wk'] if c in (0,6) else (T['onacc'] if cur else T['tx'])
            st=''; 
            if r:
                fill,tx,_=bc(T,r['k'])
                prev=top(g-dt.timedelta(days=1)); nxt=top(g+dt.timedelta(days=1))
                joinS=(prev is r and c>0); joinE=(nxt is r and c<6)
                rs=0 if joinS else 6; re_=0 if joinE else 6
                st=f'background:{fill};border-radius:{re_}px {rs}px {rs}px {re_}px;'; col=tx
            if cur and g==D(2026,12,5): cells+=f'<span style="height:15px;width:15px;margin:0 auto;border-radius:8px;background:{T["ac"]};color:{T["onac"]};font-size:9px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(d)}</span>'
            else: cells+=f'<span style="height:15px;font-size:9.5px;font-weight:{700 if r and r["k"]=="hol" else 500};color:{col};{st}display:flex;align-items:center;justify-content:center">{n(d)}</span>'
        cards+=f'<a href="{link(T,"Month")}" style="display:block;background:{T["acc"] if cur else T["surf"]};border-radius:20px;padding:10px 7px 8px;border:1px solid {T["ac"] if cur else T["line"]}">{hdr}<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:1px 0">{cells}</div></a>'
    def lg(k,t):
        fill,tx,acc=bc(T,k)
        return f'<span style="flex:none;display:inline-flex;align-items:center;gap:6px;height:30px;padding:0 12px;border-radius:15px;background:{fill};color:{tx};font-size:12px;font-weight:700"><span style="width:8px;height:8px;border-radius:4px;background:{acc}"></span>{t}</span>'
    legend=f'<div style="flex:none;display:flex;gap:6px;padding:2px 14px 8px;overflow:hidden">{lg("hol","العطل الرسمية")}{lg("sch","الدراسي")}{lg("exam","الاختبارات")}{lg("ram","رمضان")}</div>'
    body=appbar_l(T,'١٤٤٨ هـ','٢٠٢٦ – ٢٠٢٧ م')+legend+f'<div style="flex:1;padding:0 14px 0;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;align-content:start;overflow:hidden">{cards}</div>'+navbar(T,'year',fab=False)
    return shell(T,'السنة',body)

# ---------------------------------------------------------------- DAY / AGENDA tweaks
def day(T):
    import gen_a
    html=gen_a.day(T)
    r=top(D(2026,12,5)); fill,tx,acc=bc(T,r['k'])
    banner=f'<div style="margin:0 20px 6px;display:flex;align-items:center;gap:10px;padding:8px 14px;border-radius:18px;background:{fill};color:{tx};font-size:13.5px;font-weight:700">{ic("school",18,acc,2)}<span style="flex:1">{r["name"]}</span><span style="font-size:12px;font-weight:500">اليوم {n(3)} من {n(4)}</span></div>'
    marker='<div style="flex:1;margin:0 14px;position:relative;overflow:hidden">'
    return html.replace(marker,banner+marker,1)

def agenda(T):
    import gen_a
    html=gen_a.agenda(T)
    r=top(D(2026,12,5)); fill,tx,acc=bc(T,r['k'])
    banner=f'<div style="margin:0 12px 6px;display:flex;align-items:center;gap:10px;padding:10px 14px;border-radius:20px;background:{fill};color:{tx}">{ic("school",20,acc,2)}<span style="flex:1"><span style="display:block;font-size:14px;font-weight:700">{r["name"]}</span><span style="font-size:12px">٣ – ٦ ديسمبر · تنتهي بعد يوم</span></span></div>'
    marker='<div style="flex:1;padding:4px 10px 0;overflow:hidden;display:flex;flex-direction:column;gap:2px">'
    return html.replace(marker,banner+marker,1)

# ---------------------------------------------------------------- LAYERS sheet
def layers(T):
    import gen_a
    def prev(k,kind):
        fill,tx,acc=bc(T,k) if k else (None,None,None)
        if kind=='band': return f'<span style="width:44px;height:16px;border-radius:8px;background:{fill};color:{tx};font-size:8.5px;font-weight:700;display:flex;align-items:center;justify-content:center">{{}}</span>'
        return ''
    def row(color_html,title,sub,on=True,first=False):
        b='' if first else f'<div style="height:1px;background:{T["line"]};margin:0 16px"></div>'
        return f'{b}<div style="display:flex;align-items:center;gap:14px;padding:11px 16px"><span style="flex:none;width:56px;display:flex;justify-content:center">{color_html}</span><span style="flex:1"><span style="display:block;font-size:15.5px;font-weight:600">{title}</span><span style="font-size:12px;color:{T["tx2"]}">{sub}</span></span>{switch(T,on)}</div>'
    def band(k,t):
        fill,tx,_=bc(T,k); return f'<span style="width:52px;height:18px;border-radius:9px;background:{fill};color:{tx};font-size:9px;font-weight:700;display:flex;align-items:center;justify-content:center">{t}</span>'
    dot=lambda c: f'<span style="width:12px;height:12px;border-radius:6px;background:{c}"></span>'
    g1=row(band('hol','العيد'),'العطل الرسمية','السعودية · أعياد ومناسبات وطنية',True,True)+row(band('sch','إجازة'),'التقويم الدراسي','إجازات العام الدراسي',True)+row(band('exam','اختبارات'),'فترات الاختبارات','ضمن التقويم الدراسي',True)+row(band('ram','رمضان'),'رمضان والمناسبات','وأيام البيض ودخول الأشهر',True)
    g2=row(f'<span style="display:flex;gap:3px">{dot(T["sea"])}</span>','الموسم','نقطة نجمية في بدايات المواسم',True,True)+row(dot(T['st']),'النوء','سطر النوء تحت اليوم',False)
    g3=row(f'<span style="display:flex;gap:3px">{dot(BL)}{dot(GR)}{dot(OR)}</span>','أحداثي','نقاط ملونة حسب لون الحدث',True,True)
    def s(label,rows): return f'<div><div style="font-size:12.5px;font-weight:700;color:{T["ac"]};padding:0 6px 6px">{label}</div><div style="background:{T["surf2"]};border-radius:24px;overflow:hidden">{rows}</div></div>'
    behind=month(T)
    j=behind.index('</div>\n</x-dc>')
    sheet=f'<div style="position:absolute;inset:0;background:{T["dim"]}"></div><div style="position:absolute;left:0;right:0;bottom:0;background:{T["surf"]};color:{T["tx"]};border-radius:32px 32px 0 0;padding:10px 16px 22px;box-shadow:0 -10px 40px rgba(0,0,0,.25);display:flex;flex-direction:column;gap:12px"><div style="width:36px;height:4px;border-radius:2px;background:{T["hi"]};margin:0 auto 2px"></div><div style="display:flex;align-items:baseline;justify-content:space-between"><span style="font-family:\'Amiri\',serif;font-size:30px;font-weight:700;color:{T["ac"]}">طبقات التقويم</span><span style="font-size:12px;color:{T["tx2"]}">تنطبق على الشهر والسنة</span></div>{s("عامة",g1)}{s("النجوم",g2)}{s("شخصية",g3)}<a href="{link(T,"Month")}" style="height:48px;border-radius:24px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:700">تم</a></div>'
    return behind[:j]+sheet+behind[j:]

if __name__=='__main__':
    for T in (LIGHT,DARK):
        s=T['sfx']
        save(f'Month{s}.dc.html',month(T)); save(f'MonthEid{s}.dc.html',month_eid(T)); save(f'MonthClean{s}.dc.html',month_clean(T)); save(f'MonthSel{s}.dc.html',month_sel(T)); save(f'Year{s}.dc.html',year(T))
        save(f'Day{s}.dc.html',day(T)); save(f'Agenda{s}.dc.html',agenda(T)); save(f'Layers{s}.dc.html',layers(T))
    print('ok')
