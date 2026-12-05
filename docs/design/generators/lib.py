import datetime as dt
OUT='../screens/'
AR=str.maketrans('0123456789','٠١٢٣٤٥٦٧٨٩')
def n(x): return str(x).translate(AR)
GMON=['يناير','فبراير','مارس','أبريل','مايو','يونيو','يوليو','أغسطس','سبتمبر','أكتوبر','نوفمبر','ديسمبر']
HMON=['محرم','صفر','ربيع الأول','ربيع الآخر','جمادى الأولى','جمادى الآخرة','رجب','شعبان','رمضان','شوال','ذو القعدة','ذو الحجة']
DOW=['السبت','الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة']

LIGHT=dict(sfx='', dark=False, bg='#F7F6F1', surf='#FFFFFF', surf2='#EFF1EA', hi='#E4E8E0', line='#E2E5DD',
 tx='#17201C', tx2='#58635D', ac='#0E7C66', acc='#D3EEE4', onacc='#05382D', onac='#FFFFFF',
 wk='#B3261E', wkc='#FBE4E1', gold='#8F6410', goldc='#F6E8C7', sea='#9A5300', seac='#FBE9CF',
 st='#255F9E', stc='#DDEAF7', sh='0 8px 28px rgba(23,32,28,.10)', navbg='rgba(255,255,255,.92)', dim='rgba(23,32,28,.45)')
DARK=dict(sfx='-D', dark=True, bg='#0E1311', surf='#161C19', surf2='#1E2622', hi='#2A3430', line='#2A3430',
 tx='#E9EFEB', tx2='#A3B0A9', ac='#5FD0B4', acc='#174D40', onacc='#C4F3E4', onac='#04281F',
 wk='#F28B82', wkc='#4A2320', gold='#E9B65A', goldc='#3A2E12', sea='#F2B661', seac='#3A2A12',
 st='#8DBBEA', stc='#17304A', sh='0 8px 28px rgba(0,0,0,.45)', navbg='rgba(30,38,34,.92)', dim='rgba(0,0,0,.6)')
EVC=dict(blue='#3F7CE0', orange='#DB7424', green='#2E9E5B', purple='#8E5BD0', pink='#D6457F', teal='#0E98A8')

P=dict(
 cal='M7 3v3M17 3v3M4 8.5h16M5 5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z',
 agenda='M9 6h11M9 12h11M9 18h11M4.2 6h.01M4.2 12h.01M4.2 18h.01',
 star='M12 3l2.6 5.6 6.1.7-4.5 4.2 1.2 6L12 16.6 6.6 19.5l1.2-6L3.3 9.3l6.1-.7z',
 gear='M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z',
 plus='M12 5v14M5 12h14', chevl='M15 5l-7 7 7 7', chevr='M9 5l7 7-7 7', chevd='M6 9l6 6 6-6',
 back='M5 12h14M13 6l6 6-6 6', close='M6 6l12 12M18 6L6 18',
 bell='M6 16v-5a6 6 0 1 1 12 0v5l1.5 2h-15zM10 20.5a2 2 0 0 0 4 0',
 repeat='M17 2l3 3-3 3M4 11V9a4 4 0 0 1 4-4h12M7 22l-3-3 3-3M20 13v2a4 4 0 0 1-4 4H4',
 pin='M12 21s7-6.2 7-11.5A7 7 0 0 0 5 9.5C5 14.8 12 21 12 21zM12 12a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z',
 note='M5 4h14v16H5zM8 9h8M8 13h8M8 17h5',
 clock='M12 7v5l3 2M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z',
 edit='M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4',
 trash='M5 7h14M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3',
 share='M18 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM18 22a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM8.6 13.5l6.8 4M15.4 6.5l-6.8 4',
 moon='M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z',
 globe='M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18',
 flag='M5 21V4M5 4h11l-2 4 2 4H5',
 school='M3 9l9-5 9 5-9 5zM7 11.5V16c0 1.5 2.2 3 5 3s5-1.5 5-3v-4.5',
 cloud='M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 9.5 4.3 4.3 0 0 1 17.5 18z',
 theme='M12 3a9 9 0 1 0 0 18zM12 3v18',
 up='M12 19V5M6 11l6-6 6 6', down='M12 5v14M6 13l6 6 6-6',
 check='M5 12.5l5 5 9-10', sun='M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4',
 type='M4 19L9 5l5 14M6 14h6M16 19l3-8 3 8M17 17h4',
 week='M4 6h16M4 12h16M4 18h16M8 3v6M16 9v6',
 pen='M4 20h4L19 9l-4-4L4 16z', loc='M12 3v3M12 18v3M3 12h3M18 12h3M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z',
 sparkle='M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z', info='M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v5M12 8h.01',
 lock='M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3',
)
def ic(name,size=24,color='currentColor',sw=1.8,fill='none'):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="{fill}" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="{P[name]}"/></svg>'
def ic_year(size=24,color='currentColor',sw=1.8):
    r=''.join(f'<rect x="{x}" y="{y}" width="7" height="7" rx="2"/>' for x in (3.5,13.5) for y in (3.5,13.5))
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linejoin="round" aria-hidden="true">{r}</svg>'
def ic_star_f(size=16,color='currentColor'):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="{color}" aria-hidden="true"><path d="{P["star"]}"/></svg>'

