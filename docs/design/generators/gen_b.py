from lib import *
from gen_a import TODAY_EVENTS,event_row,BL,OR,GR,PU
import datetime as dt
SKY='linear-gradient(165deg,#0B1733 0%,#143055 58%,#1D5565 100%)'
SEA_STAR='#FFC66B'; BLU_STAR='#9CC8F5'

def stars_hero(T):
    return f'''<div style="position:relative;border-radius:30px;background:{SKY};color:#fff;overflow:hidden;padding:20px 20px 0">
{night_dots(7,34,350,230)}
<a href="{link(T,"Season")}" style="display:block;position:relative">
<div style="display:flex;justify-content:space-between;align-items:center;font-size:12.5px;font-weight:600;color:{SEA_STAR}"><span style="display:flex;align-items:center;gap:6px">{ic_star_f(14,SEA_STAR)}الموسم الحالي</span><span style="color:#C9D6EA;font-weight:500">اليوم {n(51)} من {n(52)}</span></div>
<div style="font-family:'Amiri',serif;font-size:46px;font-weight:700;line-height:1.2;margin-top:2px">الوسم</div>
<div style="height:6px;border-radius:3px;background:rgba(255,255,255,.18);margin-top:2px"><div style="width:98%;height:100%;border-radius:3px;background:{SEA_STAR}"></div></div>
<div style="font-size:13px;color:#C9D6EA;margin-top:8px">المربعانية بعد يومين · ٧ ديسمبر</div></a>
<a href="{link(T,"Nawh")}" style="display:block;position:relative;margin:16px -20px 0;padding:14px 20px 16px;background:rgba(255,255,255,.08);border-top:1px solid rgba(255,255,255,.14)">
<div style="display:flex;justify-content:space-between;align-items:center;font-size:12.5px;font-weight:600;color:{BLU_STAR}"><span style="display:flex;align-items:center;gap:6px">{ic("moon",14,BLU_STAR,2.2)}النوء</span><span style="color:#C9D6EA;font-weight:500">اليوم {n(12)} من {n(13)}</span></div>
<div style="display:flex;align-items:baseline;justify-content:space-between"><span style="font-family:'Amiri',serif;font-size:30px;font-weight:700">الزبانا</span><span style="display:flex;gap:14px;font-size:12.5px;color:#DCE6F5"><span style="display:flex;align-items:center;gap:4px">{ic("up",13,BLU_STAR,2.4)}الزبانا</span><span style="display:flex;align-items:center;gap:4px">{ic("down",13,BLU_STAR,2.4)}الثريا</span></span></div></a></div>'''

SEASONS_UP=[('الوسم','١٦ أكتوبر – ٦ ديسمبر','٥٢ يومًا','العواء · السماك · الغفر · الزبانا','cur'),
 ('المربعانية','٧ ديسمبر – ١٤ يناير','٣٩ يومًا','الإكليل · القلب · الشولة','next'),
 ('الشبط','١٥ يناير – ٩ فبراير','٢٦ يومًا','النعائم · البلدة',''),
 ('العقارب','١٠ فبراير – ٢٠ مارس','٣٩ يومًا','سعد الذابح · سعد بلع · سعد السعود',''),
 ('الحميمين','٢١ مارس – ١٥ أبريل','٢٦ يومًا','سعد الأخبية · المقدم','')]
SEA_ICON={'الوسم':'M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z','المربعانية':'M12 2v20M4.2 7l15.6 10M4.2 17L19.8 7','الشبط':'M10 14.5V5a2 2 0 0 1 4 0v9.5a4 4 0 1 1-4 0z','العقارب':'M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 9.5 4.3 4.3 0 0 1 17.5 18z','الحميمين':'M4 18h16M7 18a5 5 0 0 1 10 0M12 7v3M5 11l2 2M19 11l-2 2'}
def seg_icon(path,color,size=22):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="{path}"/></svg>'

