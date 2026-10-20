from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.section import WD_SECTION
from docx.enum.style import WD_STYLE_TYPE
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.enum.dml import MSO_THEME_COLOR_INDEX
from pathlib import Path


OUT = Path(r"C:\Users\lsg02\Documents\Codex\2026-10-16\prd-srs\outputs\간판_한국어_학습앱_PRD_SRS.docx")
OUT.parent.mkdir(parents=True, exist_ok=True)

NAVY = "17365D"
BLUE = "2F75B5"
PALE_BLUE = "EAF2F8"
PALE_GRAY = "F4F6F7"
MID_GRAY = "666666"
LIGHT_BORDER = "D9D9D9"
BLACK = "000000"
WHITE = "FFFFFF"


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=110, start=120, bottom=110, end=120):
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for m, v in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{m}"))
        if node is None:
            node = OxmlElement(f"w:{m}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")


def set_cell_borders(cell, color=LIGHT_BORDER, size="6"):
    tc_pr = cell._tc.get_or_add_tcPr()
    borders = tc_pr.first_child_found_in("w:tcBorders")
    if borders is None:
        borders = OxmlElement("w:tcBorders")
        tc_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = f"w:{edge}"
        el = borders.find(qn(tag))
        if el is None:
            el = OxmlElement(tag)
            borders.append(el)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), size)
        el.set(qn("w:color"), color)


def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def keep_with_next(paragraph):
    p_pr = paragraph._p.get_or_add_pPr()
    keep = OxmlElement("w:keepNext")
    p_pr.append(keep)


def set_repeat_font(run, name="Malgun Gothic"):
    run.font.name = name
    r_pr = run._element.get_or_add_rPr()
    r_fonts = r_pr.rFonts
    if r_fonts is None:
        r_fonts = OxmlElement("w:rFonts")
        r_pr.insert(0, r_fonts)
    for attr in ("ascii", "hAnsi", "eastAsia"):
        r_fonts.set(qn(f"w:{attr}"), name)


def add_page_number(paragraph):
    paragraph.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = paragraph.add_run()
    fld_char1 = OxmlElement("w:fldChar")
    fld_char1.set(qn("w:fldCharType"), "begin")
    instr_text = OxmlElement("w:instrText")
    instr_text.set(qn("xml:space"), "preserve")
    instr_text.text = " PAGE "
    fld_char2 = OxmlElement("w:fldChar")
    fld_char2.set(qn("w:fldCharType"), "end")
    run._r.extend([fld_char1, instr_text, fld_char2])
    set_repeat_font(run)
    run.font.size = Pt(9)
    run.font.color.rgb = RGBColor.from_string(MID_GRAY)


doc = Document()
sec = doc.sections[0]
sec.page_width = Inches(8.5)
sec.page_height = Inches(11)
sec.top_margin = Inches(0.72)
sec.bottom_margin = Inches(0.7)
sec.left_margin = Inches(0.78)
sec.right_margin = Inches(0.78)

styles = doc.styles
normal = styles["Normal"]
normal.font.name = "Malgun Gothic"
normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
normal.font.size = Pt(10.7)
normal.font.color.rgb = RGBColor.from_string(BLACK)
normal.paragraph_format.space_after = Pt(6)
normal.paragraph_format.line_spacing = 1.18

title_style = styles["Title"]
title_style.font.name = "Malgun Gothic"
title_style._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
title_style.font.size = Pt(29)
title_style.font.bold = True
title_style.font.color.rgb = RGBColor.from_string(BLACK)
title_style.paragraph_format.space_after = Pt(16)
# Remove the built-in Word Title border so the cover relies on typography and whitespace.
title_p_pr = title_style._element.get_or_add_pPr()
title_border = title_p_pr.find(qn("w:pBdr"))
if title_border is not None:
    title_p_pr.remove(title_border)

for style_name, size, before, after in [
    ("Heading 1", 18, 18, 9),
    ("Heading 2", 13.5, 14, 6),
    ("Heading 3", 11.5, 10, 4),
]:
    st = styles[style_name]
    st.font.name = "Malgun Gothic"
    st._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
    st.font.size = Pt(size)
    st.font.bold = True
    st.font.color.rgb = RGBColor.from_string(BLACK)
    st.paragraph_format.space_before = Pt(before)
    st.paragraph_format.space_after = Pt(after)
    st.paragraph_format.keep_with_next = True

if "Document Meta" not in styles:
    meta = styles.add_style("Document Meta", WD_STYLE_TYPE.PARAGRAPH)
else:
    meta = styles["Document Meta"]
meta.font.name = "Malgun Gothic"
meta._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
meta.font.size = Pt(10)
meta.font.color.rgb = RGBColor.from_string(MID_GRAY)
meta.paragraph_format.space_after = Pt(4)

if "Small Note" not in styles:
    note = styles.add_style("Small Note", WD_STYLE_TYPE.PARAGRAPH)
else:
    note = styles["Small Note"]
note.font.name = "Malgun Gothic"
note._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
note.font.size = Pt(9.2)
note.font.color.rgb = RGBColor.from_string(MID_GRAY)
note.paragraph_format.space_after = Pt(6)
note.paragraph_format.line_spacing = 1.12

footer = sec.footer
footer_p = footer.paragraphs[0]
footer_p.text = ""
footer_p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
for r in footer_p.runs:
    set_repeat_font(r)
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor.from_string(MID_GRAY)
add_page_number(footer_p)


def p(text="", style=None, bold_lead=None, align=None, keep=False):
    para = doc.add_paragraph(style=style)
    if bold_lead and text.startswith(bold_lead):
        r1 = para.add_run(bold_lead)
        r1.bold = True
        set_repeat_font(r1)
        r2 = para.add_run(text[len(bold_lead):])
        set_repeat_font(r2)
    else:
        r = para.add_run(text)
        set_repeat_font(r)
    if align is not None:
        para.alignment = align
    if keep:
        keep_with_next(para)
    return para


def bullets(items, level=0):
    for item in items:
        para = doc.add_paragraph()
        para.paragraph_format.left_indent = Inches(0.27 + 0.22 * level)
        para.paragraph_format.first_line_indent = Inches(-0.18)
        para.paragraph_format.space_before = Pt(0)
        para.paragraph_format.space_after = Pt(7)
        para.paragraph_format.line_spacing = 1.15
        run = para.add_run("•  " + item)
        set_repeat_font(run)
        run.font.size = Pt(10.4)


def numbered(items):
    for idx, item in enumerate(items, start=1):
        para = doc.add_paragraph()
        para.paragraph_format.left_indent = Inches(0.32)
        para.paragraph_format.first_line_indent = Inches(-0.24)
        para.paragraph_format.space_before = Pt(0)
        para.paragraph_format.space_after = Pt(4)
        para.paragraph_format.line_spacing = 1.15
        run = para.add_run(f"{idx}.  {item}")
        set_repeat_font(run)
        run.font.size = Pt(10.4)


