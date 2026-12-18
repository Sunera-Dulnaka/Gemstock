"""Stock reports: a printable PDF for the exhibition table and an Excel workbook."""
from __future__ import annotations

from datetime import date
from decimal import Decimal
from pathlib import Path
from typing import Iterable

from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.utils import get_column_letter
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle

PARCEL_BLUE = colors.HexColor("#1d3b8b")
BRASS_BG = colors.HexColor("#fdf3d8")
LINE = colors.HexColor("#dde2ec")

CLARITY = {"LOUPE_CLEAN": "Loupe clean", "EYE_CLEAN": "Eye clean", "INCLUDED": "Not clean"}
STATUS = {"AVAILABLE": "Available", "PENDING": "Pending", "SOLD": "Sold"}

COLUMNS = ("Code", "Gemstone", "Colour", "Weight (ct)", "Shape", "Clarity", "Origin", "Treatment",
           "Certificate", "Price", "Status")


def _row(stone: dict) -> list:
    cert = "No"
    if stone.get("certified"):
        cert = " ".join(x for x in (stone.get("certLab"), stone.get("certNumber")) if x) or "Yes"
    return [
        stone["code"], stone["gemName"], stone.get("color") or "", Decimal(str(stone["weightCt"])),
        stone.get("shape") or "", CLARITY.get(stone.get("clarity") or "", ""), stone.get("originName") or "",
        stone.get("treatment") or "", cert, Decimal(str(stone["price"])), STATUS[stone["status"]],
    ]


def _money(amount: Decimal | float, currency: str) -> str:
    value = Decimal(str(amount))
    text = f"{value:,.2f}".removesuffix(".00")
    return f"${text}" if currency == "USD" else f"{currency} {text}"


def write_pdf(stones: Iterable[dict], out: str | Path, seller: dict, include_sold: bool = False) -> int:
    """A landscape A4 price list. Returns the number of stones written."""
    currency = seller.get("currency", "USD")
    rows = [s for s in stones if include_sold or s["status"] != "SOLD"]
    styles = getSampleStyleSheet()
    title_style = styles["Title"].clone("LeftTitle", alignment=0)
    title = seller.get("businessName") or seller.get("name") or "Stock list"
    doc = SimpleDocTemplate(str(out), pagesize=landscape(A4), leftMargin=12 * mm, rightMargin=12 * mm,
                            topMargin=12 * mm, bottomMargin=12 * mm, title=f"{title} stock list",
                            author="Gemstock")
    total_ct = sum((Decimal(str(s["weightCt"])) for s in rows), Decimal(0))
    total_value = sum((Decimal(str(s["price"])) for s in rows), Decimal(0))
    story = [
        Paragraph(f"<font color='#1d3b8b'><b>{title}</b></font> stock list", title_style),
        Paragraph(f"{date.today():%d %B %Y}. {len(rows)} stones, {total_ct.normalize():f} ct, "
                  f"{_money(total_value, currency)} at asking price.", styles["Normal"]),
        Spacer(1, 6 * mm),
    ]
    data = [list(COLUMNS)]
    for s in rows:
        r = _row(s)
        r[3] = f"{r[3].normalize():f}"
        r[9] = _money(r[9], currency)
        data.append(r)
    table = Table(data, repeatRows=1, hAlign="LEFT")
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), PARCEL_BLUE),
        ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
        ("FONTNAME", (0, 0), (-1, 0), "Helvetica-Bold"),
        ("FONTNAME", (0, 1), (0, -1), "Helvetica-Bold"),
        ("FONTNAME", (9, 1), (9, -1), "Helvetica-Bold"),
        ("BACKGROUND", (9, 1), (9, -1), BRASS_BG),
        ("FONTSIZE", (0, 0), (-1, -1), 8.5),
        ("ALIGN", (3, 0), (3, -1), "RIGHT"),
        ("ALIGN", (9, 0), (9, -1), "RIGHT"),
        ("LINEBELOW", (0, 0), (-1, -1), 0.4, LINE),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
    ]))
    story.append(table)
    doc.build(story)
    return len(rows)


def write_xlsx(stones: Iterable[dict], out: str | Path, seller: dict) -> int:
    """An Excel workbook with every stone, real number cells, filters and a totals row."""
    currency = seller.get("currency", "USD")
    wb = Workbook()
    ws = wb.active
    ws.title = "Stones"
    headers = list(COLUMNS) + ["Cost", "Sold for", "Kept in", "Notes"]
    ws.append(headers)
    count = 0
    for s in stones:
        cost = s.get("costPrice")
        sold = s.get("soldPrice")
        ws.append(_row(s) + [Decimal(str(cost)) if cost is not None else None,
                             Decimal(str(sold)) if sold is not None else None,
                             s.get("location") or "", s.get("notes") or ""])
        count += 1

    header_fill = PatternFill("solid", fgColor="1D3B8B")
    for cell in ws[1]:
        cell.font = Font(bold=True, color="FFFFFF")
        cell.fill = header_fill
        cell.alignment = Alignment(vertical="center")
    money_format = '"$"#,##0.00' if currency == "USD" else f'"{currency} "#,##0.00'
    for row in ws.iter_rows(min_row=2, max_row=count + 1):
        row[3].number_format = "0.000"
        for i in (9, 11, 12):
            row[i].number_format = money_format
        row[9].font = Font(bold=True)
    if count:
        total_row = count + 2
        ws.cell(total_row, 1, "Total").font = Font(bold=True)
        ws.cell(total_row, 4, f"=SUM(D2:D{count + 1})").number_format = "0.000"
        price_total = ws.cell(total_row, 10, f"=SUM(J2:J{count + 1})")
        price_total.number_format = money_format
        price_total.font = Font(bold=True)
    widths = (11, 24, 20, 11, 12, 12, 16, 16, 24, 14, 11, 12, 12, 16, 30)
    for i, width in enumerate(widths, start=1):
        ws.column_dimensions[get_column_letter(i)].width = width
    ws.freeze_panes = "B2"
    ws.auto_filter.ref = f"A1:{get_column_letter(len(headers))}{max(count + 1, 1)}"
    wb.save(out)
    return count
