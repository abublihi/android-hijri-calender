"""Revision 2 (Dec 2026): day card without boxes, round add button always shown, card header opens the
agenda on that day, and storyboards of the transitions. Run after the other generators."""
from lib import *
import lib
import gen_a, gen_b, gen_g
from gen_a import TODAY_EVENTS, agenda_day, BL, OR, GR, PU
from bands import *
import datetime as dt
D = dt.date
P['layers'] = 'M12 3l9 5-9 5-9-5zM3 12.5l9 5 9-5M3 17l9 5 9-5'
P['timeline'] = 'M8 4v16M8 7h9a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H8M8 14h6a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H8'


# ---------------------------------------------------------------- the round add button, always shown
def fab(T, pressed=False, href=None):
    ring = f'box-shadow:0 0 0 8px {T["ac"]}33,{T["sh"]};' if pressed else f'box-shadow:{T["sh"]};'
    return (f'<a href="{href or link(T, "Editor")}" aria-label="حدث جديد" style="flex:none;width:64px;height:64px;border-radius:32px;'
            f'background:{T["ac"]};color:{T["onac"]};display:flex;align-items:center;justify-content:center;{ring}">{ic("plus", 28, "currentColor", 2.2)}</a>')


NAMES = {'month': 'Month2', 'year': 'Year2', 'agenda': 'Agenda2', 'stars': 'Stars2'}


def nav_items(T, active, labels=True):
    items = [('month', 'الشهر', 'cal'), ('year', 'السنة', None), ('agenda', 'الأجندة', 'agenda'), ('stars', 'النجوم', 'star')]
    out = ''
    for key, label, icn in items:
        icon = ic_year(24, 'currentColor') if key == 'year' else ic(icn, 24, 'currentColor')
        if key == active and labels:
            out += f'<a href="{link(T, NAMES[key])}" aria-label="{label}" style="flex:none;height:48px;padding:0 16px;border-radius:24px;background:{T["acc"]};color:{T["onacc"]};display:flex;align-items:center;gap:8px;font-size:14px;font-weight:600">{icon}{label}</a>'
        else:
            out += f'<a href="{link(T, NAMES[key])}" aria-label="{label}" style="flex:1;height:48px;border-radius:24px;color:{T["tx2"]};display:flex;align-items:center;justify-content:center">{icon}</a>'
    return out


def navbar2(T, active, fab_on=True, pressed=False, capsule=None, **_):
    """Pill navigation with the round add button beside it on every tab.
    capsule=(right_x, width) draws the sliding indicator alone, for the transition frames."""
    inner = nav_items(T, active, labels=capsule is None)
    cap = ''
    if capsule:
        r, w = capsule
        cap = f'<span style="position:absolute;top:8px;right:{r}px;width:{w}px;height:48px;border-radius:24px;background:{T["acc"]}"></span>'
    return f'''<div style="position:absolute;left:0;right:0;bottom:0;padding:24px 14px 16px;background:linear-gradient(to top,{T["bg"]} 62%,transparent);display:flex;align-items:center;gap:10px">
<div style="flex:1;position:relative;height:64px;box-sizing:border-box;border-radius:32px;background:{T["navbg"]};border:1px solid {T["line"]};box-shadow:{T["sh"]};padding:0 8px;display:flex;align-items:center;gap:2px">{cap}<div style="position:relative;flex:1;display:flex;align-items:center;gap:2px">{inner}</div></div>{fab(T, pressed)}</div>'''


# ---------------------------------------------------------------- the day card without boxes
def ev_line(T, title, time, col, first=False, hl=False):
    sep = '' if first else f'<div style="height:1px;background:{T["line"]};margin-inline-start:16px"></div>'
    bg = f'background:{T["surf2"]};border-radius:14px;' if hl else ''
    return (f'{sep}<a href="{link(T, "Event")}" style="display:flex;align-items:center;gap:12px;padding:10px 0;{bg}">'
            f'<span style="flex:none;width:4px;height:36px;border-radius:2px;background:{col}"></span>'
            f'<span style="flex:1;min-width:0"><span style="display:block;font-size:15px;font-weight:600;line-height:1.4;color:{T["tx"]}">{title}</span>'
            f'<span style="display:block;font-size:12.5px;line-height:1.4;color:{T["tx2"]}">{time}</span></span></a>')