def stars(T):
    rows=''
    for name,rng,ln,sts,state in SEASONS_UP:
        ic_=seg_icon(SEA_ICON[name],T['sea'] if state else T['tx2'])
        if state=='cur': badge=chip(T,'الآن','sea')
        elif state=='next': badge=chip(T,'بعد يومين','n')
        else: badge=''
        bg=T['seac'] if state=='cur' else T['surf']
        rows+=f'''<a href="{link(T,"Season")}" style="display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:22px;background:{bg};border:1px solid {T["line"] if state!="cur" else "transparent"}"><span style="flex:none;width:44px;height:44px;border-radius:15px;background:{T["surf"] if state=="cur" else T["surf2"]};display:flex;align-items:center;justify-content:center">{ic_}</span><span style="flex:1;min-width:0"><span style="display:flex;align-items:center;gap:8px"><span style="font-size:17px;font-weight:700">{name}</span>{badge}</span><span style="display:block;font-size:12.5px;color:{T["tx2"]};line-height:1.5">{rng} · {ln}</span><span style="display:block;font-size:12px;color:{T["tx2"]};line-height:1.5">{sts}</span></span></a>'''
    past=f'<div style="display:flex;align-items:center;justify-content:space-between;padding:12px 16px;border-radius:20px;background:{T["surf2"]};color:{T["tx2"]};font-size:14px;font-weight:600">ما مضى هذا العام · ٦ مواسم{ic("chevd",18)}</div>'
    body=f'''<div style="flex:none;padding:18px 20px 6px;display:flex;align-items:center"><div style="flex:1"><div style="font-family:'Amiri',serif;font-size:32px;font-weight:700;line-height:1.25;color:{T["ac"]}">النجوم</div><div style="font-size:13px;color:{T["tx2"]}">التقويم التراثي · {n(25)} جمادى الآخرة (٦) ١٤٤٨</div></div><a href="{link(T,"Settings2")}" aria-label="الإعدادات" style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("gear",22)}</a></div>
<div style="flex:1;padding:6px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden">{stars_hero(T)}
<div style="display:flex;flex-direction:column;gap:8px">{seg(T,["المواسم","الأنواء"],0)}</div>
<div style="display:flex;flex-direction:column;gap:8px">{rows}{past}</div></div>'''+navbar(T,'stars',fab=False)
    return shell(T,'النجوم · المواسم',body,h=844)

NAWH_LIST=[('الزبانا','٢٤ نوفمبر – ٦ ديسمبر','الآن · اليوم ١٢ من ١٣','cur',14),('الإكليل','٧ – ١٩ ديسمبر','بعد يومين','next',15),('القلب','٢٠ ديسمبر – ١ يناير','',' ',16),('الشولة','٢ – ١٤ يناير','','',17),('النعائم','١٥ – ٢٧ يناير','','',18),('البلدة','٢٨ يناير – ٩ فبراير','','',19),('سعد الذابح','١٠ – ٢٢ فبراير','','',20),('سعد بلع','٢٣ فبراير – ٧ مارس','','',21)]
def starslist(T):
    rows=''
    for name,rng,st,state,num in NAWH_LIST:
        cur=state=='cur'
        bg=T['stc'] if cur else T['surf']
        numc=T['st'] if cur else T['tx2']
        badge=''
        if st: badge=f'<span style="font-size:12px;font-weight:600;color:{T["st"] if cur else T["tx2"]}">{st}</span>'
        extra=''
        if cur: extra=f'<span style="display:block;height:5px;border-radius:3px;background:{T["surf"]};margin-top:8px;overflow:hidden"><span style="display:block;width:92%;height:100%;background:{T["st"]}"></span></span>'
        rows+=f'''<a href="{link(T,"Nawh")}" style="display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:20px;background:{bg};border:1px solid {T["line"] if not cur else "transparent"}"><span style="flex:none;width:40px;height:40px;border-radius:20px;background:{T["surf"] if cur else T["surf2"]};color:{numc};font-size:15px;font-weight:700;display:flex;align-items:center;justify-content:center">{n(num)}</span><span style="flex:1;min-width:0"><span style="display:flex;justify-content:space-between;align-items:baseline"><span style="font-size:17px;font-weight:700">{name}</span>{badge}</span><span style="display:block;font-size:12.5px;color:{T["tx2"]}">{rng}</span>{extra}</span></a>'''
    body=f'''<div style="flex:none;padding:18px 20px 6px;display:flex;align-items:center"><div style="flex:1"><div style="font-family:'Amiri',serif;font-size:32px;font-weight:700;line-height:1.25;color:{T["ac"]}">النجوم</div><div style="font-size:13px;color:{T["tx2"]}">٢٨ نوءًا · المرجع: أم القرى</div></div><a href="{link(T,"Settings2")}" aria-label="الإعدادات" style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("gear",22)}</a></div>
<div style="flex:1;padding:6px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden">{seg(T,["المواسم","الأنواء"],1)}<div style="display:flex;flex-direction:column;gap:8px">{rows}</div></div>'''+navbar(T,'stars',fab=False)
    return shell(T,'النجوم · الأنواء',body)

