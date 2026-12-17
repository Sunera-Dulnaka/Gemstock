"""Turns sheet rows into Gemstock stones, reports problems row by row, and uploads them."""
from __future__ import annotations

from dataclasses import dataclass, field
from decimal import Decimal

from .client import GemstockClient, GemstockError
from .columns import (parse_clarity, parse_decimal, parse_gem, parse_origin, parse_status, parse_yes_no)
from .reader import Sheet


@dataclass
class PlannedStone:
    row: int
    body: dict
    status: str = "AVAILABLE"
    auto_code: bool = False  # no code in the sheet: the server gives the next one in the seller's series


@dataclass
class RowProblem:
    row: int
    message: str


@dataclass
class Plan:
    stones: list[PlannedStone] = field(default_factory=list)
    problems: list[RowProblem] = field(default_factory=list)


@dataclass
class ImportResult:
    created: list[str] = field(default_factory=list)
    skipped: list[RowProblem] = field(default_factory=list)


def _text(value: object, limit: int) -> str | None:
    if value is None:
        return None
    text = str(value).strip()
    if isinstance(value, float) and value.is_integer():
        text = str(int(value))
    return text[:limit] or None


def _money(value: Decimal | None) -> str | None:
    return None if value is None else format(value.quantize(Decimal("0.01")).normalize(), "f")


def plan_import(sheet: Sheet, catalog: dict, code_prefix: str = "ST") -> Plan:
    """Checks every row and builds the stones to create. Nothing is sent to the server here."""
    gem_names = {g["id"]: g["name"] for g in catalog["gems"]}
    prefixes = {g["id"]: g["prefix"] for g in catalog["gems"]}
    countries = {c["code"]: c["name"] for c in catalog["countries"]}
    plan = Plan()
    seen_codes: set[str] = set()
    counters: dict[str, int] = {}

    for row_number, values in sheet.rows:
        cells = {f: values[i] if i < len(values) else None for i, f in sheet.columns.items()}
        try:
            gem_source = cells.get("gem")
            if gem_source in (None, ""):
                raise ValueError("the gemstone is empty")
            gem_id, custom_name = parse_gem(gem_source, gem_names)

            weight = parse_decimal(cells.get("weight"), comma_is_decimal=True)
            if weight is None or weight <= 0:
                raise ValueError("the weight is missing or zero")
            price = parse_decimal(cells.get("price"), comma_is_decimal=False)
            if price is None:
                raise ValueError("the price is missing")
            cost = parse_decimal(cells.get("cost"), comma_is_decimal=False)

            code = _text(cells.get("code"), 40)
            auto_code = not code
            if code:
                code = "".join(code.split()).upper()
            else:
                prefix = prefixes.get(gem_id, code_prefix)
                counters[prefix] = counters.get(prefix, 0) + 1
                code = f"{prefix}-NEW{counters[prefix]}"  # placeholder, replaced at import time
            if code in seen_codes:
                raise ValueError(f"code {code} appears twice in the sheet")
            seen_codes.add(code)

            lab = _text(cells.get("cert_lab"), 60)
            cert_number = _text(cells.get("cert_number"), 80)
            certified = parse_yes_no(cells.get("certified"))
            if certified is None:
                certified = bool(lab or cert_number)
            if certified and not lab and "certified" in cells:
                written = _text(cells.get("certified"), 60)
                if written and written.lower() not in {"y", "yes", "true", "1", "x", "ok", "certified", "cert"}:
                    lab = written

            pieces = parse_decimal(cells.get("pieces"), comma_is_decimal=False)
            body = {
                "code": code,
                "gemType": gem_id,
                "gemName": custom_name,
                "color": _text(cells.get("color"), 80),
                "shape": _text(cells.get("shape"), 40),
                "clarity": parse_clarity(cells.get("clarity")),
                "origin": parse_origin(cells.get("origin"), countries),
                "treatment": _text(cells.get("treatment"), 60),
                "weightCt": format(weight.normalize(), "f"),
                "pieces": int(pieces) if pieces and pieces >= 1 else 1,
                "dimensions": _text(cells.get("dimensions"), 60),
                "certified": certified,
                "certLab": lab if certified else None,
                "certNumber": cert_number if certified else None,
                "price": _money(price),
                "costPrice": _money(cost),
                "location": _text(cells.get("location"), 120),
                "notes": _text(cells.get("notes"), 2000),
            }
            plan.stones.append(PlannedStone(row_number, {k: v for k, v in body.items() if v is not None},
                                            parse_status(cells.get("status")), auto_code))
        except ValueError as exc:
            plan.problems.append(RowProblem(row_number, str(exc)))
    return plan


def run_import(client: GemstockClient, plan: Plan) -> ImportResult:
    """Creates each planned stone. Stones whose code already exists are skipped, not overwritten."""
    result = ImportResult()
    for planned in plan.stones:
        try:
            body = planned.body
            if planned.auto_code:
                body = {**body, "code": client.next_code(body["gemType"])}
            created = client.create_stone(body)
            if planned.status != "AVAILABLE":
                client.set_status(created["id"], planned.status)
            result.created.append(created["code"])
        except GemstockError as exc:
            result.skipped.append(RowProblem(planned.row, f"{planned.body['code']}: {exc}"))
    return result