def band_line(T, r, d):
    fill, tx, acc = bc(T, r['k'])
    day = (d - r['s']).days + 1; tot = (r['e'] - r['s']).days + 1
    ico = {'hol': 'flag', 'sch': 'school', 'exam': 'pen', 'ram': 'moon'}[r['k']]
    return (f'<div style="display:flex;align-items:center;gap:10px;height:38px;padding:0 12px;border-radius:14px;background:{fill};color:{tx}">'
            f'{ic(ico, 17, acc, 2)}<span style="flex:1;font-size:13.5px;font-weight:700">{r["name"]}</span>'
            f'<span style="font-size:12px">اليوم {n(day)} من {n(tot)}</span></div>')


def entry_line(T):
    return (f'<div style="display:flex;align-items:center;gap:10px;height:38px;padding:0 12px;border-radius:14px;background:{T["seac"]};color:{T["sea"]}">'
            f'{ic_star_f(15, T["sea"])}<span style="flex:1;font-size:13.5px;font-weight:700">دخول المربعانية</span><span style="font-size:12px">٣٩ يومًا</span></div>')


def day_card(T, title, sub, chips, lines, today_chip=False, pressed=False):
    """The day under the grid: part of the page (no box, border or handle), a thin line above it.
    Tapping the date opens the agenda on that day; the small button opens the day's timeline."""
    tchip = (f'<a href="{link(T, "Month2")}" style="flex:none;height:26px;padding:0 10px;border-radius:13px;border:1px solid {T["ac"]};'
             f'color:{T["ac"]};font-size:12px;font-weight:600;display:flex;align-items:center">العودة لليوم</a>') if today_chip else ''
    hb = f'background:{T["surf2"]};' if pressed else ''
    head = (f'<div style="display:flex;align-items:center;gap:10px;margin:0 -8px;padding:4px 8px;border-radius:16px;{hb}">'
            f'<a href="{link(T, "AgendaFromCard")}" style="flex:1;min-width:0;display:block">'
            f'<span style="display:flex;align-items:center;gap:6px;font-size:18px;font-weight:700;color:{T["tx"]}">{title}'
            f'<span style="color:{T["tx2"]};display:flex">{ic("chevl", 16, "currentColor", 2.2)}</span></span>'
            f'<span style="display:block;font-size:12.5px;color:{T["tx2"]}">{sub}</span></a>'
            f'<a href="{link(T, "Day")}" aria-label="الجدول الزمني لليوم" style="flex:none;width:40px;height:40px;border-radius:14px;background:{T["surf2"]};color:{T["tx"]};display:flex;align-items:center;justify-content:center">{ic("timeline", 20)}</a></div>')
    return (f'<div style="flex:1;margin-top:6px;border-top:1px solid {T["line"]};padding:10px 20px 0;overflow:hidden;display:flex;flex-direction:column;gap:8px">'
            f'{head}<div style="display:flex;gap:6px;overflow:hidden">{tchip}{chips}</div>'
            f'<div style="display:flex;flex-direction:column">{lines}</div></div>')


