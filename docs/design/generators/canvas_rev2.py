"""Adds the revision-2 artboards and notes to ../canvas.json below what is there (keeps every other entry)."""
import json
p = '../canvas.json'
d = json.load(open(p, encoding='utf-8'))
Y = 13800
def add(f, x, y, w, h, title, inter=True):
    d['boards'][f] = {"x": x, "y": y, "w": w, "h": h, "title": title, **({"is_interactive": True} if inter else {})}
    if f not in d['order']: d['order'].append(f)
rev = [('Month2', 'الشهر · البطاقة بلا صناديق'), ('MonthSel2', 'الشهر · يوم آخر وزر العودة لليوم'), ('Agenda2', 'الأجندة · من شريط التنقل'),
       ('AgendaFromCard', 'الأجندة · من رأس البطاقة'), ('Year2', 'السنة · زر الإضافة ثابت'), ('Stars2', 'النجوم · زر الإضافة ثابت')]
for sfx, y, lab in [('', Y, 'فاتح'), ('-D', Y + 1100, 'داكن')]:
    for i, (f, t) in enumerate(rev):
        add(f'{f}{sfx}.dc.html', i * 470, y, 390, 844, f'{t} · {lab}')
for sfx, y, lab in [('', Y, 'فاتح'), ('-D', Y + 1100, 'داكن')]:
    add(f'OnboardingCountry2{sfx}.dc.html', 3420, y, 390, 844, f'معالج البداية · بلدك وتقويمك · {lab}')
mot = [('MotionTabs', 'التنقل بين التبويبات'), ('MotionSelect', 'اختيار يوم في الشهر'), ('MotionCardToAgenda', 'من بطاقة اليوم إلى الأجندة'),
       ('MotionEvent', 'من الحدث إلى صفحته'), ('MotionYear', 'من السنة إلى الشهر'), ('MotionAdd', 'زر الإضافة إلى المحرر')]
for i, (f, t) in enumerate(mot):
    add(f'{f}.dc.html', (i % 3) * 1400, Y + 2500 + (i // 3) * 920, 1320, 800, f'الانتقالات · {t}', False)
d['notes'].update({
    "r1": {"x": 0, "y": Y - 320, "text": "المراجعة الثانية · فاتح", "kind": "title1", "maxW": 2740},
    "r2": {"x": 0, "y": Y + 1100 - 320, "text": "المراجعة الثانية · داكن", "kind": "title1", "maxW": 2740},
    "r3": {"x": 0, "y": Y + 2500 - 320, "text": "الانتقالات", "kind": "title1", "maxW": 4120},
    "r4": {"x": 2900, "y": Y, "w": 440, "size": "m", "fill": "teal", "text":
           "المراجعة الثانية\n• بطاقة اليوم جزء من الصفحة: خط رفيع فوقها، بلا إطار ولا ظل ولا مقبض، والأحداث صفوف بشريط اللون.\n"
           "• الضغط على تاريخ البطاقة يفتح الأجندة على ذلك اليوم، والزر الصغير بجانبه يفتح الجدول الزمني.\n"
           "• زر الإضافة دائري وثابت في كل التبويبات.\n"
           "• قاعدة: العنوان يعرض اسم الشهر كاملًا مع السنة وتفاصيله دائمًا، ويصغر خطه ليتسع ولا يُختصر.\n"
           "• رقم الشهر بين قوسين بعد اسمه: جمادى الآخرة (٦) ١٤٤٨، نوفمبر (١١) – ديسمبر (١٢). يُخفى من الإعدادات › العرض.\n"
           "• الطبقات تنطبق على الأجندة أيضًا، وزرها فيها.\n"
           "• معالج البداية: خطوة «بلدك وتقويمك» تختار فيها ما يظهر من الطبقات العامة."},
})
json.dump(d, open(p, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(len(d['boards']))