def head(title,w,h,font_extra=''):
    return f'''<!doctype html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<title>{title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link href="https://fonts.googleapis.com/css2?family=IBM+Plex+Sans+Arabic:wght@400;500;600;700&family=Amiri:wght@400;700&display=swap" rel="stylesheet">
<style>
body{{margin:0}}
a{{color:inherit;text-decoration:none}}
</style>
</helmet>
'''
def tail(w,h,script='class Component extends DCLogic {\nrenderVals() {\nreturn {};\n}\n}'):
    return f'''</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":{w},"height":{h}}}}}'>
{script}
</script>
</body>
</html>
'''
def shell(T,title,body,h=844,w=390,extra_style=''):
    return head(title,w,h)+f'<div style="width:{w}px;height:{h}px;box-sizing:border-box;background:{T["bg"]};color:{T["tx"]};font-family:\'IBM Plex Sans Arabic\',system-ui,sans-serif;direction:rtl;display:flex;flex-direction:column;position:relative;overflow:hidden;{extra_style}">\n{body}\n</div>\n'+tail(w,h)

def link(T,name): return f'{name}{T["sfx"]}.dc.html'

def navbar(T,active,fab=True,fab_href=None):
    items=[('month','الشهر','cal'),('year','السنة',None),('agenda','الأجندة','agenda'),('stars','النجوم','star')]
    out=''
    for key,label,icn in items:
        names={'month':'Month','year':'Year','agenda':'Agenda','stars':'Stars'}
        icon=ic_year(24,'currentColor') if key=='year' else ic(icn,24,'currentColor')
        if key==active:
            out+=f'<a href="{link(T,names[key])}" aria-label="{label}" style="flex:none;height:48px;padding:0 16px;border-radius:24px;background:{T["acc"]};color:{T["onacc"]};display:flex;align-items:center;gap:8px;font-size:14px;font-weight:600">{icon}{label}</a>'
        else:
            out+=f'<a href="{link(T,names[key])}" aria-label="{label}" style="flex:1;height:48px;border-radius:24px;color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</a>'
    f=''
    if fab:
        f=f'<a href="{fab_href or link(T,"Editor")}" aria-label="حدث جديد" style="flex:none;width:64px;height:64px;border-radius:22px;background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;box-shadow:{T["sh"]}">{ic("plus",28,"currentColor",2.2)}</a>'
    return f'''<div style="position:absolute;left:0;right:0;bottom:0;padding:24px 14px 16px;background:linear-gradient(to top,{T["bg"]} 62%,transparent);display:flex;align-items:center;gap:10px">
<div style="flex:1;height:64px;border-radius:32px;background:{T["navbg"]};border:1px solid {T["line"]};box-shadow:{T["sh"]};padding:0 8px;display:flex;align-items:center;gap:2px">{out}</div>{f}</div>'''