def month2(T, sel=25, pressed_head=False, hl_event=False, fab_pressed=False, nav=True, cap=None):
    first = D(2026, 11, 11)
    dots = {22: [BL], 25: [BL, GR, OR], 20: [PU], 27: [OR], 28: [BL], 12: [GR], 5: [BL], 26: [PU]}
    titles = {22: [('الدراسة', BL)], 27: [('التمرين', OR)], 28: [('اجتماع مشروع', BL)], 12: [('عشاء', GR)], 5: [('مراجعة', BL)], 20: [('تسليم', PU)]}
    wk = ''.join(f'<div style="flex:1;text-align:center;font-size:11.5px;font-weight:500;color:{T["wk"] if i in (0, 6) else T["tx2"]}">{d}</div>' for i, d in enumerate(DOW))
    grid = gen_g.month_grid(T, first, 4, 29, sel, dots, 27, (13, 14, 15), titles=titles, link_to='Month2')
    if sel == 25:
        d = D(2026, 12, 5)
        chips = chip(T, 'الوسم · ' + n(51) + ' من ' + n(52), 'sea', ic_star_f(11, T['sea'])) + chip(T, 'الزبانا · ' + n(12) + ' من ' + n(13), 'st', ic('moon', 12, T['st'], 2.2))
        lines = ''.join(band_line(T, r, d) for r in active(d))
        evs = ''.join(ev_line(T, e[0], e[1], e[2], i == 0, hl_event and i == 0) for i, e in enumerate(TODAY_EVENTS))
        card = day_card(T, 'السبت ' + n(25) + ' جمادى الآخرة', '٥ ديسمبر ٢٠٢٦ · اليوم', chips, f'<div style="display:flex;flex-direction:column;gap:6px;margin-bottom:4px">{lines}</div>{evs}', pressed=pressed_head)
    else:
        chips = chip(T, 'المربعانية · ' + n(1) + ' من ' + n(39), 'sea', ic_star_f(11, T['sea'])) + chip(T, 'الإكليل · ' + n(1) + ' من ' + n(13), 'st', ic('moon', 12, T['st'], 2.2))
        lines = f'<div style="margin-bottom:4px">{entry_line(T)}</div>' + ev_line(T, 'التمرين', '٦:٠٠ – ٧:٠٠ م', OR, True, hl_event)
        card = day_card(T, 'الاثنين ' + n(27) + ' جمادى الآخرة', '٧ ديسمبر ٢٠٢٦ · بعد يومين', chips, lines, today_chip=True, pressed=pressed_head)
    body = (gen_g.appbar_l(T, 'جمادى الآخرة (٦) ١٤٤٨', 'نوفمبر (١١) – ديسمبر (١٢) ٢٠٢٦', size=22)
            + f'<div style="flex:none;display:flex;padding:4px 12px 4px">{wk}</div><div style="flex:none;padding:0 12px">{grid}</div>{card}')
    if nav: body += navbar2(T, 'month', pressed=fab_pressed, capsule=cap)
    return body


# ---------------------------------------------------------------- the agenda, opened from the card on Monday 27
def agenda_from_card(T, nav=True, cap=None, ring=True):
    hint = f'<div style="display:flex;justify-content:center;padding:0 0 4px"><span style="display:flex;align-items:center;gap:4px;font-size:11.5px;color:{T["tx2"]}">{ic("up", 13, "currentColor", 2)}الأيام السابقة</span></div>'
    d27 = agenda_day(T, 27, 'الاثنين', '٧ ديسمبر', [('التمرين', '٦:٠٠ – ٧:٠٠ م', OR, '')], False, None, True)
    if ring:
        d27 = f'<div style="border-radius:26px;box-shadow:inset 0 0 0 2px {T["ac"]};background:{T["acc"]}55">{d27}</div>'
    days = hint + d27
    days += agenda_day(T, 28, 'الثلاثاء', '٨ ديسمبر', [('اجتماع مشروع', '١١:٠٠ ص – ١٢:٠٠ م', BL, '')])
    days += agenda_day(T, 1, 'الخميس', '١٠ ديسمبر', [], False, None, False, 'غرة رجب (٧) ١٤٤٨')
    days += agenda_day(T, 3, 'السبت', '١٢ ديسمبر', [('عشاء العائلة', '٨:٠٠ م', GR, '')])
    body = (gen_g.appbar_l(T, 'جمادى الآخرة (٦) ١٤٤٨', 'نوفمبر (١١) – ديسمبر (١٢) ٢٠٢٦', size=22)
            + f'<div style="flex:1;padding:4px 10px 0;overflow:hidden;display:flex;flex-direction:column;gap:2px">{days}</div>')
    if nav: body += navbar2(T, 'agenda', capsule=cap)
    return body