# ---------- sky drawing
def sky_svg(w=358,h=200):
    s=f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" aria-label="رسم الأفق وقت الفجر: الزبانا في الشرق والثريا في الغرب" style="display:block"><defs><linearGradient id="sk" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0A1430"/><stop offset=".62" stop-color="#1B3B66"/><stop offset=".9" stop-color="#6C7FA6"/><stop offset="1" stop-color="#C98E73"/></linearGradient></defs><rect width="{w}" height="{h}" fill="url(#sk)"/>'
    import random
    r=random.Random(3)
    for _ in range(60):
        s+=f'<circle cx="{r.random()*w:.0f}" cy="{r.random()*(h-70):.0f}" r="{r.choice([.6,.8,1.1])}" fill="#fff" opacity="{r.choice([.3,.5,.8])}"/>'
    # horizon ground
    s+=f'<path d="M0 {h-34} Q40 {h-44} 80 {h-36} T170 {h-38} T260 {h-34} T{w} {h-40} V{h} H0z" fill="#0B1118"/>'
    # stars: east (left) Zubana, west (right) Thurayya
    s+=f'<g fill="#FFE9B8"><circle cx="70" cy="{h-78}" r="4.5"/><circle cx="70" cy="{h-78}" r="9" opacity=".18"/></g>'
    s+=f'<g fill="#CFE4FF"><circle cx="286" cy="{h-74}" r="2"/><circle cx="294" cy="{h-80}" r="1.8"/><circle cx="281" cy="{h-85}" r="1.7"/><circle cx="292" cy="{h-90}" r="1.9"/><circle cx="300" cy="{h-72}" r="1.5"/></g>'
    s+=f'<g font-family="IBM Plex Sans Arabic,sans-serif" font-size="12" font-weight="600" fill="#fff"><text x="70" y="{h-96}" text-anchor="middle">الزبانا</text><text x="290" y="{h-102}" text-anchor="middle">الثريا</text></g>'
    s+=f'<g font-family="IBM Plex Sans Arabic,sans-serif" font-size="11" fill="#D6DEEC" opacity=".9"><text x="14" y="{h-10}">شرق</text><text x="{w/2}" y="{h-10}" text-anchor="middle">جنوب</text><text x="{w-14}" y="{h-10}" text-anchor="end">غرب</text></g>'
    return s+'</svg>'

def factrow(T,icon,label,val,color=None):
    return f'<div style="display:flex;align-items:center;gap:12px;padding:12px 16px"><span style="flex:none;width:36px;height:36px;border-radius:12px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{icon}</span><span style="flex:1;font-size:14px;color:{T["tx2"]}">{label}</span><span style="font-size:15px;font-weight:600;color:{color or T["tx"]}">{val}</span></div>'

