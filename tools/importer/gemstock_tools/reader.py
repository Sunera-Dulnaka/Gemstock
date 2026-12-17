"""Reads rows from .xlsx and .csv stock sheets, finding the header row on its own."""
from __future__ import annotations

import csv
from dataclasses import dataclass
from pathlib import Path

from openpyxl import load_workbook

from .columns import match_header

MAX_HEADER_SEARCH = 15


@dataclass
class Sheet:
    """The rows of a stock sheet, with each column mapped to a Gemstock field."""

    columns: dict[int, str]          # column index -> field
    unmatched: list[str]             # headers we did not understand
    rows: list[tuple[int, list]]     # (spreadsheet row number, values)


def read_sheet(path: str | Path, sheet_name: str | None = None) -> Sheet:
    path = Path(path)
    suffix = path.suffix.lower()
    if suffix in {".xlsx", ".xlsm"}:
        workbook = load_workbook(path, read_only=True, data_only=True)
        worksheet = workbook[sheet_name] if sheet_name else workbook.worksheets[0]
        raw = [list(r) for r in worksheet.iter_rows(values_only=True)]
        workbook.close()
    elif suffix in {".csv", ".txt"}:
        with path.open(newline="", encoding="utf-8-sig") as handle:
            sample = handle.read(4096)
            handle.seek(0)
            try:
                dialect = csv.Sniffer().sniff(sample, delimiters=",;\t")
            except csv.Error:
                dialect = csv.excel
            raw = [list(r) for r in csv.reader(handle, dialect)]
    elif suffix == ".xls":
        raise ValueError("Old .xls files are not supported. In Excel, use File > Save As > .xlsx and try again.")
    else:
        raise ValueError(f"Unsupported file type '{suffix}'. Use .xlsx or .csv.")
    return parse_rows(raw)


def parse_rows(raw: list[list]) -> Sheet:
    """Finds the header row (the first one with a code or gem column and a weight or price column)."""
    for index, row in enumerate(raw[:MAX_HEADER_SEARCH]):
        columns: dict[int, str] = {}
        unmatched: list[str] = []
        for col, cell in enumerate(row):
            field = match_header(cell)
            if field and field not in columns.values():
                columns[col] = field
            elif cell not in (None, ""):
                unmatched.append(str(cell))
        found = set(columns.values())
        if found & {"code", "gem"} and found & {"weight", "price"}:
            rows = [(index + 2 + n, r) for n, r in enumerate(raw[index + 1:])
                    if any(c not in (None, "") for c in r)]
            return Sheet(columns, unmatched, rows)
    raise ValueError("Could not find the header row. The sheet needs columns for the stone code or gemstone, "
                     "and the weight or price.")