def appbar(T,title,sub,today=True,gear=True,back=None,disp=True):
    left=''
    if back: left=f'<a href="{back}" aria-label="رجوع" style="flex:none;width:44px;height:44px;margin-inline-start:-8px;display:flex;align-items:center;justify-content:center;color:{T["tx"]}">{ic("back",24)}</a>'
    acts=''
    if today:
        acts+=f'<a href="{link(T,"Month")}" aria-label="اليوم" style="width:44px;height:44px;border-radius:15px;border:1.5px solid {T["ac"]};color:{T["ac"]};display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:17px;font-weight:700;line-height:1">{n(25)}</a>'
    if gear:
        acts+=f'<a href="{link(T,"Settings")}" aria-label="الإعدادات" style="width:44px;height:44px;border-radius:15px;background:{T["surf2"]};color:{T["tx"]};display:flex;align-items:center;justify-content:center">{ic("gear",22)}</a>'
    fam="'Amiri',serif" if disp else "inherit"
    return f'''<div style="flex:none;padding:18px 20px 8px;display:flex;align-items:center;gap:10px">{left}<div style="flex:1;min-width:0"><div style="font-family:{fam};font-size:32px;font-weight:700;line-height:1.25;color:{T["ac"]}">{title}</div><div style="font-size:13px;color:{T["tx2"]};line-height:1.4">{sub}</div></div><div style="display:flex;gap:8px">{acts}</div></div>'''

def chip(T,text,kind='sea',icon=None,size=12):
    c={'sea':(T['seac'],T['sea']),'st':(T['stc'],T['st']),'gold':(T['goldc'],T['gold']),'ac':(T['acc'],T['onacc']),'n':(T['surf2'],T['tx2']),'wk':(T['wkc'],T['wk'])}[kind]
    i=icon or ''
    return f'<span style="display:inline-flex;align-items:center;gap:5px;height:26px;padding:0 10px;border-radius:13px;background:{c[0]};color:{c[1]};font-size:{size}px;font-weight:600;white-space:nowrap">{i}{text}</span>'

def switch(T,on=True):
    if on: return f'<span style="flex:none;width:52px;height:32px;border-radius:16px;background:{T["ac"]};position:relative;display:inline-block"><span style="position:absolute;top:4px;inset-inline-end:4px;width:24px;height:24px;border-radius:12px;background:{T["onac"]}"></span></span>'
    return f'<span style="flex:none;width:52px;height:32px;border-radius:16px;background:{T["hi"]};border:2px solid {T["tx2"]};box-sizing:border-box;position:relative;display:inline-block"><span style="position:absolute;top:6px;inset-inline-end:22px;width:16px;height:16px;border-radius:8px;background:{T["tx2"]}"></span></span>'

def seg(T,items,active,h=44):
    out=''
    for i,t in enumerate(items):
        if i==active: out+=f'<span style="flex:1;height:{h-8}px;border-radius:{(h-8)//2}px;background:{T["surf"]};color:{T["tx"]};font-size:14px;font-weight:600;display:flex;align-items:center;justify-content:center;box-shadow:0 1px 4px rgba(0,0,0,.12)">{t}</span>'
        else: out+=f'<span style="flex:1;height:{h-8}px;border-radius:{(h-8)//2}px;color:{T["tx2"]};font-size:14px;font-weight:500;display:flex;align-items:center;justify-content:center">{t}</span>'
    return f'<div style="display:flex;padding:4px;border-radius:{h//2}px;background:{T["hi"]}">{out}</div>'

def night_dots(seed,count,w,h,color='#FFFFFF'):
    import random
    r=random.Random(seed); s=''
    for _ in range(count):
        x=r.random()*w; y=r.random()*h; z=r.choice([1,1,1.5,2]); o=r.choice([.35,.5,.7,.9])
        s+=f'<span style="position:absolute;left:{x:.0f}px;top:{y:.0f}px;width:{z}px;height:{z}px;border-radius:50%;background:{color};opacity:{o}"></span>'
    return s

def save(name,html):
    open(OUT+name,'w',encoding='utf-8').write(html)
