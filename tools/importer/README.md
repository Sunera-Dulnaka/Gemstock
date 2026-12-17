# gemstock-tools (Python)

Most gem sellers already keep their stock in Excel. This tool moves that sheet into Gemstock in one
command, and prints the stock back out as a PDF price list or an Excel workbook.

Python fits this job: `openpyxl` reads real Excel files, and `reportlab` draws print-ready PDFs.

## What it does

| Command | Result |
|---|---|
| `gemstock import stock.xlsx --dry-run` | Reads the sheet and shows what it understood. Nothing is sent. |
| `gemstock import stock.xlsx` | Adds every stone to your Gemstock account. |
| `gemstock report --out stock-list.pdf` | A landscape A4 price list for the exhibition table (unsold stones). |
| `gemstock export --out inventory.xlsx` | Every stone in an Excel workbook, with number cells, filters and totals. |

## It reads the sheet you already have

Sellers name columns in their own way. The importer finds the header row by itself (even below a
title line) and understands the usual names:

| Gemstock field | Headers it recognises (examples) |
|---|---|
| Code | Code, Stone No, SKU, Lot No, Ref |
| Gemstone | Gem, Gemstone, Stone, Variety |
| Weight | Weight, Wt, Carats, Ct, Weight (ct) |
| Clarity | Clarity, Clean: values like LC, Loupe clean, EC, Eye clean, Not clean |
| Origin | Origin, Country: Sri Lanka, LK, Ceylon, Burma, Siam... |
| Certificate | Cert, Certificate, Lab, Report No: "Yes", "No" or the lab name itself (GRS, GIA...) |
| Price | Price, Selling Price USD, Asking, SP |
| Cost | Cost, Cost Price, BP |
| Status | Status, Sold: sold, memo, on hold |

Numbers can be written as `3,25`, `2.40ct`, `$4,500`, `LKR 1.250.000` or `4.5k`.
Trade names work too: "Padpa" is Padparadscha, "BS" is Blue Sapphire, "Cats eye" is Chrysoberyl Cat's Eye.

Rows with a problem are listed by their spreadsheet row number, with the reason, and the rest are
still imported. A stone whose code already exists in your account is skipped, never overwritten.
A row with no code gets the next code in your own series (for example `MS-0003`).

## Install and run

```bash
cd tools/importer
python -m venv .venv && source .venv/bin/activate
pip install -e ".[dev]"

gemstock import examples/sample-stock.xlsx --dry-run
GEMSTOCK_EMAIL=demo@gemstock.app gemstock import examples/sample-stock.xlsx   # asks for your password
gemstock report --out stock-list.pdf
```

The server address defaults to `http://localhost:8080`; change it with `--api` or `GEMSTOCK_API`.
The password is read from `GEMSTOCK_PASSWORD` or asked for, never passed on the command line.

`examples/sample-stock.xlsx` is a ten-stone sheet with the kind of headers sellers really use;
`examples/make_sample.py` rebuilds it.

## Tests

```bash
pytest
```

69 tests cover header matching, number and name parsing, the import plan, the HTTP client
(with `responses`), the PDF and Excel output and the command line.

## Layout

```
gemstock_tools/
  columns.py   header synonyms and value parsing (weights, prices, clarity, origins, gem names)
  reader.py    reads .xlsx and .csv, finds the header row
  importer.py  plans the import row by row, then creates the stones
  client.py    small client for the Gemstock REST API
  report.py    PDF price list and Excel export
  cli.py       the `gemstock` command
```
