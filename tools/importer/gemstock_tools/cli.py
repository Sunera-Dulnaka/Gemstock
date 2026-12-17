"""Command line: `gemstock import`, `gemstock report`, `gemstock export`."""
from __future__ import annotations

import argparse
import getpass
import os
import sys
from pathlib import Path

from .client import GemstockClient, GemstockError
from .importer import plan_import, run_import
from .reader import read_sheet
from .report import write_pdf, write_xlsx


def _connect(args: argparse.Namespace) -> tuple[GemstockClient, dict]:
    client = GemstockClient(args.api)
    email = args.email or os.environ.get("GEMSTOCK_EMAIL") or input("Gemstock email: ")
    password = os.environ.get("GEMSTOCK_PASSWORD") or getpass.getpass("Gemstock password: ")
    seller = client.login(email, password)
    return client, seller


def cmd_import(args: argparse.Namespace) -> int:
    sheet = read_sheet(args.file, args.sheet)
    print(f"Read {len(sheet.rows)} rows from {args.file}.")
    print("Columns understood: " + ", ".join(f"{f}" for f in sheet.columns.values()))
    if sheet.unmatched:
        print("Columns ignored:    " + ", ".join(sheet.unmatched))

    client = GemstockClient(args.api)
    catalog = client.catalog()
    plan = plan_import(sheet, catalog)
    print(f"\n{len(plan.stones)} stones ready to import, {len(plan.problems)} rows need fixing.")
    for problem in plan.problems:
        print(f"  row {problem.row}: {problem.message}")

    if args.dry_run:
        for s in plan.stones[:15]:
            b = s.body
            code = "(next code)" if s.auto_code else b["code"]
            print(f"  {code:<14} {b['gemType']:<22} {b['weightCt']:>8} ct  {b['price']:>12}  {s.status}")
        if len(plan.stones) > 15:
            print(f"  ... and {len(plan.stones) - 15} more")
        print("\nDry run: nothing was sent. Run again without --dry-run to import.")
        return 0 if not plan.problems else 2

    client, _ = _connect(args)
    result = run_import(client, plan)
    print(f"\nImported {len(result.created)} stones.")
    for skipped in result.skipped:
        print(f"  skipped row {skipped.row}: {skipped.message}")
    return 0 if not (plan.problems or result.skipped) else 2


def cmd_report(args: argparse.Namespace) -> int:
    client, seller = _connect(args)
    count = write_pdf(client.all_stones(), args.out, seller, include_sold=args.include_sold)
    print(f"Wrote {count} stones to {args.out}")
    return 0


def cmd_export(args: argparse.Namespace) -> int:
    client, seller = _connect(args)
    count = write_xlsx(client.all_stones(), args.out, seller)
    print(f"Wrote {count} stones to {args.out}")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(prog="gemstock", description="Gemstock tools for gem sellers.")
    parser.add_argument("--api", default=os.environ.get("GEMSTOCK_API", "http://localhost:8080"),
                        help="Gemstock server address (default: %(default)s)")
    parser.add_argument("--email", help="Your Gemstock email (or set GEMSTOCK_EMAIL)")
    sub = parser.add_subparsers(dest="command", required=True)

    p_import = sub.add_parser("import", help="Import stones from an Excel (.xlsx) or CSV sheet")
    p_import.add_argument("file", type=Path)
    p_import.add_argument("--sheet", help="Worksheet name (default: the first one)")
    p_import.add_argument("--dry-run", action="store_true", help="Check the sheet without importing")
    p_import.set_defaults(func=cmd_import)

    p_report = sub.add_parser("report", help="Print a PDF stock list for an exhibition")
    p_report.add_argument("--out", type=Path, default=Path("gemstock-stock-list.pdf"))
    p_report.add_argument("--include-sold", action="store_true")
    p_report.set_defaults(func=cmd_report)

    p_export = sub.add_parser("export", help="Export every stone to an Excel workbook")
    p_export.add_argument("--out", type=Path, default=Path("gemstock-inventory.xlsx"))
    p_export.set_defaults(func=cmd_export)
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.func(args)
    except (GemstockError, ValueError, FileNotFoundError) as exc:
        print(f"Error: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
