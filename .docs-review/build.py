from pathlib import Path
from docx import Document
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.opc.constants import RELATIONSHIP_TYPE as RT
from docx.shared import Inches, Pt, RGBColor
from PIL import Image, ImageDraw, ImageFont, ImageOps
from zipfile import ZipFile
import re

DOCS=Path("docs")
ASSETS=DOCS/"assets"
REVIEW=Path(".docs-review")
ROOT="https://github.com/Sundaram04/event-booking-platform"
LIVE="https://sundaram04.github.io/event-booking-platform/"
SOURCE=f"{ROOT}/blob/master"
RUNS=f"{ROOT}/actions/workflows/pages.yml"
CORE="backend/core-service/src/main/java/com/eventbooking/event_booking_platform"
FONT="/usr/share/fonts/truetype/dejavu/DejaVuSans"

def typeface(size,bold=False):
    return ImageFont.truetype(FONT+("-Bold.ttf" if bold else ".ttf"),size)

def graphics():
    width,height=1200,320
    photo=Image.open("frontend/public/images/music.jpg").convert("RGB")
    canvas=Image.new("RGB",(width,height),"#17122e")
    canvas.paste(ImageOps.fit(photo,(770,height),centering=(.57,.54)),(430,0))
    shade=Image.new("RGBA",(width,height))
    g=ImageDraw.Draw(shade)
    for x in range(width):
        t=max(0,min(1,(x-430)/420))
        g.line((x,0,x,height),fill=(23,18,46,round(255-203*t)))
    canvas=Image.alpha_composite(canvas.convert("RGBA"),shade).convert("RGB")
    g=ImageDraw.Draw(canvas)
    g.rounded_rectangle((57,48,100,91),radius=11,fill="#735df2")
    g.line((70,78,86,62,77,62),width=3,fill="white")
    g.line((86,62,86,71),width=3,fill="white")
    g.text((115,59),"EVENT BOOKING PLATFORM",font=typeface(22,True),fill="#dbcfff")
    g.text((52,103),"Eventline.",font=typeface(90,True),fill="white")
    g.text((60,230),"Discover events. Reserve seats. Manage listings.",font=typeface(25),fill="#ede6ff")
    canvas.save(ASSETS/"eventline-cover.jpg",quality=86,optimize=True)

    diagram=Image.new("RGB",(1200,467),"white")
    d=ImageDraw.Draw(diagram)
    for panel,title,color in [((8,7,1192,155),"GITHUB PAGES DEMO","#f7f3ff"),((8,169,1192,460),"FULL-STACK APP","#f5f7fd")]:
        d.rounded_rectangle(panel,radius=19,fill=color)
        d.text((26,panel[1]+10),title,font=typeface(20,True),fill="#51378f")
    def box(x0,y,x1,title,detail):
        d.rounded_rectangle((x0,y,x1,y+85),radius=13,fill="white",outline="#cfc0ee",width=2)
        d.text(((x0+x1)/2,y+28),title,font=typeface(23,True),fill="#1f1832",anchor="mm")
        d.text(((x0+x1)/2,y+59),detail,font=typeface(17),fill="#51486a",anchor="mm")
    def arrow(start,end):
        from math import atan2,cos,sin
        angle=atan2(end[1]-start[1],end[0]-start[0])
        d.line((start,end),fill="#6854aa",width=4)
        d.polygon([end,*[(end[0]-13*cos(angle+a),end[1]-13*sin(angle+a)) for a in (-.52,.52)]],fill="#6854aa")
    box(89,55,390,"React demo","Static GitHub Pages bundle")
    box(540,55,864,"Browser storage","Sample listings and tickets")
    for x0,x1,title,detail in [(28,254,"React app","Vite or API origin"),(328,564,"API Gateway","Spring Cloud"),(637,869,"Core API","Spring Boot"),(947,1172,"PostgreSQL","Accounts, events, tickets")]:
        box(x0,220,x1,title,detail)
    box(637,353,869,"Kafka","Booking events")
    box(947,353,1172,"User Service","Account status")
    for p,q in [((390,97),(539,97)),((255,263),(326,263)),((565,263),(635,263)),((870,263),(945,263)),((753,306),(753,351)),((870,286),(945,367)),((1059,352),(1059,307))]:
        arrow(p,q)
    diagram.save(REVIEW/"topology.png")

def tag(name,**attrs):
    t=OxmlElement("w:"+name)
    for key,val in attrs.items(): t.set(qn("w:"+key),str(val))
    return t

