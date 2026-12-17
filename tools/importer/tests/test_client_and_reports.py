import responses
from openpyxl import load_workbook

from gemstock_tools.client import GemstockClient, GemstockError
from gemstock_tools.cli import main
from gemstock_tools.report import write_pdf, write_xlsx

API = "http://gemstock.test"
SELLER = {"name": "Demo Seller", "businessName": "Ceylon Gem Traders", "currency": "USD"}
STONES = [
    {"id": 1, "code": "BS-0001", "gemName": "Blue Sapphire", "color": "Royal Blue", "weightCt": 3.25,
     "shape": "Oval", "clarity": "EYE_CLEAN", "originName": "Sri Lanka", "treatment": "Unheated",
     "certified": True, "certLab": "GRS", "certNumber": "GRS2025-01", "price": 4500, "costPrice": 3000,
     "status": "AVAILABLE"},
    {"id": 2, "code": "RB-0001", "gemName": "Ruby", "weightCt": 1.1, "clarity": "LOUPE_CLEAN",
     "certified": False, "price": 9000, "status": "SOLD", "soldPrice": 8550},
]


@responses.activate
def test_login_sends_token_and_pages_through_stones():
    responses.post(f"{API}/api/auth/login", json={"token": "t0k", "seller": SELLER})
    responses.get(f"{API}/api/stones", json={"items": STONES[:1], "totalPages": 2})
    responses.get(f"{API}/api/stones", json={"items": STONES[1:], "totalPages": 2})
    client = GemstockClient(API)
    assert client.login("demo@gemstock.app", "secret")["businessName"] == "Ceylon Gem Traders"
    assert [s["code"] for s in client.all_stones()] == ["BS-0001", "RB-0001"]
    assert responses.calls[1].request.headers["Authorization"] == "Bearer t0k"
    assert "page=1" in responses.calls[2].request.url


@responses.activate
def test_server_errors_carry_the_message():
    responses.post(f"{API}/api/stones", status=409, json={"message": "You already have a stone with code X"})
    try:
        GemstockClient(API, token="t").create_stone({"code": "X"})
    except GemstockError as exc:
        assert exc.status == 409
        assert "already have" in str(exc)
    else:
        raise AssertionError("expected an error")


def test_pdf_price_list_skips_sold_stones(tmp_path):
    out = tmp_path / "list.pdf"
    assert write_pdf(STONES, out, SELLER) == 1
    assert out.read_bytes().startswith(b"%PDF")
    assert write_pdf(STONES, tmp_path / "all.pdf", SELLER, include_sold=True) == 2


def test_excel_export_has_numbers_and_totals(tmp_path):
    out = tmp_path / "stock.xlsx"
    assert write_xlsx(STONES, out, SELLER) == 2
    ws = load_workbook(out).active
    assert ws["A1"].value == "Code"
    assert ws["D2"].value == 3.25
    assert ws["I2"].value == "GRS GRS2025-01"
    assert ws["J3"].value == 9000
    assert ws["K3"].value == "Sold"
    assert ws["D4"].value == "=SUM(D2:D3)"


def test_cli_dry_run_needs_no_login(tmp_path, catalog, capsys):
    sheet = tmp_path / "stock.csv"
    sheet.write_text("Code,Gem,Weight,Price\nBS-1,Blue Sapphire,1.5,800\n", encoding="utf-8")
    with responses.RequestsMock() as mock:
        mock.get(f"{API}/api/catalog", json=catalog)
        assert main(["--api", API, "import", str(sheet), "--dry-run"]) == 0
    out = capsys.readouterr().out
    assert "1 stones ready to import" in out
    assert "BS-1" in out


def test_cli_reports_unreachable_server(tmp_path, capsys):
    sheet = tmp_path / "stock.csv"
    sheet.write_text("Code,Gem,Weight,Price\nBS-1,Blue Sapphire,1.5,800\n", encoding="utf-8")
    assert main(["--api", "http://127.0.0.1:9", "import", str(sheet), "--dry-run"]) == 1
    assert "Can't reach Gemstock" in capsys.readouterr().err