def nawh(T):
    hero=f'''<div style="flex:none;position:relative;background:{SKY};color:#fff;padding:14px 20px 18px;border-radius:0 0 34px 34px;overflow:hidden">{night_dots(11,26,390,150)}
<div style="position:relative;display:flex;align-items:center"><a href="{link(T,"Stars")}" aria-label="رجوع" style="width:44px;height:44px;margin-inline-start:-10px;display:flex;align-items:center;justify-content:center">{ic("back",24,"#fff")}</a><div style="flex:1"></div>{chip(T,"نوء · الوسم","sea") .replace(T["seac"],"rgba(255,198,107,.2)").replace(T["sea"],SEA_STAR)}</div>
<div style="position:relative;font-family:'Amiri',serif;font-size:52px;font-weight:700;line-height:1.2;margin-top:4px">الزبانا</div>
<div style="position:relative;font-size:14px;color:#C9D6EA">اليوم {n(12)} من {n(13)} · ينتهي {n(6)} ديسمبر</div>
<div style="position:relative;height:6px;border-radius:3px;background:rgba(255,255,255,.18);margin-top:12px"><div style="width:92%;height:100%;border-radius:3px;background:{BLU_STAR}"></div></div></div>'''
    sky=f'''<div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px;overflow:hidden"><div style="padding:14px 16px 10px;display:flex;align-items:center;justify-content:space-between"><span style="font-size:16px;font-weight:700">السماء</span>{seg(T,["الفجر","بعد المغرب"],0,36).replace("display:flex;padding:4px","display:flex;width:170px;padding:3px")}</div>{sky_svg()}
<div style="border-top:1px solid {T["line"]}">{factrow(T,ic("up",18,T["st"],2.2),"يطلع في الشرق","الزبانا",T["st"])}<div style="height:1px;background:{T["line"]};margin:0 16px"></div>{factrow(T,ic("down",18,T["st"],2.2),"يغيب في الغرب","الثريا",T["st"])}</div>
<div style="padding:0 16px 14px;font-size:12px;color:{T["tx2"]};display:flex;align-items:center;gap:6px">{ic("loc",14,T["tx2"],1.8)}حسابًا للرياض · الفجر ٥:٠٣ ص</div></div>'''
    facts=f'''<div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px">{factrow(T,ic("cal",18,T["tx2"]),"المدة","٢٤ نوفمبر – ٦ ديسمبر")}<div style="height:1px;background:{T["line"]};margin:0 16px"></div>{factrow(T,ic("sun",18,T["tx2"]),"الشمس في","القوس · ٣")}</div>'''
    desc=f'''<div style="border:1.5px dashed {T["hi"] if not T["dark"] else T["tx2"]};border-radius:26px;padding:16px;color:{T["tx2"]};font-size:14px;line-height:1.7"><div style="font-size:15px;font-weight:700;color:{T["tx"]};margin-bottom:4px">ما اشتهر به</div>[وصف النوء من المصادر: الطقس، الرياح، الأمطار، ما يُزرع فيه]</div>'''
    nb=f'''<div style="display:flex;gap:8px"><a href="{link(T,"Nawh")}" style="flex:1;border-radius:20px;background:{T["surf2"]};padding:10px 14px;display:flex;align-items:center;gap:8px"><span style="color:{T["tx2"]}">{ic("chevr",18)}</span><span><span style="display:block;font-size:11.5px;color:{T["tx2"]}">السابق</span><span style="font-size:15px;font-weight:700">الغفر</span></span></a><a href="{link(T,"Nawh")}" style="flex:1;border-radius:20px;background:{T["surf2"]};padding:10px 14px;display:flex;align-items:center;gap:8px;justify-content:flex-end"><span style="text-align:end"><span style="display:block;font-size:11.5px;color:{T["tx2"]}">التالي</span><span style="font-size:15px;font-weight:700">الإكليل</span></span><span style="color:{T["tx2"]}">{ic("chevl",18)}</span></a></div>'''
    body=hero+f'<div style="flex:1;padding:14px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden">{sky}{facts}{desc}{nb}</div>'
    return shell(T,'تفاصيل النوء',body,h=1180)