def start(title,subtitle):
    doc=Document()
    doc.core_properties.title=title
    doc.core_properties.author="Sundaram Pandey"
    doc.core_properties.subject="Eventline project documentation"
    sec=doc.sections[0]
    sec.page_width,sec.page_height=Inches(8.5), Inches(11)
    sec.top_margin=sec.bottom_margin=sec.left_margin=sec.right_margin=Inches(1)
    sec.header_distance=sec.footer_distance=Inches(.5)
    sec.header.paragraphs[0].text="EVENTLINE"
    p=sec.footer.paragraphs[0]
    p.alignment=1
    p._p.append(tag("fldSimple",instr="PAGE"))
    for name,size in [("Normal",12),("Title",19),("Subtitle",12),("Heading 1",15),("Heading 2",12),("Header",10),("Footer",10),("Caption",10),("List Bullet",12),("List Number",12)]:
        s=doc.styles[name]
        s.font.name="Times New Roman"
        s.font.size=Pt(size)
        s.font.color.rgb=RGBColor.from_string("19152A")
        for attr in ("asciiTheme","hAnsiTheme","eastAsiaTheme","cstheme"):
            s.element.get_or_add_rPr().rFonts.attrib.pop(qn("w:"+attr),None)
    base=doc.styles["Normal"].paragraph_format
    base.line_spacing=1.08; base.space_after=Pt(6)
    doc.styles["Title"].font.bold=True
    doc.styles["Title"].paragraph_format.space_after=Pt(5)
    for border in doc.styles["Title"].element.xpath("./w:pPr/w:pBdr/w:bottom"):
        border.set(qn("w:val"),"nil")
    for name in ("Heading 1","Heading 2"):
        s=doc.styles[name]
        s.font.bold=True
        s.paragraph_format.space_before=Pt(10)
        s.paragraph_format.space_after=Pt(4)
        s.paragraph_format.keep_with_next=True
    doc.styles["Header"].font.bold=True
    doc.styles["Header"].font.color.rgb=RGBColor.from_string("51378F")
    doc.add_paragraph(title,"Title")
    doc.add_paragraph(subtitle,"Subtitle")
    return doc

def links(doc,*items):
    p=doc.add_paragraph()
    p.paragraph_format.space_after=Pt(4)
    for i,(label,url) in enumerate(items):
        if i: p.add_run("   ")
        a=tag("hyperlink")
        a.set(qn("r:id"),p.part.relate_to(url,RT.HYPERLINK,is_external=True))
        run=tag("r")
        rpr=tag("rPr")
        rpr.append(tag("color",val="51378F"))
        rpr.append(tag("u",val="single"))
        rpr.append(tag("sz",val="22"))
        run.append(rpr)
        t=tag("t")
        t.text=label
        run.append(t)
        a.append(run)
        p._p.append(a)

def table(doc, headings, values, widths):
    t=doc.add_table(rows=1,cols=len(headings))
    t.autofit=False
    t.style="Table Grid"
    for c,w in zip(t.columns,widths): c.width=Inches(w)
    bounds=tag("tblBorders")
    for edge in ("top","left","bottom","right","insideH","insideV"):
        bounds.append(tag(edge, val="single", sz=5, color="D9D9D9"))
    t._tbl.tblPr.append(bounds)
    pad=tag("tblCellMar")
    for where,value in (("top",70),("start",110),("bottom",70),("end",110)):
        pad.append(tag(where,w=value,type="dxa"))
    t._tbl.tblPr.append(pad)
    for i,row in enumerate([headings,*values]):
        cells=t.rows[0].cells if i==0 else t.add_row().cells
        trPr=cells[0]._tc.getparent().get_or_add_trPr()
        trPr.append(tag("cantSplit"))
        if i==0: trPr.append(tag("tblHeader"))
        for c,v,w in zip(cells,row,widths):
            c.width=Inches(w)
            c.vertical_alignment=1 if i==0 else 0
            if i==0 or i%2==0: c._tc.get_or_add_tcPr().append(tag("shd",fill="EDE6FA" if i==0 else "FBF9FE"))
            p=c.paragraphs[0]
            p.paragraph_format.space_after=Pt(0)
            p.paragraph_format.line_spacing=1.06
            if i==0: p.paragraph_format.keep_with_next=True
            r=p.add_run(v)
            r.bold=i==0
            r.font.size=Pt(11)

def items(doc, values, style):
    for text in values: doc.add_paragraph(text,style)

