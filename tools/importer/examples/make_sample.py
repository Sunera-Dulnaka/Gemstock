"""Builds examples/sample-stock.xlsx: the kind of sheet sellers keep today, messy headers included."""
from pathlib import Path

from openpyxl import Workbook
from openpyxl.styles import Font

ROWS = [
    ["Stone No", "Gemstone", "Colour", "Wt", "Shape", "Clarity", "Origin", "Heat", "Cert", "Report No",
     "Selling Price USD", "Cost", "Status", "Box", "Remarks"],
    ["BS-1001", "Blue Sapphire", "Royal Blue", "3,25", "Oval", "Eye clean", "Ceylon", "Unheated", "GRS",
     "GRS2025-041122", 6800, 4100, "", "Box A", "Very bright, no window"],
    ["BS-1002", "Blue Sapphire", "Cornflower Blue", 2.08, "Cushion", "LC", "Sri Lanka", "Heated", "no", "",
     2900, 1700, "", "Box A", ""],
    ["PD-1001", "Padparadscha", "Pinkish Orange", 1.52, "Oval", "EC", "Sri Lanka", "Unheated", "Yes",
     "GIA 2241873301", 7400, 5200, "memo", "Safe", "On memo to Colombo buyer"],
    ["RB-1001", "Ruby", "Pigeon Blood", 1.01, "Cushion", "Eye clean", "Burma", "Unheated", "GRS",
     "GRS2024-118870", 12500, 9000, "sold", "Safe", ""],
    ["SP-1001", "Spinel", "Hot Pink", "2.40ct", "Oval", "LC", "Burma", "None", "", "", 3100, 1900, "", "Box B", ""],
    ["", "Moonstone", "Blue Sheen", 12.6, "Cabochon", "EC", "Sri Lanka", "None", "", "", 480, 210, "", "Box C",
     "Code to be assigned"],
    ["MS-1002", "Moonstone", "Rainbow", 8.1, "Cabochon", "Not clean", "India", "None", "", "", 120, 40, "", "Box C",
     ""],
    ["GS-1001", "Green Sapphire", "Teal Green", 1.95, "Emerald cut", "EC", "Australia", "Unheated", "", "", 1400,
     800, "", "Box B", ""],
    ["TZ-1001", "Tanzanite", "Violet Blue", 4.3, "Trillion", "LC", "Tanzania", "Heated", "", "", 1650, 900, "",
     "Box B", ""],
    ["CE-1001", "Cats eye", "Honey", 3.7, "Cabochon", "EC", "Ceylon", "None", "GIC", "", 2200, 1300, "", "Safe",
     "Sharp eye"],
]


def main() -> None:
    wb = Workbook()
    ws = wb.active
    ws.title = "Stock"
    ws.append(["Ceylon Gem Traders - stock list"])
    ws["A1"].font = Font(bold=True, size=14)
    ws.append([])
    for row in ROWS:
        ws.append(row)
    for cell in ws[3]:
        cell.font = Font(bold=True)
    out = Path(__file__).with_name("sample-stock.xlsx")
    wb.save(out)
    print(f"Wrote {out}")


if __name__ == "__main__":
    main()