def season(T):
    ring=f'''<svg width="132" height="132" viewBox="0 0 132 132" role="img" aria-label="٥١ يومًا من ٥٢" style="flex:none"><circle cx="66" cy="66" r="56" fill="none" stroke="{T["hi"]}" stroke-width="12"/><circle cx="66" cy="66" r="56" fill="none" stroke="{T["sea"]}" stroke-width="12" stroke-linecap="round" stroke-dasharray="{2*3.14159*56*51/52:.1f} 400" transform="rotate(-90 66 66)"/><text x="66" y="68" text-anchor="middle" font-family="Amiri,serif" font-size="38" font-weight="700" fill="{T["tx"]}">{n(51)}</text><text x="66" y="90" text-anchor="middle" font-family="IBM Plex Sans Arabic,sans-serif" font-size="12" fill="{T["tx2"]}">من {n(52)} يومًا</text></svg>'''
    hero=f'''<div style="flex:none;padding:14px 20px 18px;background:{T["seac"]};border-radius:0 0 34px 34px"><div style="display:flex;align-items:center"><a href="{link(T,"Stars")}" aria-label="رجوع" style="width:44px;height:44px;margin-inline-start:-10px;display:flex;align-items:center;justify-content:center;color:{T["tx"]}">{ic("back",24)}</a></div>
<div style="display:flex;align-items:center;gap:18px"><div style="flex:1"><div style="font-size:13px;font-weight:600;color:{T["sea"]};display:flex;align-items:center;gap:6px">{ic_star_f(14,T["sea"])}الموسم الحالي</div><div style="font-family:'Amiri',serif;font-size:56px;font-weight:700;line-height:1.2;color:{T["tx"]}">الوسم</div><div style="font-size:14px;color:{T["tx2"]}">١٦ أكتوبر – ٦ ديسمبر</div></div>{ring}</div></div>'''
    st=[('العواء','١٦ – ٢٨ أكتوبر','مضى',0),('السماك','٢٩ أكتوبر – ١٠ نوفمبر','مضى',0),('الغفر','١١ – ٢٣ نوفمبر','مضى',0),('الزبانا','٢٤ نوفمبر – ٦ ديسمبر','الآن',1)]
    rows=''
    for i,(a,b,c,cur) in enumerate(st):
        rows+=f'''<a href="{link(T,"Nawh")}" style="display:flex;align-items:center;gap:12px;padding:12px 16px;{f"background:{T['stc']};" if cur else ""}{f"border-top:1px solid {T['line']};" if i else ""}"><span style="flex:none;width:34px;height:34px;border-radius:17px;background:{T["st"] if cur else T["surf2"]};color:{T["onac"] if cur else T["tx2"]};display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:700">{n(i+1)}</span><span style="flex:1"><span style="display:block;font-size:16px;font-weight:700;color:{T["tx"] if c!="مضى" else T["tx2"]}">{a}</span><span style="font-size:12.5px;color:{T["tx2"]}">{b}</span></span><span style="font-size:12px;font-weight:600;color:{T["st"] if cur else T["tx2"]}">{c}</span></a>'''
    nxt=f'''<a href="{link(T,"Season")}" style="display:flex;align-items:center;gap:12px;padding:14px 16px;border-radius:24px;background:{T["surf2"]}"><span style="flex:none;width:44px;height:44px;border-radius:15px;background:{T["surf"]};display:flex;align-items:center;justify-content:center">{seg_icon(SEA_ICON["المربعانية"],T["tx2"])}</span><span style="flex:1"><span style="display:block;font-size:12px;color:{T["tx2"]}">الموسم التالي · بعد يومين</span><span style="font-size:17px;font-weight:700">المربعانية</span></span>{ic("chevl",20,T["tx2"])}</a>'''
    desc=f'''<div style="border:1.5px dashed {T["hi"] if not T["dark"] else T["tx2"]};border-radius:26px;padding:16px;color:{T["tx2"]};font-size:14px;line-height:1.7"><div style="font-size:15px;font-weight:700;color:{T["tx"]};margin-bottom:4px">عن الموسم</div>[وصف الموسم من المصادر]</div>'''
    body=hero+f'''<div style="flex:1;padding:14px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden"><div style="font-size:15px;font-weight:700;padding:0 4px">أنواء الموسم · ٤</div><div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px;overflow:hidden">{rows}</div>{nxt}{desc}</div>'''
    return shell(T,'تفاصيل الموسم',body,h=900)

# ======================================================= EVENT DETAILS
def info_row(T,icon,title,sub=None,trail=''):
    s=f'<span style="display:block;font-size:13px;color:{T["tx2"]}">{sub}</span>' if sub else ''
    return f'<div style="display:flex;align-items:center;gap:14px;padding:12px 18px"><span style="flex:none;width:40px;height:40px;border-radius:14px;background:{T["surf2"]};color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</span><span style="flex:1"><span style="display:block;font-size:16px;font-weight:600">{title}</span>{s}</span>{trail}</div>'