def commands(doc,*lines):
    for line in lines:
        p=doc.add_paragraph()
        p.paragraph_format.space_after=Pt(3)
        p.add_run(line).font.size=Pt(11)

def architecture():
    d=start("Eventline Architecture","Runtime boundaries, booking consistency, and role enforcement")
    d.add_paragraph("One React codebase powers the public demo and full-stack app. The Pages demo stores fictional listings and tickets in the browser. The full stack uses Spring services and PostgreSQL for account, catalog, and booking data.")
    d.add_heading("Runtime boundaries",1)
    fig=d.add_picture(str(REVIEW/"topology.png"),width=Inches(6.5))
    fig._inline.docPr.set("descr","The Pages demo uses browser storage. The full stack routes React through Spring Cloud Gateway to Core, which uses PostgreSQL, User Service, and Kafka.")
    d.paragraphs[-1].paragraph_format.keep_with_next=True
    d.add_paragraph("Figure 1. The public demo and API-backed runtime.","Caption")
    table(d,("Component","Responsibility"),[
      ("React frontend","Discovery, sign-in, ticket history, and role workspaces."),
      ("Spring Cloud Gateway","Routes the event, account, booking, and admin APIs."),
      ("Spring Boot Core","Applies booking, role, ownership, and visibility rules."),
      ("User Service","Reads the shared account table for account-status checks."),
      ("PostgreSQL and Kafka","PostgreSQL stores accounts, events, tickets, and replay records. Kafka carries booking-created events.")
    ],[1.7,4.8])
    links(d,("Gateway routes",f"{SOURCE}/backend/api-gateway/src/main/resources/application.yaml"),("Compose stack",f"{SOURCE}/backend/core-service/docker-compose.yml"))
    d.add_page_break()
    d.add_heading("The booking write path",1)
    items(d,[
      "The attendee submits a seat quantity and an idempotency key. Core identifies the caller from the token and claims the key using a fingerprint of the caller, event, and request body.",
      "Core checks account status through User Service and locks the PostgreSQL event row. It checks that the event is published and has enough seats.",
      "The booking transaction decrements availability and saves a confirmed ticket. The service publishes a booking-created event to Kafka.",
      "Core stores the response for replay. A matching completed retry returns the saved response. Reusing the key with different inputs is rejected."
    ],"List Number")
    links(d,("Booking endpoint",f"{SOURCE}/{CORE}/controller/BookingController.java"),("Booking service",f"{SOURCE}/{CORE}/service/BookingService.java"))
    d.add_heading("Authorization and data access",1)
    table(d,("Role","Server-side boundary"),[
      ("Attendee","Books published events. Ticket history is filtered to the signed-in account."),
      ("Organizer","Creates and manages owned listings. Capacity changes preserve seats already booked."),
      ("Admin","Changes listing visibility. The app records the latest reason, actor, and timestamp.")
    ],[1.35,5.15])
    d.add_paragraph("Spring Security enforces API roles and Core checks ownership. In the full-stack app, Core verifies the Google ID token before issuing an Eventline JWT. The provider subject identifies returning Google accounts.")
    d.add_heading("Recovery boundary",1)
    d.add_paragraph("Booking persistence, replay completion, and Kafka acknowledgement occur across separate write steps. An interruption after booking commit can leave an idempotency key claimed while its replay response is still pending.")
    links(d,("Authorization rules",f"{SOURCE}/{CORE}/config/SecurityConfig.java"))
    d.save(DOCS/"Eventline-Architecture.docx")

def demo():
    d=start("Eventline Demo Walkthrough","Book a seat, publish a listing, and check moderation")
    d.add_paragraph("Use one browser for the walkthrough. Switching roles retains listings and reservations saved in that browser.")
    links(d,("Open the live sign-in page",f"{LIVE}#/login"))
    d.add_heading("Demo accounts",1)
    table(d,("Role","Email","Demo password"),[
      ("Attendee","attendee@eventline.example","EventlineAttendee!27"),
      ("Organizer","organizer@eventline.example","EventlineOrganizer!27"),
      ("Admin","admin@eventline.example","EventlineAdmin!27")
    ],[1.2,2.65,2.65])
    d.add_paragraph("The sign-in page has a button to fill each role’s fictional credentials.")
    d.add_heading("A three-role walkthrough",1)
    items(d,[
      "Attendee. Find Echoes Music Festival in Explore. Select two seats, confirm the booking, and reload My tickets to see the reservation persisted.",
      "Organizer. Sign out and sign in as Organizer. Publish an event with a future date and positive capacity. Find the new listing in Explore.",
      "Admin. Sign out and sign in as Admin. Unpublish the listing with a reason. Search for the title in Explore and confirm it is hidden."
    ],"List Number")
    d.add_heading("What to verify",1)
    items(d,[
      "Inventory. Compare the seat count before and after the demo booking.",
      "Access. Sign in as Attendee and open the admin route to see the role-access message.",
      "Moderation. Admin retains the latest reason. Re-publishing restores the listing."
    ],"List Bullet")
    links(d,("GitHub Pages workflow runs",RUNS))
    d.save(DOCS/"Eventline-Demo-Walkthrough.docx")