def table(headers, rows, widths=None, font_size=9.2, aligns=None):
    tbl = doc.add_table(rows=1, cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    hdr = tbl.rows[0]
    set_repeat_table_header(hdr)
    for i, text in enumerate(headers):
        cell = hdr.cells[i]
        if widths:
            cell.width = Inches(widths[i])
        set_cell_shading(cell, NAVY)
        set_cell_borders(cell)
        set_cell_margins(cell, 120, 120, 120, 120)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        para = cell.paragraphs[0]
        para.alignment = WD_ALIGN_PARAGRAPH.CENTER
        para.paragraph_format.space_after = Pt(0)
        run = para.add_run(str(text))
        set_repeat_font(run)
        run.bold = True
        run.font.size = Pt(font_size)
        run.font.color.rgb = RGBColor.from_string(WHITE)
    for ridx, row in enumerate(rows):
        added_row = tbl.add_row()
        tr_pr = added_row._tr.get_or_add_trPr()
        cant_split = OxmlElement("w:cantSplit")
        tr_pr.append(cant_split)
        cells = added_row.cells
        for i, value in enumerate(row):
            cell = cells[i]
            if widths:
                cell.width = Inches(widths[i])
            set_cell_borders(cell)
            set_cell_margins(cell)
            if ridx % 2 == 1:
                set_cell_shading(cell, PALE_BLUE)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            para = cell.paragraphs[0]
            para.paragraph_format.space_after = Pt(0)
            para.paragraph_format.line_spacing = 1.08
            if aligns and aligns[i] == "center":
                para.alignment = WD_ALIGN_PARAGRAPH.CENTER
            run = para.add_run(str(value))
            set_repeat_font(run)
            run.font.size = Pt(font_size)
    doc.add_paragraph().paragraph_format.space_after = Pt(1)
    return tbl


def h1(text):
    return doc.add_paragraph(text, style="Heading 1")


def h2(text):
    return doc.add_paragraph(text, style="Heading 2")


def h3(text):
    return doc.add_paragraph(text, style="Heading 3")


# Cover
doc.add_paragraph().paragraph_format.space_after = Pt(32)
tp = doc.add_paragraph(style="Title")
tp.alignment = WD_ALIGN_PARAGRAPH.LEFT
tr = tp.add_run("간판으로 배우는 한국어 모바일 앱\n통합 제품 요구사항 및 소프트웨어 요구사항")
set_repeat_font(tr)
tr.font.size = Pt(29)
tr.font.bold = True
tr.font.color.rgb = RGBColor.from_string(BLACK)

sp = doc.add_paragraph()
sp.paragraph_format.space_after = Pt(28)
sr = sp.add_run("제품명 가칭  SignSwipe Korea")
set_repeat_font(sr)
sr.font.size = Pt(14)
sr.font.bold = True
sr.font.color.rgb = RGBColor.from_string(BLACK)

for line in [
    "문서 버전  1.0",
    "작성일  2026년 10월 16일",
    "문서 상태  초기 제품 정의 및 MVP 개발 기준",
    "대상 독자  제품 기획 디자인 모바일 개발 백엔드 콘텐츠 운영 QA",
]:
    p(line, style="Document Meta")

doc.add_paragraph().paragraph_format.space_after = Pt(45)
p("이 문서는 한국을 방문했거나 방문할 외국인이 실제 간판을 통해 한국어를 익히는 모바일 앱의 제품 방향과 구현 기준을 하나로 정의한다. 핵심 경험은 간판 카드 한 장을 보고 오른쪽 또는 왼쪽으로 넘기는 짧은 학습이며, 사용자는 필요할 때 발음 뜻 문화 설명과 복습 기능을 이용한다.")
p("MVP는 한글을 대략 읽을 수 있는 초급 학습자를 대상으로 한다. 학습 세션은 1분 이내에 시작할 수 있어야 하며, 가입 없이도 기본 카드를 탐색할 수 있어야 한다.")

doc.add_page_break()

h1("문서 개요")
p("본 문서는 제품 요구사항 문서와 소프트웨어 요구사항 명세를 통합한다. 앞부분은 해결할 문제와 목표 사용자, 제품 범위, 성공 기준을 설명한다. 뒷부분은 화면, 기능, 데이터, 인터페이스, 품질, 보안, 테스트와 출시 조건을 정의한다.")

h2("문서 관리")
table(
    ["항목", "내용"],
    [
        ["제품", "SignSwipe Korea 가칭"],
        ["플랫폼", "iOS와 Android 모바일 앱"],
        ["MVP 언어", "앱 인터페이스와 설명은 영어 한국어 학습 콘텐츠는 한국어"],
        ["대상 출시 지역", "한국 방문 전과 방문 중 전 세계 사용자를 대상으로 배포"],
        ["요구사항 표기", "FR 기능 요구사항 NFR 비기능 요구사항 AC 인수 조건"],
        ["우선순위", "P0 출시 필수 P1 출시 후 우선 P2 향후 검토"],
    ],
    widths=[1.45, 5.35],
    aligns=["center", "left"],
)

h2("목차")
numbered([
    "제품 정의",
    "사용자와 사용 맥락",
    "제품 원칙과 범위",
    "핵심 사용자 경험",
    "정보 구조와 화면 요구사항",
    "기능 요구사항",
    "콘텐츠와 학습 설계",
    "데이터와 시스템 설계",
    "외부 인터페이스 요구사항",
    "비기능 요구사항",
    "분석 이벤트와 성공 지표",
    "테스트와 인수 기준",
    "출시 계획과 운영",
    "위험과 추후 결정",
])

h2("결정된 가정")
bullets([
    "MVP는 영어를 기본 설명 언어로 사용한다. 다국어 번역은 P1로 확장한다.",
    "핵심 카드는 운영자가 저작권과 정확성을 확인한 간판 이미지로 제공한다. 사용자가 직접 촬영한 간판 인식은 베타 기능으로 제한한다.",
    "오른쪽 스와이프는 알고 복습 제외 왼쪽 스와이프는 다시 보기로 정의한다. 버튼을 함께 제공해 동작 의미를 학습시키고 접근성을 보장한다.",
    "계정은 선택 사항이다. 기기 내에서 학습을 시작할 수 있고 계정 연결 시 여러 기기 간 진도 동기화를 제공한다.",
    "위치 권한은 필수가 아니다. 지역별 덱은 사용자가 직접 선택할 수 있다.",
])

h1("1 제품 정의")
h2("1 1 문제")
p("한국을 처음 방문하는 외국인은 한글을 읽을 수 있어도 간판에 쓰인 축약어, 외래어, 업종 표현, 메뉴 용어와 맥락을 빠르게 이해하기 어렵다. 기존 학습 앱의 문장과 단어는 실제 거리에서 마주치는 표현과 차이가 있으며, 여행 중에는 긴 강의보다 짧고 즉시 쓸 수 있는 학습이 필요하다.")

h2("1 2 제품 제안")
p("앱은 실제 한국 간판 사진을 카드로 제시한다. 사용자는 먼저 간판을 읽고 의미를 추측한 다음 카드를 탭해 발음, 뜻, 단어 분해와 짧은 문화 설명을 확인한다. 오른쪽으로 넘기면 아는 카드로 처리하고, 왼쪽으로 넘기면 복습 목록에 넣는다. 이 상호작용은 한 손으로 빠르게 반복할 수 있어야 한다.")

h2("1 3 제품 목표")
table(
    ["목표", "판단 기준"],
    [
        ["실전 인식력", "사용자가 여행 중 자주 보는 간판 유형과 핵심 표현을 알아본다"],
        ["짧은 학습", "앱 실행 후 10초 이내 첫 카드를 보고 3분 안에 한 세션을 마칠 수 있다"],
        ["반복 학습", "모르는 카드는 자동으로 복습 덱에 쌓이고 이후 세션에 다시 등장한다"],
        ["낮은 진입 장벽", "가입과 위치 권한 없이 기본 학습을 시작할 수 있다"],
        ["안전한 콘텐츠", "간판 이미지의 출처와 개인정보를 검수하고 부적절한 콘텐츠를 차단한다"],
    ], widths=[1.65, 5.15], aligns=["center", "left"])

h2("1 4 비목표")
bullets([
    "완전한 한국어 문법 과정이나 TOPIK 대비 과정을 제공하지 않는다.",
    "실시간 통역 또는 길찾기 앱을 대체하지 않는다.",
    "MVP에서 사용자가 공개 피드에 사진을 게시하거나 서로 메시지를 보내는 소셜 기능을 제공하지 않는다.",
    "모든 간판을 완벽하게 인식한다고 보장하지 않는다.",
    "상점의 영업 여부 가격 메뉴 정보를 실시간으로 보증하지 않는다.",
])

h2("1 5 성공 지표")
p("아래 수치는 제품 가설을 검증하기 위한 초기 목표다. 출시 전 내부 베타 기준선을 확보한 뒤 확정한다.")
table(
    ["지표", "MVP 목표", "측정 방법"],
    [
        ["첫 학습 완료율", "설치 또는 첫 실행 사용자의 60퍼센트 이상", "첫 카드 노출 대비 10장 세션 완료"],
        ["다음 날 재방문율", "25퍼센트 이상", "첫 학습 다음 날 학습 이벤트 발생"],
        ["7일 복습 사용률", "활성 사용자의 35퍼센트 이상", "7일 내 복습 덱 1회 이상 실행"],
        ["카드 응답 시간", "중앙값 8초 이하", "카드 노출부터 스와이프까지"],
        ["콘텐츠 오류 신고율", "노출 1000회당 3건 이하", "오역 오분류 이미지 문제 신고"],
        ["충돌 없는 세션", "99점 5퍼센트 이상", "모바일 충돌 분석 도구"],
    ], widths=[1.55, 1.55, 3.7], font_size=8.8, aligns=["left", "center", "left"])

h1("2 사용자와 사용 맥락")
h2("2 1 핵심 사용자")
table(
    ["사용자", "상황", "필요"],
    [
        ["방문 예정 학습자", "출국 전 1주에서 8주 동안 틈새 시간에 준비", "자주 보게 될 간판과 표현을 미리 익힘"],
        ["한국 체류 여행자", "이동 중 대중교통 카페 숙소에서 짧게 사용", "방금 본 표현을 확인하고 빠르게 복습"],
        ["단기 거주자", "교환학생 워킹홀리데이 출장 등 수주에서 수개월 체류", "지역과 생활 업종 중심 어휘를 축적"],
    ], widths=[1.45, 2.45, 2.9], aligns=["center", "left", "left"])

h2("2 2 사전 능력")
bullets([
    "가나다와 기본 받침을 대략 읽을 수 있다.",
    "한국어 어휘량은 제한적이며 문법 지식은 필수가 아니다.",
    "영어로 된 짧고 단순한 설명을 이해할 수 있다.",
    "스마트폰의 카드형 피드와 스와이프 동작에 익숙하거나 버튼으로 대체할 수 있다.",
])

h2("2 3 대표 사용자 이야기")
table(
    ["ID", "사용자 이야기", "완료 조건"],
    [
        ["US 01", "방문 전 학습자로서 음식점 간판 덱을 골라 한국에서 식당을 더 쉽게 알아보고 싶다", "덱 선택 후 10장 세션을 시작하고 완료할 수 있다"],
        ["US 02", "여행자로서 모르는 간판을 왼쪽으로 넘겨 나중에 다시 보고 싶다", "카드가 복습 덱에 즉시 저장되고 이후 재출제된다"],
        ["US 03", "초급 학습자로서 간판의 실제 발음을 듣고 싶다", "오디오 버튼으로 표준 발음을 재생하고 속도를 낮출 수 있다"],
        ["US 04", "현지에서 본 간판을 촬영해 뜻을 확인하고 싶다", "인식 결과와 불확실성 안내가 표시되고 저장 여부를 선택할 수 있다"],
        ["US 05", "개인정보를 제공하고 싶지 않은 사용자로서 계정 없이 학습하고 싶다", "온보딩을 건너뛰고 기본 덱을 사용할 수 있다"],
    ], widths=[0.75, 3.65, 2.4], font_size=8.8, aligns=["center", "left", "left"])

h1("3 제품 원칙과 범위")
h2("3 1 제품 원칙")
numbered([
    "사진이 먼저다. 카드 전면은 실제 간판이 중심이며 설명은 사용자가 요청할 때 나타난다.",
    "한 손으로 끝낸다. 탭과 좌우 스와이프만으로 핵심 세션을 완료한다.",
    "모른다는 선택을 편하게 만든다. 왼쪽 스와이프는 실패가 아니라 개인화 신호다.",
    "해석 근거를 보여준다. 단어 분해와 발음, 자연스러운 뜻을 함께 제공한다.",
    "여행 중 제약을 고려한다. 느린 네트워크와 제한된 데이터에서도 기본 덱을 사용할 수 있게 한다.",
])

h2("3 2 MVP 범위")
table(
    ["영역", "MVP P0", "후속 P1 P2"],
    [
        ["학습", "간판 카드 덱 스와이프 뜻 공개 발음 복습", "간격 반복 난이도 적응 퀴즈 변형"],
        ["콘텐츠", "음식 카페 교통 쇼핑 편의 의료 숙박 기본 생활", "지역 축제 계절별 덱 사용자 추천"],
        ["촬영", "제한 베타 OCR 번역 결과 저장 전 확인", "실시간 카메라 오버레이 다중 간판 탐지"],
        ["계정", "게스트 모드 선택 계정 진도 동기화", "소셜 로그인 추가 가족 또는 그룹 공유"],
        ["언어", "영어 설명", "일본어 중국어 스페인어 등"],
        ["오프라인", "선택한 기본 덱과 오디오 캐시", "지역 패키지 일괄 다운로드"],
        ["운영", "관리자 콘텐츠 등록 검수 공개 신고 처리", "자동 품질 점수와 기여자 워크플로"],
    ], widths=[1.1, 2.85, 2.85], font_size=8.6, aligns=["center", "left", "left"])

h2("3 3 우선순위 기준")
p("P0는 핵심 학습 루프를 안전하게 제공하는 데 필수인 요구사항이다. P1은 초기 사용자 행동과 운영 데이터를 확보한 뒤 1차 확장에 포함한다. P2는 제품 시장 적합성 검증 후 비용과 위험을 평가한다.")

h1("4 핵심 사용자 경험")
h2("4 1 기본 학습 흐름")
numbered([
    "사용자는 홈에서 추천 덱 또는 업종 덱을 선택한다.",
    "앱은 간판 사진과 짧은 질문을 카드 전면에 표시한다.",
    "사용자는 간판을 읽고 필요하면 카드를 탭해 정답 영역을 연다.",
    "정답 영역에는 한국어 표기, 로마자 표기, 발음 오디오, 자연스러운 영어 뜻, 단어 분해와 사용 맥락이 표시된다.",
    "오른쪽 스와이프 또는 알고 있어요 버튼은 카드를 학습 완료로 기록한다.",
    "왼쪽 스와이프 또는 다시 볼래요 버튼은 카드를 복습 대상으로 기록한다.",
    "10장을 처리하면 세션 결과와 복습 예정 카드 수를 표시한다.",
])

h2("4 2 스와이프 규칙")
table(
    ["동작", "의미", "시각 피드백", "데이터 처리"],
    [
        ["오른쪽", "알고 있어요", "파란색 라벨과 가벼운 진동", "known 응답과 응답 시간을 기록"],
        ["왼쪽", "다시 볼래요", "주황색 라벨과 가벼운 진동", "review 응답과 복습 일정을 기록"],
        ["위쪽", "사용하지 않음", "없음", "MVP 제스처 충돌 방지를 위해 예약"],
        ["탭", "정답 보기 또는 숨기기", "카드 뒷면 또는 하단 패널 전환", "answer_revealed 이벤트 기록"],
        ["버튼", "스와이프와 동일", "명확한 텍스트와 아이콘", "같은 응답 API 사용"],
    ], widths=[0.8, 1.25, 2.35, 2.4], font_size=8.6, aligns=["center", "center", "left", "left"])

h2("4 3 예외 흐름")
bullets([
    "네트워크가 끊기면 캐시된 카드로 세션을 계속하고 응답은 로컬 큐에 저장한다.",
    "오디오가 내려받아지지 않았으면 재생 버튼을 비활성화하고 짧은 상태 메시지를 표시한다.",
    "카드 이미지가 로드되지 않으면 같은 덱의 다음 카드를 제공하고 오류를 기록한다.",
    "촬영 인식 신뢰도가 낮으면 단일 정답처럼 보이지 않게 후보와 직접 수정 기능을 제공한다.",
    "사용자가 뒤로 가면 처리한 카드까지 저장하고 남은 장수와 이어하기 항목을 홈에 표시한다.",
])

h1("5 정보 구조와 화면 요구사항")
h2("5 1 전체 정보 구조")
p("하단 내비게이션은 학습, 복습, 촬영, 내 학습의 네 영역으로 구성한다. 설정은 내 학습 화면에서 진입한다. 게스트 사용자에게도 네 영역을 보여주되 동기화처럼 계정이 필요한 기능을 선택할 때만 가입을 안내한다.")

h2("5 2 화면 목록")
table(
    ["화면", "목적", "필수 요소"],
    [
        ["시작과 온보딩", "수준과 관심사를 최소 입력", "언어 수준 관심 업종 건너뛰기 권한 안내"],
        ["학습 홈", "세션을 바로 시작", "오늘의 추천 이어하기 업종 덱 지역 덱 다운로드 상태"],
        ["덱 상세", "학습 범위 확인", "설명 카드 수 예상 시간 난이도 다운로드 시작"],
        ["스와이프 학습", "핵심 카드 학습", "간판 이미지 진행률 오디오 정답 패널 좌우 버튼 신고"],
        ["세션 결과", "성과와 다음 행동 제시", "알고 있음 복습 대상 학습 시간 복습 시작 홈 이동"],
        ["복습", "모르는 카드를 다시 학습", "오늘의 복습 전체 저장 카드 필터"],
        ["간판 촬영", "현장 간판 이해", "카메라 갤러리 자르기 인식 결과 수정 저장 삭제"],
        ["내 학습", "진도와 설정 관리", "연속 학습 통계 저장 덱 계정 동기화 설정"],
        ["신고", "콘텐츠 문제 전달", "오역 이미지 개인정보 부적절 기타 세부 설명"],
    ], widths=[1.25, 1.9, 3.65], font_size=8.5, aligns=["center", "left", "left"])

h2("5 3 학습 카드 상세")
table(
    ["영역", "요구사항"],
    [
        ["상단", "현재 카드 번호와 전체 카드 수를 표시한다. 닫기와 신고 동작을 제공한다"],
        ["전면", "간판 사진이 화면의 주 시각 요소다. 사진 비율을 유지하고 중요한 글자가 잘리지 않게 한다"],
        ["질문", "What does this sign mean 같은 한 문장 안내를 표시한다"],
        ["정답", "한국어 원문 로마자 발음 자연스러운 뜻 단어 분해 문화 또는 사용 맥락을 표시한다"],
        ["오디오", "표준 속도와 느린 속도를 제공한다. 재생 상태를 시각적으로 표시한다"],
        ["하단", "다시 볼래요와 알고 있어요 버튼을 고정한다. 스와이프 중 해당 의미를 카드 위에 표시한다"],
    ], widths=[1.15, 5.65], aligns=["center", "left"])

h1("6 기능 요구사항")
h2("6 1 온보딩과 계정")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 001", "P0", "사용자는 가입 없이 앱을 시작할 수 있어야 한다", "건너뛰기 선택 후 2번 이하의 탭으로 홈에 도달한다"],
        ["FR 002", "P0", "앱은 사용자의 한국어 수준과 관심 업종을 선택적으로 저장해야 한다", "선택값이 추천 덱 순서에 반영되고 설정에서 변경된다"],
        ["FR 003", "P0", "위치와 알림 권한은 기능이 필요한 시점에 요청해야 한다", "첫 실행에서 일괄 요청하지 않으며 거부해도 학습 가능하다"],
        ["FR 004", "P0", "사용자는 이메일 또는 지원되는 인증 방식으로 계정을 연결할 수 있어야 한다", "게스트 진도가 계정에 병합되고 중복 응답이 발생하지 않는다"],
        ["FR 005", "P0", "사용자는 계정과 서버 데이터를 삭제할 수 있어야 한다", "설정에서 요청 후 확인 절차와 완료 상태가 제공된다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.2, aligns=["center", "center", "left", "left"])

h2("6 2 덱 탐색과 다운로드")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 010", "P0", "앱은 추천 덱과 업종별 덱을 표시해야 한다", "각 덱에 제목 설명 카드 수 난이도 예상 시간이 보인다"],
        ["FR 011", "P0", "사용자는 덱을 선택해 즉시 세션을 시작할 수 있어야 한다", "온라인 상태에서 선택 후 2초 이내 첫 카드 요청을 시작한다"],
        ["FR 012", "P0", "사용자는 덱을 오프라인용으로 저장하거나 삭제할 수 있어야 한다", "다운로드 진행률 용량 완료 실패 재시도를 표시한다"],
        ["FR 013", "P1", "앱은 지역별 덱을 제공해야 한다", "위치 권한 없이도 지역을 직접 선택할 수 있다"],
        ["FR 014", "P1", "사용자는 제목과 핵심 표현으로 덱을 검색할 수 있어야 한다", "부분 일치 결과가 관련도 순으로 표시된다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.2, aligns=["center", "center", "left", "left"])

h2("6 3 카드 학습")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 020", "P0", "앱은 카드 한 장을 전체 화면 중심으로 표시해야 한다", "사진과 핵심 텍스트가 작은 지원 화면에서도 겹치거나 잘리지 않는다"],
        ["FR 021", "P0", "사용자는 탭으로 정답을 열고 닫을 수 있어야 한다", "정답 상태 전환은 300밀리초 이내 시각 피드백을 시작한다"],
        ["FR 022", "P0", "사용자는 좌우 스와이프 또는 버튼으로 응답할 수 있어야 한다", "두 입력 방식이 같은 결과와 분석 이벤트를 생성한다"],
        ["FR 023", "P0", "앱은 한국어 원문과 발음 뜻 단어 분해 맥락을 표시해야 한다", "필수 콘텐츠 필드가 없는 카드는 공개할 수 없다"],
        ["FR 024", "P0", "앱은 발음 오디오를 제공해야 한다", "재생 일시 정지 재재생 느린 속도를 지원한다"],
        ["FR 025", "P0", "앱은 응답 직후 다음 카드를 표시하고 진행률을 갱신해야 한다", "정상 기기에서 전환 애니메이션이 끊기지 않는다"],
        ["FR 026", "P0", "세션 이탈 시 진도를 저장해야 한다", "재진입 시 이어하기 또는 처음부터 시작을 선택한다"],
        ["FR 027", "P1", "사용자는 직전 카드에 한해 응답을 취소할 수 있어야 한다", "실행 취소 후 진도와 복습 상태가 원복된다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.1, aligns=["center", "center", "left", "left"])

h2("6 4 복습과 진도")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 030", "P0", "왼쪽으로 넘긴 카드는 복습 덱에 추가해야 한다", "오프라인 응답도 연결 복구 후 서버와 일치한다"],
        ["FR 031", "P0", "사용자는 오늘의 복습 세션을 시작할 수 있어야 한다", "기한이 지난 카드가 먼저 나오고 같은 카드가 한 세션에 중복되지 않는다"],
        ["FR 032", "P0", "앱은 덱별 완료율과 누적 학습 수를 표시해야 한다", "통계가 응답 저장 후 즉시 또는 다음 동기화 후 갱신된다"],
        ["FR 033", "P1", "앱은 간단한 간격 반복 일정을 계산해야 한다", "연속 known 응답은 간격을 늘리고 review 응답은 간격을 줄인다"],
        ["FR 034", "P1", "사용자는 저장 카드를 업종과 지역으로 필터링할 수 있어야 한다", "복수 필터를 해제하면 전체 목록으로 돌아간다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.1, aligns=["center", "center", "left", "left"])

h2("6 5 카메라 인식 베타")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 040", "P1", "사용자는 카메라 또는 갤러리 이미지를 선택할 수 있어야 한다", "권한 거부 시 갤러리 또는 설정 안내를 제공한다"],
        ["FR 041", "P1", "앱은 사용자가 간판 영역을 자를 수 있게 해야 한다", "확대 이동 회전 재촬영이 가능하다"],
        ["FR 042", "P1", "서버는 이미지에서 한국어 텍스트 후보를 반환해야 한다", "후보별 신뢰도와 처리 상태를 반환한다"],
        ["FR 043", "P1", "앱은 인식 결과를 사용자가 수정할 수 있게 해야 한다", "수정 전후 값을 구분해 저장한다"],
        ["FR 044", "P1", "앱은 낮은 신뢰도를 명확히 알려야 한다", "임계값 미만 결과에 확인 필요 문구를 표시한다"],
        ["FR 045", "P1", "사용자는 결과와 이미지를 저장하거나 즉시 삭제할 수 있어야 한다", "저장 전 기본 보관 정책과 삭제 동작을 설명한다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.1, aligns=["center", "center", "left", "left"])

h2("6 6 신고와 콘텐츠 운영")
table(
    ["ID", "우선", "요구사항", "인수 조건"],
    [
        ["FR 050", "P0", "사용자는 카드의 오역 이미지 개인정보 부적절 콘텐츠를 신고할 수 있어야 한다", "3번 이하의 탭으로 신고가 제출되고 접수 상태를 표시한다"],
        ["FR 051", "P0", "관리자는 카드 초안 검수 공개 중지 보관을 처리할 수 있어야 한다", "상태 변경 이력과 담당자 시간이 남는다"],
        ["FR 052", "P0", "공개 전 필수 필드와 이미지 권한을 검증해야 한다", "검증 실패 카드는 공개 상태로 전환되지 않는다"],
        ["FR 053", "P0", "긴급 신고 카드는 즉시 비노출 처리할 수 있어야 한다", "관리자 조치 후 신규 세션에서 더 이상 제공되지 않는다"],
    ], widths=[0.72, 0.6, 2.95, 2.55], font_size=8.1, aligns=["center", "center", "left", "left"])

h1("7 콘텐츠와 학습 설계")
h2("7 1 카드 콘텐츠 모델")
table(
    ["필드", "필수", "설명", "예시"],
    [
        ["image", "예", "간판 원본과 앱용 파생 이미지", "편의점 외부 간판"],
        ["korean_text", "예", "간판에서 읽어야 할 한국어", "편의점"],
        ["romanization", "예", "초급자를 위한 발음 보조", "pyeonuijeom"],
        ["audio", "예", "표준 속도와 느린 속도", "원어민 또는 검수된 합성 음성"],
        ["meaning_en", "예", "자연스러운 영어 뜻", "convenience store"],
        ["word_breakdown", "예", "단어 구성과 간단한 설명", "편의 convenience 점 shop"],
        ["context_note", "예", "여행자가 알아야 할 맥락", "24시간 운영 여부는 점포마다 다름"],
        ["category", "예", "업종 분류", "shopping convenience"],
        ["region", "아니오", "간판 촬영 지역", "Seoul"],
        ["difficulty", "예", "1에서 3단계", "1"],
        ["rights_status", "예", "이미지 사용 근거와 만료", "owned licensed"],
    ], widths=[1.35, 0.65, 2.75, 2.05], font_size=8.3, aligns=["left", "center", "left", "left"])

h2("7 2 초기 콘텐츠 범위")
table(
    ["덱", "예시 표현", "초기 목표 카드"],
    [
        ["음식점", "식당 분식 고기 국밥 횟집 포장", "60"],
        ["카페와 디저트", "카페 커피 빵 떡 빙수 주문", "35"],
        ["교통", "출구 환승 승강장 주차 정류장", "35"],
        ["쇼핑과 편의", "편의점 마트 할인 면세 계산", "40"],
        ["의료와 안전", "약국 병원 응급실 경찰 금연", "30"],
        ["숙박과 생활", "호텔 민박 세탁 화장실 운영시간", "30"],
    ], widths=[1.65, 3.65, 1.5], aligns=["center", "left", "center"])

h2("7 3 콘텐츠 작성 기준")
bullets([
    "뜻은 직역보다 실제 장소에서 쓰이는 자연스러운 영어를 우선하되 단어 분해에서 형태를 설명한다.",
    "로마자 표기는 보조 수단으로만 사용하며 한국어 원문보다 시각적으로 작게 표시한다.",
    "문화 설명은 한두 문장으로 제한하고 사실 확인이 어려운 일반화를 피한다.",
    "상표명은 일반 단어와 구분한다. 상표 또는 점포 정보를 교육 목적 이상으로 추천하지 않는다.",
    "사람 얼굴 차량 번호 전화번호 등 개인정보가 보이면 흐림 처리하거나 이미지를 사용하지 않는다.",
    "폐업 가능성이 있는 상점 정보는 영업 보증으로 오해되지 않도록 한다.",
])

h2("7 4 학습 일정")
p("MVP의 복습은 단순하고 설명 가능한 규칙을 사용한다. review 응답은 같은 날 또는 다음 세션에 다시 노출한다. known 응답은 기본 덱에서는 제외하되 7일 후 확인 세션에 포함할 수 있다. P1의 간격 반복은 사용자별 정답 이력과 경과 시간을 바탕으로 간격을 조정한다.")

h1("8 데이터와 시스템 설계")
h2("8 1 논리 구성")
p("모바일 앱은 콘텐츠 API에서 덱과 카드 메타데이터를 받고 이미지와 오디오는 미디어 저장소에서 내려받는다. 학습 응답은 로컬 저장소에 먼저 기록한 뒤 동기화 API로 전송한다. 관리자 웹은 같은 백엔드의 관리 전용 API를 사용하며 역할 기반 접근 제어를 적용한다. 카메라 인식은 별도 OCR 처리 서비스로 분리해 장애가 핵심 학습 기능에 영향을 주지 않게 한다.")

h2("8 2 주요 엔터티")
table(
    ["엔터티", "주요 속성", "관계"],
    [
        ["User", "user_id locale level interests consent created_at", "Progress와 Session을 소유"],
        ["Deck", "deck_id title category region difficulty version status", "여러 Card를 포함"],
        ["Card", "card_id text meaning media difficulty rights status", "여러 Deck에 포함 가능"],
        ["Session", "session_id user_or_device deck started completed", "여러 Response를 포함"],
        ["Response", "card_id action latency revealed occurred_at", "Progress 갱신의 근거"],
        ["Progress", "user_or_device card state due_at interval", "카드별 현재 학습 상태"],
        ["Capture", "capture_id image_ref ocr_candidates edited_text retention", "사용자 촬영 인식 결과"],
        ["Report", "report_id card_id reason details status", "콘텐츠 검수 작업 생성"],
    ], widths=[1.15, 3.65, 2.0], font_size=8.5, aligns=["center", "left", "left"])

h2("8 3 상태 정의")
table(
    ["대상", "상태", "전이"],
    [
        ["카드", "draft review published suspended archived", "검수 승인 후 published 신고 또는 권리 문제 시 suspended"],
        ["학습", "new known review due mastered", "응답과 일정 계산에 따라 변경"],
        ["세션", "created active paused completed abandoned", "앱 이탈 후 일정 시간까지 paused 유지"],
        ["촬영", "uploaded processing completed failed deleted", "삭제 시 원본과 파생 데이터 제거 작업 생성"],
        ["신고", "submitted triaged resolved rejected", "운영자 검토와 조치 결과 기록"],
    ], widths=[1.05, 2.65, 3.1], font_size=8.4, aligns=["center", "left", "left"])

h2("8 4 동기화 규칙")
bullets([
    "모든 학습 응답은 클라이언트 생성 UUID를 가져 중복 전송에도 한 번만 반영한다.",
    "클라이언트 시간과 서버 수신 시간을 함께 저장하고 학습 순서는 서버가 안전하게 보정한다.",
    "동일 카드의 충돌은 최신 응답만 덮어쓰기보다 응답 이력을 보존하고 현재 상태를 재계산한다.",
    "게스트에서 계정으로 전환할 때 기기 진도와 서버 진도를 병합한다.",
    "덱 버전이 변경되면 삭제된 카드는 새 세션에서 제외하고 기존 학습 이력은 유지한다.",
])

h1("9 외부 인터페이스 요구사항")
h2("9 1 모바일 운영체제")
bullets([
    "iOS와 Android의 최근 주요 버전 및 직전 두 개 주요 버전을 지원 대상으로 삼는다.",
    "카메라 사진 알림 위치 권한은 운영체제 표준 권한 흐름을 사용한다.",
    "딥 링크는 덱 상세와 복습 화면까지 지원한다.",
    "앱이 백그라운드로 전환되면 진행 중 세션을 안전하게 저장한다.",
])

h2("9 2 API 초안")
table(
    ["메서드와 경로", "목적", "주요 응답"],
    [
        ["GET /v1/decks", "추천 카테고리 지역 덱 조회", "덱 요약 목록과 버전"],
        ["GET /v1/decks/{id}", "덱 상세와 카드 참조 조회", "덱 설명 카드 순서 미디어 참조"],
        ["POST /v1/sessions", "학습 세션 생성", "세션 ID 카드 목록 만료"],
        ["POST /v1/responses/batch", "오프라인 포함 응답 일괄 동기화", "수락 중복 오류 상태"],
        ["GET /v1/review", "복습 대상 조회", "기한과 우선순위가 적용된 카드 목록"],
        ["POST /v1/captures", "촬영 이미지 업로드와 OCR 시작", "업로드 URL 작업 ID"],
        ["GET /v1/captures/{id}", "OCR 처리 상태와 결과 조회", "후보 텍스트 신뢰도 상태"],
        ["POST /v1/reports", "콘텐츠 신고", "신고 ID 접수 상태"],
        ["DELETE /v1/account", "계정 삭제 요청", "요청 ID 처리 예상 상태"],
    ], widths=[2.25, 2.55, 2.0], font_size=8.2, aligns=["left", "left", "left"])

h2("9 3 오류 규격")
p("API 오류는 HTTP 상태 코드와 안정적인 error_code, 사용자에게 직접 노출하지 않는 debug_id, 재시도 가능 여부를 반환한다. 앱은 네트워크 오류, 권한 거부, 콘텐츠 없음, 인증 만료, 서버 제한을 구분해 다음 행동을 안내한다.")

h1("10 비기능 요구사항")
h2("10 1 성능과 신뢰성")
table(
    ["ID", "요구사항", "목표"],
    [
        ["NFR 001", "앱 시작 성능", "기준 기기에서 콜드 시작 후 3초 이내 사용 가능한 홈 표시"],
        ["NFR 002", "카드 전환 성능", "캐시된 카드 전환의 95백분위가 300밀리초 이하"],
        ["NFR 003", "API 응답 성능", "읽기 API의 95백분위가 800밀리초 이하 단 미디어 전송 제외"],
        ["NFR 004", "가용성", "핵심 콘텐츠와 학습 API 월 99점 9퍼센트 목표"],
        ["NFR 005", "오프라인 내구성", "앱 강제 종료 후에도 미동기화 응답이 유실되지 않음"],
        ["NFR 006", "확장성", "출시 목표 동시 사용자 1만 명에서 수평 확장 가능한 구조"],
    ], widths=[0.9, 2.2, 3.7], font_size=8.5, aligns=["center", "left", "left"])

h2("10 2 접근성")
table(
    ["ID", "요구사항"],
    [
        ["NFR 010", "스와이프 없이 모든 핵심 동작을 버튼으로 수행할 수 있어야 한다"],
        ["NFR 011", "버튼과 이미지에 스크린 리더용 이름과 상태를 제공해야 한다"],
        ["NFR 012", "텍스트 확대 시 핵심 콘텐츠와 버튼이 겹치거나 잘리지 않아야 한다"],
        ["NFR 013", "색만으로 known과 review 상태를 구분하지 않고 텍스트와 아이콘을 함께 사용해야 한다"],
        ["NFR 014", "오디오 콘텐츠에는 동일 의미의 텍스트가 항상 제공되어야 한다"],
        ["NFR 015", "모션 감소 설정을 존중하고 카드 전환 애니메이션을 단순화해야 한다"],
    ], widths=[1.0, 5.8], aligns=["center", "left"])

h2("10 3 보안과 개인정보")
table(
    ["ID", "요구사항"],
    [
        ["NFR 020", "전송 데이터는 TLS로 보호하고 인증 토큰과 민감 정보는 운영체제 보안 저장소에 저장해야 한다"],
        ["NFR 021", "계정 없이 생성한 학습 식별자는 무작위 값이어야 하며 광고 식별자를 사용하지 않아야 한다"],
        ["NFR 022", "카메라 이미지는 사용 목적과 보관 기간을 업로드 전에 설명해야 한다"],
        ["NFR 023", "촬영 원본은 사용자가 저장을 선택하지 않으면 처리 완료 후 짧은 임시 기간 안에 삭제해야 한다"],
        ["NFR 024", "관리 기능은 역할 기반 권한과 다중 인증을 적용하고 주요 작업을 감사 로그로 남겨야 한다"],
        ["NFR 025", "계정 삭제 요청은 법적 보관 의무가 없는 개인 데이터를 정해진 운영 기한 안에 삭제해야 한다"],
        ["NFR 026", "로그와 분석 이벤트에 원본 이미지 전체 텍스트 인증 토큰 이메일을 기록하지 않아야 한다"],
    ], widths=[1.0, 5.8], font_size=8.7, aligns=["center", "left"])

h2("10 4 현지화와 품질")
bullets([
    "사용자 인터페이스 문자열은 코드와 분리해 번역 가능해야 한다.",
    "한국어 문자열은 유니코드 정규화를 일관되게 적용하고 검색 시 공백 차이를 허용한다.",
    "날짜 시간 숫자 단위는 사용자 로캘에 맞게 표시한다.",
    "콘텐츠 변경은 앱 배포 없이 서버에서 반영할 수 있어야 하며 버전과 롤백 기준을 가진다.",
    "오류 메시지는 사용자 행동을 안내하며 내부 시스템 정보나 민감 데이터를 노출하지 않는다.",
])

h1("11 분석 이벤트와 성공 지표")
h2("11 1 핵심 이벤트")
table(
    ["이벤트", "발생 시점", "필수 속성"],
    [
        ["onboarding_completed", "온보딩 완료 또는 건너뛰기", "level interests skipped"],
        ["deck_viewed", "덱 상세 노출", "deck_id source offline_available"],
        ["session_started", "첫 카드 노출", "session_id deck_id card_count mode"],
        ["answer_revealed", "정답 영역 열기", "session_id card_id elapsed_ms"],
        ["card_swiped", "응답 확정", "card_id direction action elapsed_ms input_type"],
        ["audio_played", "오디오 재생", "card_id speed cached"],
        ["session_completed", "마지막 카드 처리", "known_count review_count duration_ms"],
        ["review_started", "복습 세션 시작", "due_count source"],
        ["capture_submitted", "촬영 이미지 업로드", "source crop_applied consent_version"],
        ["content_reported", "신고 제출", "card_id reason"],
    ], widths=[1.9, 2.25, 2.65], font_size=8.1, aligns=["left", "left", "left"])

h2("11 2 분석 원칙")
bullets([
    "분석 이벤트는 제품 개선에 필요한 최소 정보만 수집한다.",
    "원본 간판 사진과 인식 텍스트는 일반 행동 분석 도구로 전송하지 않는다.",
    "게스트와 계정 사용자를 구분하되 개인을 직접 식별하는 속성을 이벤트에 넣지 않는다.",
    "핵심 퍼널 정의와 이벤트 버전은 데이터 사전에 관리한다.",
    "지표는 봇 내부 테스트 직원 비정상 반복 트래픽을 제외하는 규칙과 함께 보고한다.",
])

h1("12 테스트와 인수 기준")
h2("12 1 테스트 범위")
table(
    ["영역", "필수 검증"],
    [
        ["기능", "모든 P0 요구사항의 정상 경로 오류 경로 경계값 테스트"],
        ["기기", "대표 iOS와 Android 화면 크기 저사양 기준 기기 테스트"],
        ["네트워크", "오프라인 느린 연결 전환 중복 전송 재시도 테스트"],
        ["접근성", "스크린 리더 큰 글자 모션 감소 명암 키보드 또는 스위치 접근 테스트"],
        ["콘텐츠", "한국어 원문 발음 뜻 분해 이미지 권리 개인정보 검수"],
        ["보안", "인증 권한 API 입력 검증 저장소 로그 계정 삭제 점검"],
        ["성능", "앱 시작 카드 전환 API 부하 미디어 캐시 측정"],
        ["분석", "이벤트 중복 누락 속성 타입과 동의 상태 검증"],
    ], widths=[1.2, 5.6], aligns=["center", "left"])

h2("12 2 MVP 출시 인수 조건")
numbered([
    "모든 P0 기능 요구사항이 승인된 테스트 케이스를 통과한다.",
    "P0와 P1 수준의 미해결 결함이 없다. 낮은 우선순위 결함은 사용자 영향과 우회 방법을 기록한다.",
    "최소 230장의 공개 가능 카드가 6개 초기 덱에 배치되고 언어와 권리 검수를 통과한다.",
    "가입 없이 온보딩부터 첫 세션 완료와 복습 저장까지 수행할 수 있다.",
    "비행기 모드에서 다운로드한 덱을 완료하고 연결 복구 후 응답을 동기화할 수 있다.",
    "지원 기기에서 접근성 핵심 흐름과 성능 목표를 충족한다.",
    "개인정보 처리방침 이용약관 콘텐츠 신고 계정 삭제 경로가 앱에서 접근 가능하다.",
    "운영자가 카드를 중지하고 신고를 처리하는 절차를 실제 환경에서 검증한다.",
    "모니터링 대시보드 경보 담당자 장애 대응 문서와 롤백 절차가 준비된다.",
])

h2("12 3 대표 종단 테스트")
table(
    ["ID", "시나리오", "기대 결과"],
    [
        ["E2E 01", "게스트가 음식점 덱 10장을 학습하고 3장을 왼쪽으로 넘김", "세션 결과에 7 known 3 review가 표시되고 복습 덱에 3장이 있다"],
        ["E2E 02", "오프라인에서 저장 덱을 학습한 뒤 앱을 종료하고 연결", "응답이 보존되고 한 번만 동기화된다"],
        ["E2E 03", "게스트 사용자가 학습 후 계정을 연결", "기존 진도와 서버 진도가 병합되고 홈 통계가 일치한다"],
        ["E2E 04", "사용자가 저신뢰 OCR 결과를 수정하고 저장", "수정값이 표시되고 원본 후보와 구분해 저장된다"],
        ["E2E 05", "운영자가 개인정보 신고를 받은 카드를 중지", "신규 세션에서 카드가 제외되고 감사 로그가 남는다"],
    ], widths=[0.85, 3.1, 2.85], font_size=8.5, aligns=["center", "left", "left"])

h1("13 출시 계획과 운영")
h2("13 1 단계별 출시")
table(
    ["단계", "범위", "판단 기준"],
    [
        ["내부 알파", "핵심 스와이프 오프라인 동기화 관리자 등록", "주요 흐름 반복 테스트와 콘텐츠 형식 확정"],
        ["비공개 베타", "영어 사용자 소규모 테스트 촬영 기능 제한 제공", "이해도 사용성 오류율과 개인정보 흐름 검증"],
        ["MVP 출시", "P0 기능 6개 기본 덱 영어 UI", "인수 조건 충족과 운영 대응 준비"],
        ["출시 후 1차", "간격 반복 지역 덱 검색 OCR 개선", "초기 성공 지표와 지원 문의를 근거로 우선순위 결정"],
    ], widths=[1.2, 3.1, 2.5], font_size=8.7, aligns=["center", "left", "left"])

h2("13 2 운영 역할")
table(
    ["역할", "책임"],
    [
        ["제품", "범위 우선순위 지표 출시 판단"],
        ["콘텐츠 편집", "카드 작성 분류 언어 검수와 업데이트"],
        ["권리와 개인정보 검수", "이미지 사용 근거와 식별 정보 검토"],
        ["고객 지원", "신고 문의 계정 삭제 요청 접수와 안내"],
        ["엔지니어링", "앱 백엔드 배포 모니터링 장애 대응"],
        ["데이터", "이벤트 품질 지표 정의 실험 분석"],
    ], widths=[1.75, 5.05], aligns=["center", "left"])

h2("13 3 콘텐츠 운영 기준")
bullets([
    "공개 카드는 작성자와 검수자를 분리해 최소 2인 확인을 거친다.",
    "의료 안전 법률과 관련된 표현은 정확성을 별도로 검토하고 앱이 전문 조언을 제공하지 않음을 명확히 한다.",
    "개인정보 또는 권리 침해 신고는 일반 오역 신고보다 높은 우선순위로 처리한다.",
    "정기 점검에서 오래된 점포 정보와 품질이 낮은 이미지를 교체한다.",
    "모든 수정은 카드 버전과 변경 사유를 기록해 되돌릴 수 있게 한다.",
])

h1("14 위험과 추후 결정")
h2("14 1 주요 위험")
table(
    ["위험", "영향", "대응"],
    [
        ["이미지 저작권 또는 상표 오해", "콘텐츠 삭제 법적 분쟁 신뢰 저하", "직접 촬영 또는 허가 이미지 사용 권리 기록과 신고 절차"],
        ["얼굴 전화번호 차량 번호 노출", "개인정보 침해", "자동 탐지와 수동 검수 흐림 처리 긴급 중지"],
        ["오역 또는 문화 설명 오류", "학습 품질 저하", "언어 검수 신고 우선순위 카드 버전 관리"],
        ["스와이프 의미 혼동", "반대 응답과 이탈", "텍스트 버튼 첫 세션 안내 직전 실행 취소"],
        ["OCR 정확도 과신", "잘못된 현장 판단", "베타 표시 신뢰도 후보 수정 기능과 고위험 문맥 제한"],
        ["콘텐츠가 특정 지역에 편중", "학습 효용 감소", "지역과 업종 커버리지 지표 수집"],
        ["오프라인 데이터 증가", "저장 공간과 다운로드 부담", "덱별 용량 표시 선택 다운로드와 캐시 정리"],
    ], widths=[1.75, 2.2, 2.85], font_size=8.2, aligns=["left", "left", "left"])

h2("14 2 출시 전 확정할 결정")
table(
    ["결정 항목", "현재 기준", "확정 시점"],
    [
        ["정식 제품명과 브랜드", "SignSwipe Korea 가칭", "디자인 시스템 시작 전"],
        ["계정 인증 방식", "이메일과 플랫폼 로그인 후보", "백엔드 인증 구현 전"],
        ["촬영 이미지 기본 보관 기간", "저장 선택이 없으면 단기 임시 보관", "개인정보 검토 전"],
        ["OCR 제공 방식", "외부 서비스와 자체 모델 비교", "베타 비용 정확도 시험 후"],
        ["콘텐츠 이미지 확보 방식", "직접 촬영과 라이선스 조합", "콘텐츠 제작 계약 전"],
        ["지원 OS 최저 버전", "최근 주요 버전과 직전 두 개", "개발 프레임워크 선정 후"],
        ["유료화", "MVP 무료 핵심 학습 우선", "유지율과 콘텐츠 비용 확인 후"],
    ], widths=[2.15, 3.0, 1.65], font_size=8.5, aligns=["left", "left", "center"])

h2("14 3 다음 작업")
numbered([
    "외국인 초급 학습자 5명 이상과 카드 방향 의미, 설명량, 세션 길이를 확인한다.",
    "음식점과 교통 덱 각 20장의 콘텐츠 시안을 만들고 언어 및 이미지 검수 시간을 측정한다.",
    "핵심 화면의 클릭 가능한 프로토타입으로 한 손 사용과 접근성을 시험한다.",
    "오프라인 동기화와 게스트 계정 병합을 기술 스파이크로 먼저 검증한다.",
    "카메라 OCR은 별도 베타 기준으로 정확도, 비용, 개인정보 흐름을 검증한다.",
])

h1("부록 요구사항 추적 기준")
p("각 개발 작업과 테스트 케이스는 관련 FR 또는 NFR ID를 연결한다. 요구사항이 변경되면 문서 버전, 변경 사유, 영향을 받는 화면과 API, 테스트 항목을 함께 갱신한다. MVP 출시 판단에서는 P0 요구사항의 구현 상태와 인수 결과를 단일 목록으로 관리한다.")

# Apply global paragraph font and widow control.
for para in doc.paragraphs:
    p_pr = para._p.get_or_add_pPr()
    widow = p_pr.find(qn("w:widowControl"))
    if widow is None:
        widow = OxmlElement("w:widowControl")
        p_pr.append(widow)
    for run in para.runs:
        set_repeat_font(run)

doc.core_properties.title = "간판으로 배우는 한국어 모바일 앱 통합 제품 요구사항 및 소프트웨어 요구사항"
doc.core_properties.subject = "한국 간판 기반 외국인 한국어 학습 모바일 앱 PRD SRS"
doc.core_properties.author = "Product Team"
doc.core_properties.keywords = "PRD, SRS, 한국어 학습, 간판, 모바일 앱"
doc.save(OUT)
print(str(OUT))