def event(T):
    col=BL
    hero=f'''<div style="flex:none;background:{col}{'33' if T['dark'] else '22'};border-radius:0 0 34px 34px;padding:14px 20px 22px"><div style="display:flex;align-items:center"><a href="{link(T,"Day")}" aria-label="رجوع" style="width:44px;height:44px;margin-inline-start:-10px;display:flex;align-items:center;justify-content:center">{ic("back",24)}</a><div style="flex:1"></div><a href="{link(T,"Editor")}" aria-label="تعديل" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center">{ic("edit",22)}</a><span aria-label="حذف" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center;color:{T["wk"]}">{ic("trash",22)}</span></div>
<div style="display:flex;align-items:center;gap:8px;margin-top:6px"><span style="width:12px;height:12px;border-radius:6px;background:{col}"></span><span style="font-size:13px;color:{T["tx2"]}">أحداث العمل</span></div>
<div style="font-family:'Amiri',serif;font-size:42px;font-weight:700;line-height:1.25;margin-top:2px">اجتماع الفريق</div></div>'''
    rows=info_row(T,ic("clock",20),'السبت ٢٥ جمادى الآخرة ١٤٤٨','٩:٠٠ – ١٠:٠٠ ص · ٥ ديسمبر ٢٠٢٦')
    rows+=f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+info_row(T,ic("repeat",20),'يتكرر كل أسبوع','بالتاريخ الميلادي · حتى ٣١ ديسمبر')
    rows+=f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+info_row(T,ic("bell",20),'قبل ١٠ دقائق','وقبل يوم واحد')
    rows+=f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+info_row(T,ic("pin",20),'المكتب · الطابق الثالث','الرياض')
    notes=f'''<div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px;padding:16px 18px"><div style="display:flex;align-items:center;gap:8px;font-size:13px;font-weight:600;color:{T["tx2"]};margin-bottom:6px">{ic("note",16)}ملاحظات</div><div style="font-size:15px;line-height:1.7">مراجعة خطة الربع القادم وتوزيع المهام. إحضار تقرير المبيعات.</div></div>'''
    day=f'''<div style="display:flex;align-items:center;gap:10px;padding:12px 16px;border-radius:22px;background:{T["surf2"]}"><span style="flex:1;font-size:13.5px;color:{T["tx2"]}">في هذا اليوم</span>{chip(T,"الوسم · "+n(51)+" من "+n(52),"sea",ic_star_f(11,T["sea"]))}{chip(T,"الزبانا","st",ic("moon",12,T["st"],2.2))}</div>'''
    body=hero+f'<div style="flex:1;padding:14px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden"><div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px">{rows}</div>{notes}{day}</div>'
    return shell(T,'تفاصيل الحدث',body)

# ======================================================= EVENT EDITOR
def card(T,inner,pad='0'):
    return f'<div style="background:{T["surf"]};border:1px solid {T["line"]};border-radius:26px;padding:{pad}">{inner}</div>'
