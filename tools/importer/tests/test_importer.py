import csv
from pathlib import Path

import pytest
from openpyxl import Workbook

from gemstock_tools.client import GemstockError
from gemstock_tools.importer import plan_import, run_import
from gemstock_tools.reader import parse_rows, read_sheet

MESSY_SHEET = [
    ["Ceylon Gem Traders - stock April", None, None],
    [],
    ["Stone No", "Gemstone", "Colour", "Wt", "Clarity", "Origin", "Cert", "Selling Price USD", "Status",
     "Supplier"],
    ["bs 0001", "Blue Sapphire", "Royal Blue", "3,25", "EC", "Ceylon", "GRS", "$4,500", "", "Nimal"],
    ["RB-0002", "Ruby", "Pigeon Blood", 1.12, "LC", "Burma", "no", "9000", "sold", ""],
    [None, "Spinel", "Hot Pink", "2.05ct", "", "Sri Lanka", "", "1,200", "memo", ""],
    [None, None, None, None, None, None, None, None, None, None],
    ["XX-1", "Moonstone", "", "", "", "", "", "300", "", ""],
    ["RB-0002", "Ruby", "", "1", "", "", "", "100", "", ""],
]


@pytest.fixture
def sheet():
    return parse_rows(MESSY_SHEET)


def test_finds_header_row_below_a_title(sheet):
    assert sheet.columns[0] == "code"
    assert sheet.columns[3] == "weight"
    assert "Supplier" in sheet.unmatched
    assert [n for n, _ in sheet.rows] == [4, 5, 6, 8, 9]  # spreadsheet row numbers, blank rows dropped


def test_plan_reads_every_good_row(sheet, catalog):
    plan = plan_import(sheet, catalog)
    codes = [s.body["code"] for s in plan.stones]
    assert codes == ["BS0001", "RB-0002", "SP-NEW1"]
    assert [s.auto_code for s in plan.stones] == [False, False, True]

    sapphire = plan.stones[0].body
    assert sapphire["gemType"] == "blue-sapphire"
    assert sapphire["weightCt"] == "3.25"
    assert sapphire["clarity"] == "EYE_CLEAN"
    assert sapphire["origin"] == "LK"
    assert sapphire["certified"] is True
    assert sapphire["certLab"] == "GRS"
    assert sapphire["price"] == "4500"

    assert plan.stones[1].status == "SOLD"
    assert plan.stones[1].body["certified"] is False
    assert plan.stones[2].status == "PENDING"


def test_plan_reports_problems_by_row(sheet, catalog):
    problems = {p.row: p.message for p in plan_import(sheet, catalog).problems}
    assert "weight" in problems[8]
    assert "twice" in problems[9]


def test_missing_header_is_explained():
    with pytest.raises(ValueError, match="header row"):
        parse_rows([["Supplier", "Phone"], ["Nimal", "077"]])


def test_reads_xlsx_and_csv_files(tmp_path: Path):
    wb = Workbook()
    for row in MESSY_SHEET:
        wb.active.append(row)
    xlsx = tmp_path / "stock.xlsx"
    wb.save(xlsx)
    assert len(read_sheet(xlsx).rows) == 5

    data = tmp_path / "stock.csv"
    with data.open("w", newline="", encoding="utf-8") as handle:
        csv.writer(handle, delimiter=";").writerows([["Code", "Gem", "Weight", "Price"],
                                                     ["BS-1", "Blue Sapphire", "1,5", "800"]])
    sheet = read_sheet(data)
    assert sheet.rows == [(2, ["BS-1", "Blue Sapphire", "1,5", "800"])]

    with pytest.raises(ValueError, match="xlsx"):
        read_sheet(tmp_path / "old.xls")


class FakeClient:
    def __init__(self, existing=()):
        self.existing = set(existing)
        self.created, self.statuses = [], []

    def create_stone(self, body):
        if body["code"] in self.existing:
            raise GemstockError(409, f"You already have a stone with code {body['code']}")
        self.created.append(body)
        return {"id": len(self.created), "code": body["code"]}

    def next_code(self, gem_type):
        return "SP-0007"

    def set_status(self, stone_id, status, sold_price=None):
        self.statuses.append((stone_id, status))


def test_run_import_creates_stones_sets_status_and_skips_duplicates(sheet, catalog):
    client = FakeClient(existing={"BS0001"})
    result = run_import(client, plan_import(sheet, catalog))
    assert result.created == ["RB-0002", "SP-0007"]
    assert client.statuses == [(1, "SOLD"), (2, "PENDING")]
    assert len(result.skipped) == 1 and "already have" in result.skipped[0].message
