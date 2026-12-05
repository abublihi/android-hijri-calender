from lib import *
import datetime as dt
D=dt.date
# ---------------------------------------------------------------- general-event data (sample dates, for the mock only)
RANGES=[
 dict(k='hol',name='اليوم الوطني',short='وطني',s=D(2026,9,23),e=D(2026,9,23),src='العطل الرسمية'),
 dict(k='exam',name='اختبارات الفصل',short='اختبارات',s=D(2026,11,15),e=D(2026,11,19),src='التقويم الدراسي'),
 dict(k='sch',name='إجازة منتصف الفصل',short='منتصف الفصل',s=D(2026,12,3),e=D(2026,12,6),src='التقويم الدراسي'),
 dict(k='sch',name='إجازة الشتاء',short='إجازة الشتاء',s=D(2027,1,14),e=D(2027,1,23),src='التقويم الدراسي'),
 dict(k='hol',name='يوم التأسيس',short='التأسيس',s=D(2027,2,22),e=D(2027,2,22),src='العطل الرسمية'),
 dict(k='ram',name='شهر رمضان',short='رمضان',s=D(2027,2,7),e=D(2027,3,7),src='المناسبات'),
 dict(k='sch',name='إجازة عيد الفطر',short='إجازة العيد',s=D(2027,3,4),e=D(2027,3,13),src='التقويم الدراسي'),
 dict(k='hol',name='عيد الفطر',short='عيد الفطر',s=D(2027,3,9),e=D(2027,3,12),src='العطل الرسمية'),
 dict(k='exam',name='اختبارات الفصل الثاني',short='اختبارات',s=D(2027,4,25),e=D(2027,4,29),src='التقويم الدراسي'),
 dict(k='sch',name='إجازة عيد الأضحى',short='إجازة العيد',s=D(2027,5,12),e=D(2027,5,22),src='التقويم الدراسي'),
 dict(k='hol',name='عيد الأضحى',short='عيد الأضحى',s=D(2027,5,16),e=D(2027,5,19),src='العطل الرسمية'),
 dict(k='sch',name='إجازة الصيف',short='إجازة الصيف',s=D(2026,6,16),e=D(2026,8,22),src='التقويم الدراسي'),
]
PRI={'hol':0,'exam':1,'sch':2,'ram':3}
BANDS={'L':{'hol':('#F6E8C7','#6E4C08','#B88A1E'),'sch':('#D2EEF1','#0A5C66','#14A3B3'),'exam':('#FADCE8','#8C1F4F','#D6457F'),'ram':('#D3EEE4','#05382D','#0E7C66')},
       'D':{'hol':('#3A2E12','#F3C873','#E9B65A'),'sch':('#12383D','#7FD6E2','#3DBBCB'),'exam':('#43182C','#F59AC0','#E86FA0'),'ram':('#174D40','#C4F3E4','#5FD0B4')}}
def bc(T,k): return BANDS['D' if T['dark'] else 'L'][k]
def active(d): return sorted([r for r in RANGES if r['s']<=d<=r['e']],key=lambda r:PRI[r['k']])
def top(d):
    a=active(d); return a[0] if a else None

def row_bands(T,dates,h=15,bottom=3,fs=9.5):
    segs=''; c=0
    while c<7:
        d=dates[c]; r=top(d) if d else None
        if not r: c+=1; continue
        c1=c
        while c1+1<7 and dates[c1+1] and top(dates[c1+1]) is r: c1+=1
        starts=(dates[c]==r['s']); ends=(dates[c1]==r['e'])
        rs=h//2 if starts else 3; re_=h//2 if ends else 3
        cnt=c1-c+1
        label=r['short'] if cnt<3 else r['name']
        fill,tx,_=bc(T,r['k'])
        segs+=f'<span style="position:absolute;right:calc({c}*100%/7 + 2px);width:calc({cnt}*100%/7 - 4px);bottom:{bottom}px;height:{h}px;box-sizing:border-box;border-radius:{re_}px {rs}px {rs}px {re_}px;background:{fill};color:{tx};font-size:{fs}px;font-weight:700;display:flex;align-items:center;justify-content:center;white-space:nowrap;overflow:hidden;padding:0 3px;pointer-events:none">{label}</span>'
        c=c1+1
    return segs


def gen_card(T,r,d,note=None):
    fill,tx,acc=bc(T,r['k'])
    day=(d-r['s']).days+1; tot=(r['e']-r['s']).days+1
    prog=f'اليوم {n(day)} من {n(tot)}' if tot>1 else 'يوم واحد'
    ico={'hol':'flag','sch':'school','exam':'pen','ram':'moon'}[r['k']]
    return f'<div style="display:flex;align-items:center;gap:12px;padding:9px 12px;border-radius:18px;background:{fill};color:{tx}"><span style="flex:none;width:34px;height:34px;border-radius:12px;background:{T["surf"]};color:{acc};display:flex;align-items:center;justify-content:center">{ic(ico,18,acc,2)}</span><span style="flex:1;min-width:0"><span style="display:block;font-size:14.5px;font-weight:700;line-height:1.35">{r["name"]}</span><span style="display:block;font-size:12px;opacity:.9">{prog} · {r["src"]}</span></span></div>'