def editor(T):
    top=f'''<div style="flex:none;padding:12px 16px 4px;display:flex;align-items:center;gap:8px"><a href="{link(T,"Month")}" aria-label="إغلاق" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center">{ic("close",24)}</a><div style="flex:1;font-size:18px;font-weight:700">حدث جديد</div><a href="{link(T,"Month")}" style="height:44px;padding:0 24px;border-radius:22px;background:{T["ac"]};color:{T["onac"]};font-size:15px;font-weight:700;display:flex;align-items:center">حفظ</a></div>'''
    title=f'<div style="padding:8px 22px 0"><div style="font-family:\'Amiri\',serif;font-size:36px;font-weight:700;color:{T["tx"]};line-height:1.3">اجتماع الفريق<span style="display:inline-block;width:2px;height:34px;background:{T["ac"]};vertical-align:middle;margin-inline-start:2px"></span></div><div style="height:2px;background:{T["ac"]};margin-top:4px;border-radius:1px"></div></div>'
    def dtrow(lab,hij,gr,tm):
        return f'<div style="display:flex;align-items:center;gap:10px;padding:12px 18px"><span style="width:52px;font-size:13px;color:{T["tx2"]}">{lab}</span><a href="{link(T,"DatePick")}" style="flex:1;display:block"><span style="display:block;font-size:16px;font-weight:600">{hij}</span><span style="font-size:12px;color:{T["tx2"]}">{gr}</span></a><a href="{link(T,"TimePick")}" style="height:40px;padding:0 14px;border-radius:14px;background:{T["acc"]};color:{T["onacc"]};font-size:15px;font-weight:700;display:flex;align-items:center">{tm}</a></div>'
    when=card(T,f'<div style="display:flex;align-items:center;padding:12px 18px"><span style="flex:1;font-size:16px;font-weight:600">طوال اليوم</span>{switch(T,False)}</div><div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+dtrow('يبدأ','السبت ٢٥ جمادى الآخرة ١٤٤٨','٥ ديسمبر ٢٠٢٦','٩:٠٠ ص')+f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+dtrow('ينتهي','السبت ٢٥ جمادى الآخرة ١٤٤٨','٥ ديسمبر ٢٠٢٦','١٠:٠٠ ص'))
    opts=card(T,info_row(T,ic('repeat',20),'التكرار','لا يتكرر',ic('chevd',20,T['tx2']))+f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+info_row(T,ic('bell',20),'قبل ١٠ دقائق',None,ic('close',18,T['tx2']))+f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div><div style="display:flex;align-items:center;gap:14px;padding:12px 18px;color:{T["ac"]}"><span style="width:40px;height:40px;border-radius:14px;background:{T["acc"]};display:flex;align-items:center;justify-content:center">{ic("plus",20)}</span><span style="font-size:16px;font-weight:600">إضافة تذكير</span></div>')
    colors=''.join(f'<span style="width:34px;height:34px;border-radius:17px;background:{c};{"box-shadow:0 0 0 3px "+T["surf"]+",0 0 0 5px "+c+";" if i==0 else ""}display:flex;align-items:center;justify-content:center;color:#fff">{ic("check",18,"#fff",2.6) if i==0 else ""}</span>' for i,c in enumerate(EVC.values()))
    col=card(T,f'<div style="font-size:13px;color:{T["tx2"]};margin-bottom:12px;font-weight:600">اللون</div><div style="display:flex;gap:12px;justify-content:space-between">{colors}</div>','16px 18px')
    more=card(T,info_row(T,ic('pin',20),'الموقع',None)+f'<div style="height:1px;background:{T["line"]};margin:0 18px"></div>'+info_row(T,ic('note',20),'ملاحظات',None))
    body=top+title+f'<div style="flex:1;padding:14px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:hidden">{when}{opts}{col}{more}</div>'
    return shell(T,'محرر الحدث',body,h=1000)

# ======================================================= PICKERS
def datepick(T):
    dow=['س','ح','ن','ث','ر','خ','ج']
    wk=''.join(f'<span style="flex:1;text-align:center;font-size:12px;color:{T["tx2"]}">{d}</span>' for d in dow)
    first=dt.date(2026,11,11); off=4; rows=''
    for r in range(5):
        row=''
        for c in range(7):
            i=r*7+c-off+1
            if i<1 or i>29: row+='<span style="flex:1"></span>'; continue
            g=first+dt.timedelta(days=i-1)
            sel=(i==25)
            st=f'background:{T["ac"]};color:{T["onac"]};' if sel else f'color:{T["wk"] if c in (0,6) else T["tx"]};'
            row+=f'<span style="flex:1;height:48px;border-radius:24px;{st}display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:16px;font-weight:600;line-height:1.15">{n(i)}<span style="font-size:9.5px;font-weight:400;opacity:.8">{n(g.day)}</span></span>'
        rows+=f'<div style="display:flex">{row}</div>'
    sheet=f'''<div style="position:absolute;left:0;right:0;bottom:0;background:{T["surf"]};border-radius:32px 32px 0 0;padding:10px 16px 24px;box-shadow:0 -10px 40px rgba(0,0,0,.25)"><div style="width:36px;height:4px;border-radius:2px;background:{T["hi"]};margin:0 auto 14px"></div>
{seg(T,["هجري","ميلادي"],0,44)}
<div style="display:flex;align-items:center;justify-content:space-between;padding:14px 4px 8px"><span style="width:44px;height:44px;border-radius:22px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("chevr",20)}</span><span style="font-family:'Amiri',serif;font-size:26px;font-weight:700;color:{T["ac"]}">جمادى الآخرة ١٤٤٨</span><span style="width:44px;height:44px;border-radius:22px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center">{ic("chevl",20)}</span></div>
<div style="display:flex;padding-bottom:4px">{wk}</div>{rows}
<div style="display:flex;gap:10px;margin-top:14px"><a href="{link(T,"Editor")}" style="flex:1;height:48px;border-radius:24px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600">اليوم</a><a href="{link(T,"Editor")}" style="flex:2;height:48px;border-radius:24px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:700">تم</a></div></div>'''
    behind=f'<div style="flex:1;padding:22px;opacity:.5"><div style="font-family:\'Amiri\',serif;font-size:36px;font-weight:700">اجتماع الفريق</div></div><div style="position:absolute;inset:0;background:{T["dim"]}"></div>'
    return shell(T,'منتقي التاريخ',behind+sheet)
def timepick(T):
    def col(vals,sel):
        out=''
        for v in vals:
            s=(v==sel)
            out+=f'<div style="height:52px;display:flex;align-items:center;justify-content:center;font-size:{34 if s else 24}px;font-weight:{700 if s else 400};color:{T["onacc"] if s else T["tx2"]};opacity:{1 if s else .6}">{v}</div>'
        return f'<div style="flex:1;display:flex;flex-direction:column">{out}</div>'
    wheel=f'''<div style="position:relative;display:flex;height:260px;overflow:hidden"><div style="position:absolute;left:0;right:0;top:104px;height:52px;border-radius:18px;background:{T["acc"]}"></div>{col([n(7),n(8),n(9),n(10),n(11)],n(9))}<span style="position:relative;display:flex;align-items:center;font-size:30px;font-weight:700;margin-top:0;color:{T["onacc"]};height:260px">:</span>{col([n("55"),n("00"),n("05"),n("10"),n("15")][::1],n("00"))}{col(["","ص","م","",""],"ص")}</div>'''
    rem=f'''<div style="margin-top:12px;padding:14px 16px;border-radius:22px;background:{T["surf2"]};display:flex;align-items:center;gap:12px"><span style="color:{T["ac"]}">{ic("bell",20)}</span><span style="flex:1;font-size:15px;font-weight:600">تذكير مخصص</span><span style="font-size:14px;color:{T["tx2"]}">قبل ٤٥ دقيقة</span></div>'''
    sheet=f'''<div style="position:absolute;left:0;right:0;bottom:0;background:{T["surf"]};border-radius:32px 32px 0 0;padding:10px 20px 24px;box-shadow:0 -10px 40px rgba(0,0,0,.25)"><div style="width:36px;height:4px;border-radius:2px;background:{T["hi"]};margin:0 auto 14px"></div><div style="font-size:18px;font-weight:700;margin-bottom:8px">وقت البدء</div>{wheel}{rem}<div style="display:flex;gap:10px;margin-top:14px"><a href="{link(T,"Editor")}" style="flex:1;height:48px;border-radius:24px;background:{T["surf2"]};display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600">إلغاء</a><a href="{link(T,"Editor")}" style="flex:2;height:48px;border-radius:24px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:700">تم</a></div></div>'''
    behind=f'<div style="flex:1;padding:22px;opacity:.5"><div style="font-family:\'Amiri\',serif;font-size:36px;font-weight:700">اجتماع الفريق</div></div><div style="position:absolute;inset:0;background:{T["dim"]}"></div>'
    return shell(T,'منتقي الوقت',behind+sheet)

if __name__=='__main__':
    for T in (LIGHT,DARK):
        s=T['sfx']
        for nm,fn in [('Stars',stars),('StarsList',starslist),('Nawh',nawh),('Season',season),('Event',event),('Editor',editor),('DatePick',datepick),('TimePick',timepick)]:
            save(f'{nm}{s}.dc.html',fn(T))
    print('ok')