def agenda2(T, nav=True, cap=None):
    """The agenda tab as opened from the navigation: starts today; the title keeps the full month and year."""
    days = agenda_day(T, 25, 'السبت', '٥ ديسمبر', TODAY_EVENTS, True, 'الوسم · ٥١ من ٥٢ · الزبانا')
    days += agenda_day(T, 26, 'الأحد', '٦ ديسمبر', [('مراجعة التقرير الشهري', '١٠:٠٠ ص', PU, '')], False, 'آخر أيام الوسم')
    days += agenda_day(T, 27, 'الاثنين', '٧ ديسمبر', [('التمرين', '٦:٠٠ م', GR, '')], False, None, True)
    body = (gen_g.appbar_l(T, 'جمادى الآخرة (٦) ١٤٤٨', 'نوفمبر (١١) – ديسمبر (١٢) ٢٠٢٦', size=22)
            + f'<div style="flex:1;padding:4px 10px 0;overflow:hidden;display:flex;flex-direction:column;gap:2px">{days}</div>')
    if nav: body += navbar2(T, 'agenda', capsule=cap)
    return body


def patched(fn, T):
    """Run an earlier screen generator with the new navigation (round add button on every tab)."""
    keep = (gen_g.navbar, gen_b.navbar, gen_a.navbar, gen_g.MNUM)
    gen_g.navbar = gen_b.navbar = gen_a.navbar = lambda T_, a, **k: navbar2(T_, a)
    gen_g.MNUM = lambda mi: ' (' + n(mi + 1) + ')'
    try:
        return fn(T)
    finally:
        gen_g.navbar, gen_b.navbar, gen_a.navbar, gen_g.MNUM = keep


def page(T, title, body):
    return shell(T, title, body)


# ---------------------------------------------------------------- first-run guide, step 2: country and layers
def pill(T, text, on, dot=None):
    d = f'<span style="width:8px;height:8px;border-radius:4px;background:{dot}"></span>' if dot else ''
    chk = ic('check', 15, 'currentColor', 2.4) if on and dot else ''
    if on and dot:
        st = f'background:{T["acc"]};color:{T["onacc"]};border:1.5px solid {T["ac"]};'
    elif on:
        st = f'background:{T["ac"]};color:{T["onac"]};border:1px solid {T["ac"]};'
    else:
        st = f'background:{T["surf"]};color:{T["tx"]};border:1px solid {T["line"]};'
    return f'<button type="button" style="height:40px;padding:0 14px;border-radius:20px;{st}font-family:inherit;font-size:14px;font-weight:600;display:flex;align-items:center;gap:7px">{chk}{d}{text}</button>'


def onboarding_country(T):
    hero = (f'<div style="position:relative;height:150px;border-radius:0 0 40px 40px;background:linear-gradient(180deg,#0B1A33,#143055 60%,#1E4A6E);overflow:hidden;flex:none">'
            f'<svg width="390" height="150" viewBox="0 0 390 150" aria-hidden="true" style="position:absolute;inset:0"><circle cx="195" cy="70" r="34" fill="#FFE9B8"/><circle cx="210" cy="62" r="30" fill="#143055"/><path d="M0 134 Q60 116 120 128 T250 125 T390 130 V150 H0z" fill="#0A1118"/></svg>'
            f'<a href="Month2.dc.html" style="position:absolute;top:14px;inset-inline-start:14px;height:36px;padding:0 14px;border-radius:18px;background:rgba(255,255,255,.18);color:#fff;font-size:13px;font-weight:600;display:flex;align-items:center">تخطي</a></div>')

    def lbl(t, note=''):
        return f'<div style="display:flex;align-items:baseline;gap:8px;margin-bottom:8px"><span style="font-size:13px;font-weight:700;color:{T["ac"]}">{t}</span><span style="font-size:12px;color:{T["tx2"]}">{note}</span></div>'
    countries = ''.join(pill(T, c, c == 'السعودية') for c in ['السعودية', 'الإمارات', 'الكويت', 'قطر', 'البحرين', 'عُمان', 'مصر', 'الأردن', 'بدون'])
    layers = (pill(T, 'العطل الرسمية', True, '#B88A1E') + pill(T, 'التقويم الدراسي', True, '#14A3B3')
              + pill(T, 'رمضان والمناسبات', True, T['ac']) + pill(T, 'الأيام البيض', False, '#B88A1E'))
    week = ''
    for i, w in enumerate(['السبت', 'الأحد', 'الاثنين']):
        st = f'background:{T["ac"]};color:{T["onac"]};font-weight:700' if i == 0 else f'background:{T["surf"]};border:1px solid {T["line"]}'
        week += f'<span style="flex:1;height:40px;border-radius:20px;{st};font-size:14px;display:flex;align-items:center;justify-content:center">{w}</span>'
    dots = ''.join(f'<span style="width:{22 if i == 1 else 8}px;height:8px;border-radius:4px;background:{T["ac"] if i <= 1 else T["hi"]}"></span>' for i in range(5))
    title = f'<div><div style="font-family:Amiri,serif;font-size:38px;font-weight:700;color:{T["ac"]};line-height:1.25">بلدك وتقويمك</div><div style="font-size:15px;color:{T["tx2"]}">العطل والمناسبات التي تظهر لك، وبداية أسبوعك.</div></div>'
    note = f'<div style="font-size:12px;color:{T["tx2"]};margin-top:8px">المواسم والأنواء في خطوة النجوم، وتغيّرها كلها لاحقًا من زر الطبقات.</div>'
    body = (hero + '<div style="flex:1;padding:16px 20px 0;display:flex;flex-direction:column;gap:16px;overflow:hidden">' + title
            + f'<div>{lbl("البلد", "لعطله الرسمية")}<div style="display:flex;flex-wrap:wrap;gap:8px">{countries}</div></div>'
            + f'<div>{lbl("ما يظهر في تقويمك", "الشهر والسنة والأجندة")}<div style="display:flex;flex-wrap:wrap;gap:8px">{layers}</div>{note}</div>'
            + f'<div>{lbl("بداية الأسبوع")}<div style="display:flex;gap:8px">{week}</div></div></div>'
            + f'<div style="flex:none;padding:12px 20px 20px;display:flex;align-items:center;gap:10px"><div style="display:flex;gap:6px;align-items:center">{dots}</div><div style="flex:1"></div>'
            + f'<span style="height:48px;padding:0 20px;border-radius:24px;background:{T["surf2"]};font-size:15px;font-weight:600;display:flex;align-items:center">رجوع</span>'
            + f'<span style="height:48px;padding:0 28px;border-radius:24px;background:{T["ac"]};color:{T["onac"]};font-size:15px;font-weight:700;display:flex;align-items:center">التالي</span></div>')
    return body