def development():
    d=start("Eventline Development and Release","Local setup, configuration, and deployment checks")
    d.add_paragraph("Use Node.js 24 for the frontend. Docker Compose runs the Java services, PostgreSQL, and Kafka. Native backend development uses Java 26 and Maven.")
    d.add_heading("Run the browser demo",1)
    commands(d,"cd frontend","npm ci","npm run dev -- --mode pages")
    d.add_paragraph("Open the Eventline path reported by Vite and choose a demo role.")
    d.add_heading("Run the full stack",1)
    commands(d,"docker compose -f backend/core-service/docker-compose.yml up -d --build","cd frontend","npm ci","npm run dev")
    d.add_paragraph("Vite forwards API calls to the local gateway on port 8080. Check GET /api/v1/events through the gateway before opening the Vite URL.")
    d.add_heading("Seed local test roles",1)
    d.add_paragraph("For a disposable database, set EVENTLINE_PROFILES=demo-accounts for Compose or SPRING_PROFILES_ACTIVE=demo-accounts for Core. The profile seeds the documented accounts if they are absent. Use the standard profile in shared environments.")
    links(d,("Compose definitions",f"{SOURCE}/backend/core-service/docker-compose.yml"),("Demo account seeding",f"{SOURCE}/{CORE}/config/DemoAccounts.java"))
    d.add_heading("Enable Google sign-in",1)
    d.add_paragraph("Set GOOGLE_CLIENT_ID to a Google Web OAuth client ID that authorizes the frontend origin. Add http://localhost:5173 for default Vite development. Use the development proxy or a shared frontend and API origin. Add the Google account as an OAuth test user when required by the consent configuration.")
    links(d,("Google Identity Services setup","https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid"))
    d.add_page_break()
    d.add_heading("Verify before publishing",1)
    d.add_paragraph("Run the frontend checks and preview the Pages build.")
    commands(d,"npm run lint","npm test","npm run build -- --mode pages","npm run preview -- --mode pages")
    d.add_paragraph("Sign in as each role in the preview and repeat the booking and moderation walkthrough. Check that the repository base path and hash routes load.")
    d.add_heading("Publish with GitHub Pages",1)
    d.add_paragraph("GitHub Actions builds the demo on pull requests and pushes targeting master. A successful push to master publishes the Pages artifact. GitHub Actions is the repository’s Pages source.")
    links(d,("Pages workflow",f"{SOURCE}/.github/workflows/pages.yml"),("Workflow runs",RUNS),("Live sign-in",f"{LIVE}#/login"))
    d.add_heading("Quick troubleshooting",1)
    table(d,("Symptom","First check"),[
      ("The demo opens at the wrong path.","Use pages mode, the repository base path, and the expected hash route."),
      ("Local sign-in is unavailable.","Check the gateway and Core logs. Confirm the Vite proxy reaches port 8080."),
      ("The Google button is absent.","Check GOOGLE_CLIENT_ID on Core and open the frontend in full-stack mode."),
      ("A new listing is missing from Explore.","Check listing visibility and current filters. Refresh the catalog after switching roles.")
    ],[2.15,4.35])
    d.save(DOCS/"Eventline-Development-and-Release.docx")

ASSETS.mkdir(parents=True,exist_ok=True)
REVIEW.mkdir(exist_ok=True)
graphics()
for build in (architecture,demo,development):
    build()
for path in sorted(DOCS.glob("*.docx")):
    with ZipFile(path) as archive:
        assert archive.testzip() is None, path
    doc=Document(path)
    assert len([p for p in doc.paragraphs if p.style.name.startswith("Heading")]) >= 3
    assert any(r.is_external for r in doc.part.rels.values())
    print(path.name)
for md in (Path("README.md"),DOCS/"README.md"):
    for target in re.findall(r'\]\(([^)\s]+)\)',md.read_text(encoding="utf8")):
        if not target.startswith(("https://","#")):
            assert (md.parent / target).exists(), (md,target)
