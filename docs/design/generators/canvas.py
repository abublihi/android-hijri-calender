import json
B={}; order=[]
def add(f,x,y,w,h,title,inter=True):
    B[f]={"x":x,"y":y,"w":w,"h":h,"title":title,**({"is_interactive":True} if inter else {})}; order.append(f)
add('Language.dc.html',0,0,1280,900,'لغة التصميم',False)
add('Onboarding.dc.html',1360,0,390,844,'معالج البداية · تفاعلي')
add('Widgets.dc.html',1830,0,390,844,'التطبيقات المصغرة · فاتح',False)
add('Widgets-D.dc.html',2300,0,390,844,'التطبيقات المصغرة · داكن',False)
main=[('Month','الشهر',844),('Year','السنة',844),('Agenda','الأجندة',844),('Day','اليوم',844),('Stars','النجوم · المواسم',844),('StarsList','النجوم · الأنواء',844),('Season','تفاصيل الموسم',900)]
det=[('Nawh','تفاصيل النوء والسماء',1180),('Event','تفاصيل الحدث',844),('Editor','محرر الحدث',1000),('DatePick','منتقي التاريخ',844),('TimePick','منتقي الوقت',844),('Settings','الإعدادات',1000),('Settings2','الإعدادات · النجوم والمظهر',1380)]
rows=[('',1400,main,'الفاتح'),('',2500,det,'الفاتح'),('-D',4300,main,'داكن'),('-D',5400,det,'داكن')]
for sfx,y,lst,lab in rows:
    for i,(f,t,h) in enumerate(lst):
        add(f'{f}{sfx}.dc.html',i*470,y,390,h,f'{t} · {lab}')
big=[('LMonth','الشهر',720),('LWeek','الأسبوع',720),('LAgenda','الأجندة والتفاصيل',720),('LStars','النجوم والسماء',720),('LYear','السنة',720),('LSettings','الإعدادات',720),('LEditor','محرر الحدث',720)]
for sfx,y,lab in [('',6700,'الفاتح'),('-D',7800,'داكن')]:
    for i,(f,t_,h) in enumerate(big):
        add(f'{f}{sfx}.dc.html',i*920,y,840,h,f'{t_} · شاشة كبيرة · {lab}')
add('WidgetsAll.dc.html',0,9000,1320,1800,'كل أحجام التطبيقات المصغرة · فاتح',False)
add('WidgetsAll-D.dc.html',1400,9000,1320,1800,'كل أحجام التطبيقات المصغرة · داكن',False)
notes={
 "n0":{"x":0,"y":-300,"text":"اللغة والبداية والأدوات","kind":"title1","maxW":2690},
 "n1":{"x":0,"y":1080,"text":"الفاتح · الشاشات الرئيسية","kind":"title1","maxW":3160},
 "n2":{"x":0,"y":2180,"text":"الفاتح · التفاصيل والإعدادات","kind":"title1","maxW":3160},
 "n3":{"x":0,"y":3980,"text":"الداكن · الشاشات الرئيسية","kind":"title1","maxW":3160},
 "n4":{"x":0,"y":5080,"text":"الداكن · التفاصيل والإعدادات","kind":"title1","maxW":3160},
 "n5":{"x":0,"y":6380,"text":"الشاشة القابلة للطي · فاتح","kind":"title1","maxW":6440},
 "n6":{"x":0,"y":7480,"text":"الشاشة القابلة للطي · داكن","kind":"title1","maxW":6440},
 "n7":{"x":0,"y":8680,"text":"التطبيقات المصغرة · كل الأحجام","kind":"title1","maxW":2720},
}
doc={"v":3,"createdOnFiles":{"v":1,"at":"2026-12-05T09:00:00Z"},"title":"أهلّة · إعادة تصميم كل الشاشات","launch":{"view":"canvas"},"pages":[],"boards":B,"order":order,"notes":notes,"designSystems":[]}
json.dump(doc,open('../canvas.json','w'),ensure_ascii=False,indent=1)
print(len(B))