# ---------------------------------------------------------------- storyboards
SC = 0.58
FW, FH = round(390 * SC), round(844 * SC)


def inner(html):
    """The screen's root element out of a full artboard."""
    a = html.index('</helmet>\n') + len('</helmet>\n')
    b = html.rindex('\n</x-dc>')
    return html[a:b]


def screen_div(T, body):
    return f'<div style="width:390px;height:844px;box-sizing:border-box;background:{T["bg"]};color:{T["tx"]};font-family:\'IBM Plex Sans Arabic\',system-ui,sans-serif;direction:rtl;display:flex;flex-direction:column;position:relative;overflow:hidden">{body}</div>'


def frame(content, num, label, ms):
    """A phone frame at SC scale; content is markup drawn at full size (390 x 844)."""
    return f'''<figure style="margin:0;display:flex;flex-direction:column;gap:12px;width:{FW}px">
<div style="position:relative;width:{FW}px;height:{FH}px;border-radius:26px;overflow:hidden;border:1px solid #D9DDD4;box-shadow:0 10px 30px rgba(23,32,28,.10);background:#fff">
<div style="position:absolute;left:0;top:0;width:390px;height:844px;transform:scale({SC});transform-origin:0 0">{content}</div></div>
<figcaption style="display:flex;flex-direction:column;gap:2px;direction:rtl"><span style="display:flex;align-items:center;gap:8px;font-size:15px;font-weight:700;color:#17201C"><span style="width:24px;height:24px;border-radius:12px;background:#0E7C66;color:#fff;font-size:12px;display:flex;align-items:center;justify-content:center">{n(num)}</span>{label}</span><span style="font-size:12.5px;color:#58635D">{ms}</span></figcaption></figure>'''


def layer(content, style):
    return f'<div style="position:absolute;inset:0;{style}">{content}</div>'


def window(content, x, y, w, h, r, extra='', top=None):
    """A rounded window at (x, y, w, h) showing content (container transform); by default the part of content
    under it, or from content's line `top` when given."""
    oy = -y if top is None else -top
    return (f'<div style="position:absolute;left:{x}px;top:{y}px;width:{w}px;height:{h}px;border-radius:{r}px;overflow:hidden;'
            f'border:1px solid #D9DDD4;box-shadow:0 -10px 40px rgba(23,32,28,.22);{extra}"><div style="position:absolute;left:{-x}px;top:{oy}px;width:390px;height:844px">{content}</div></div>')


def ring(x, y, w, h, r, color='#0E7C66'):
    return f'<div style="position:absolute;left:{x}px;top:{y}px;width:{w}px;height:{h}px;border-radius:{r}px;box-shadow:0 0 0 3px {color},0 0 0 9px {color}33"></div>'


def arrow_svg(x1, y1, x2, y2, color='#0E7C66'):
    return (f'<svg style="position:absolute;left:0;top:0;overflow:visible" width="390" height="844" aria-hidden="true">'
            f'<defs><marker id="ah" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="{color}"/></marker></defs>'
            f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" stroke-width="4" stroke-dasharray="2 9" stroke-linecap="round" fill="none" marker-end="url(#ah)"/></svg>')


def storyboard(title, lead, frames, spec):
    rows = ''.join(f'<div style="display:flex;gap:10px;font-size:13.5px;line-height:1.6"><span style="flex:none;width:110px;color:#58635D">{k}</span><span style="flex:1;color:#17201C">{v}</span></div>' for k, v in spec)
    body = f'''<div style="width:1320px;height:800px;box-sizing:border-box;padding:40px 48px;background:#F7F6F1;color:#17201C;font-family:'IBM Plex Sans Arabic',system-ui,sans-serif;direction:rtl;display:flex;gap:44px">
<div style="flex:none;width:330px;display:flex;flex-direction:column;gap:14px">
<h1 style="margin:0;font-family:'Amiri',serif;font-size:38px;line-height:1.25;color:#0E7C66">{title}</h1>
<p style="margin:0;font-size:15px;line-height:1.7;color:#3B4641">{lead}</p>
<div style="margin-top:6px;padding:16px 18px;border-radius:22px;background:#fff;border:1px solid #E2E5DD;display:flex;flex-direction:column;gap:6px">{rows}</div></div>
<div style="flex:1;display:flex;gap:26px;align-items:flex-start">{''.join(frames)}</div></div>'''
    return head(title, 1320, 800) + body + '\n' + tail(1320, 800)


def boards(T):
    month = screen_div(T, month2(T))
    month_pressed = screen_div(T, month2(T, pressed_head=True))
    month_nonav = month2(T, nav=False)
    agenda = screen_div(T, agenda_from_card(T))
    agenda_nonav = agenda_from_card(T, nav=False)
    out = {}

    # 1. tabs: Month -> Agenda (the indicator slides, the content fades through)
    tab_agenda = screen_div(T, agenda2(T))
    nav_mid = navbar2(T, 'agenda', capsule=(62, 130))
    mid = screen_div(T, layer(screen_div(T, month_nonav), 'opacity:.16') + layer(screen_div(T, agenda2(T, nav=False)), 'opacity:.6;transform:translateY(10px)') + nav_mid)
    out['MotionTabs'] = storyboard(
        'التنقل بين التبويبات', 'الكبسولة الخضراء تنزلق من «الشهر» إلى «الأجندة» وتتمدد قليلًا أثناء الحركة، والمحتوى يتلاشى ويظهر الجديد صاعدًا. زر الإضافة ثابت لا يتحرك.',
        [frame(month + ring(154, 772, 55, 48, 24) + arrow_svg(300, 744, 196, 744), 1, 'الضغط على «الأجندة»', '٠ م.ث'),
         frame(mid, 2, 'الكبسولة في الطريق', '١٤٠ م.ث · الشهر اختفى، الأجندة تظهر'),
         frame(tab_agenda, 3, 'الأجندة', '٣٠٠ م.ث')],
        [('الكبسولة', 'تنزلق ٣٠٠ م.ث، منحنى متسارع ثم متباطئ، وتمتد ١٥٪ في منتصف الطريق'),
         ('المحتوى', 'القديم يختفي في ٩٠ م.ث، الجديد يظهر في ٢١٠ م.ث صاعدًا ٨ بكسل'),
         ('العنوان', 'يتلاشى ويظهر الجديد في مكانه'),
         ('زر الإضافة', 'ثابت في كل التبويبات')])

    # 2. choosing a day in the month
    sel27 = screen_div(T, month2(T, sel=27))
    plain = month2(T, sel=27, nav=False).replace(f'background:{T["acc"]};display:flex', 'display:flex', 1)
    ghost = (f'<div style="position:absolute;left:262px;top:372px;width:64px;height:68px;border-radius:16px;background:{T["acc"]};opacity:.9"></div>'
             f'<div style="position:absolute;left:300px;top:404px;width:40px;height:4px;border-radius:2px;background:linear-gradient(to left,{T["acc"]},transparent)"></div>')
    mid_sel = screen_div(T, ghost + layer(screen_div(T, plain).replace(f'background:{T["bg"]};', 'background:transparent;', 1), '') + navbar2(T, 'month'))
    out['MotionSelect'] = storyboard(
        'اختيار يوم في الشهر', 'المربع الأخضر الفاتح ينتقل من اليوم السابق إلى الجديد، وبطاقة اليوم تبدّل محتواها: القديم ينزل ويختفي، والجديد يصعد ويظهر. لا تتحرك الشبكة.',
        [frame(month + ring(222, 372, 51, 68, 16) + arrow_svg(320, 452, 262, 452), 1, 'الضغط على يوم ٢٧', '٠ م.ث'),
         frame(mid_sel, 2, 'المربع ينزلق إليه', '١٢٠ م.ث'),
         frame(sel27, 3, 'بطاقة اليوم الجديد', '٢٢٠ م.ث')],
        [('المربع', 'ينزلق ٢٢٠ م.ث إلى اليوم الجديد ولو كان في صف آخر'),
         ('البطاقة', 'المحتوى القديم ينزل ٦ بكسل ويختفي، والجديد يصعد ويظهر'),
         ('الشهر التالي', 'السحب الأفقي كما هو، والعنوان يتبدل بالتلاشي')])

    # 3. card header -> agenda on that day (container transform)
    win = window(screen_div(T, agenda_nonav), 0, 230, 390, 640, 30, '', top=84)
    mid_c = screen_div(T, layer(screen_div(T, month_nonav), 'transform:scale(.96);opacity:.35;transform-origin:50% 0') + win + navbar2(T, 'agenda', capsule=(150, 150)))
    out['MotionCardToAgenda'] = storyboard(
        'من بطاقة اليوم إلى الأجندة', 'الضغط على تاريخ البطاقة يمدّها للأعلى حتى تصير الأجندة نفسها، مفتوحة على ذلك اليوم ومحدَّدة بإطار. الرجوع يعكس الحركة ويعيد الشهر كما كان.',
        [frame(month_pressed + ring(70, 459, 308, 48, 16), 1, 'الضغط على تاريخ البطاقة', '٠ م.ث'),
         frame(mid_c, 2, 'البطاقة تتمدد للأعلى', '١٨٠ م.ث · الشهر يصغر ويخفت'),
         frame(agenda, 3, 'الأجندة على يوم ٢٧', '٣٨٠ م.ث')],
        [('الحركة', 'تحوّل الحاوية: البطاقة نفسها تكبر، ٣٨٠ م.ث'),
         ('الشهر', 'يصغر إلى ٩٦٪ ويخفت تحتها'),
         ('التبويب', 'الكبسولة تنتقل إلى «الأجندة» في الوقت نفسه'),
         ('الرجوع', 'زر الرجوع يعيد الشهر واليوم المختار'),
         ('الجدول الزمني', 'زر صغير في رأس البطاقة يفتح جدول اليوم')])

    # 4. event -> event page (container transform from the row)
    event_html = inner(gen_b.event(T)) if hasattr(gen_b, 'event') else ''
    m_hl = screen_div(T, month2(T, hl_event=True))
    win_e = window(event_html, 20, 190, 350, 420, 26)
    mid_e = screen_div(T, layer(screen_div(T, month_nonav), 'opacity:.4') + win_e)
    out['MotionEvent'] = storyboard(
        'من الحدث إلى صفحته', 'صف الحدث يكبر في مكانه ويأخذ لون الحدث حتى يملأ الشاشة، فيعرف المستخدم من أين جاءت الصفحة. الإغلاق يعيده إلى صفه.',
        [frame(m_hl + ring(14, 591, 362, 59, 16), 1, 'الضغط على الحدث', '٠ م.ث'),
         frame(mid_e, 2, 'الصف يكبر بلون الحدث', '١٥٠ م.ث'),
         frame(event_html, 3, 'صفحة الحدث', '٣٢٠ م.ث')],
        [('الحركة', 'تحوّل الحاوية من الصف إلى الصفحة، ٣٢٠ م.ث'),
         ('اللون', 'لون الحدث يملأ رأس الصفحة أثناء الحركة'),
         ('العنوان', 'يكبر من ١٥ إلى ٤٠ ويتحول إلى خط أميري'),
         ('الإغلاق', 'يرجع إلى صفه نفسه')])

    # 5. year -> month
    year = screen_div(T, patched(gen_g.year, T).split('</helmet>\n', 1)[1].rsplit('\n</x-dc>', 1)[0])
    win_y = window(month, 8, 120, 374, 520, 22)
    mid_y = screen_div(T, layer(year, 'opacity:.3') + win_y)
    out['MotionYear'] = storyboard(
        'من السنة إلى الشهر', 'بطاقة الشهر في السنة تكبر من مكانها حتى تصير الشهر كاملًا، وبقية الأشهر تخفت. الرجوع إلى السنة يصغّرها إلى مكانها.',
        [frame(year + ring(14, 259, 115, 120, 20), 1, 'الضغط على جمادى الآخرة', '٠ م.ث'),
         frame(mid_y, 2, 'البطاقة تكبر', '٢٠٠ م.ث'),
         frame(month, 3, 'الشهر', '٤٠٠ م.ث')],
        [('الحركة', 'تحوّل الحاوية من البطاقة إلى الشهر، ٤٠٠ م.ث'),
         ('بقية الأشهر', 'تخفت وتصغر قليلًا'),
         ('العنوان', 'يتبدل من «١٤٤٨ هـ» إلى «جمادى الآخرة ١٤٤٨»')])

    # 6. add button -> editor
    editor_html = inner(gen_b.editor(T))
    m_fab = screen_div(T, month2(T, fab_pressed=True))
    win_f = window(editor_html, 40, 300, 330, 520, 40)
    mid_f = screen_div(T, layer(screen_div(T, month_nonav), 'opacity:.4') + win_f)
    out['MotionAdd'] = storyboard(
        'زر الإضافة إلى المحرر', 'الدائرة الخضراء تكبر من مكانها في الأسفل حتى تصير صفحة المحرر، وعلامة + تدور لتصبح ×. الإغلاق يعيدها دائرة.',
        [frame(m_fab, 1, 'الضغط على +', '٠ م.ث'),
         frame(mid_f, 2, 'الدائرة تكبر', '١٧٠ م.ث'),
         frame(editor_html, 3, 'المحرر', '٣٥٠ م.ث')],
        [('الحركة', 'تحوّل الحاوية من الدائرة إلى الصفحة، ٣٥٠ م.ث'),
         ('العلامة', '+ تدور ٤٥ درجة وتصبح ×'),
         ('الإغلاق', 'تعود الصفحة دائرة إلى مكان الزر')])
    return out


if __name__ == '__main__':
    for T in (LIGHT, DARK):
        s = T['sfx']
        save(f'Month2{s}.dc.html', page(T, 'الشهر · البطاقة بلا صناديق', month2(T)))
        save(f'MonthSel2{s}.dc.html', page(T, 'الشهر · يوم آخر', month2(T, sel=27)))
        save(f'AgendaFromCard{s}.dc.html', page(T, 'الأجندة من بطاقة اليوم', agenda_from_card(T)))
        save(f'Agenda2{s}.dc.html', page(T, 'الأجندة', agenda2(T)))
        save(f'Year2{s}.dc.html', patched(gen_g.year, T))
        save(f'Stars2{s}.dc.html', patched(gen_b.stars, T))
        save(f'OnboardingCountry2{s}.dc.html', page(T, 'معالج البداية · بلدك وتقويمك', onboarding_country(T)))
    for name, html in boards(LIGHT).items():
        save(f'{name}.dc.html', html)
    print('ok')
