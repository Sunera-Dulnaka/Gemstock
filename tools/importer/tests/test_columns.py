from decimal import Decimal

import pytest

from gemstock_tools.columns import (match_header, parse_clarity, parse_decimal, parse_gem, parse_origin,
                                    parse_status, parse_yes_no)


@pytest.mark.parametrize("header, field", [
    ("Stone No", "code"), ("SKU", "code"), ("Wt", "weight"), ("Weight (ct)", "weight"),
    ("Weight in carats", "weight"), ("Carats", "weight"), ("Colour", "color"), ("Gemstone", "gem"),
    ("Selling Price USD", "price"), ("Cost Price", "cost"), ("Cert", "certified"), ("Lab", "cert_lab"),
    ("Report No.", "cert_number"), ("Country", "origin"), ("Remarks", "notes"), ("Pcs", "pieces"),
    ("Clarity", "clarity"), ("Status", "status"), ("Size (mm)", "dimensions"),
])
def test_headers_sellers_actually_write(header, field):
    assert match_header(header) == field


def test_unknown_header_is_ignored():
    assert match_header("Supplier phone") is None
    assert match_header(None) is None


@pytest.mark.parametrize("text, comma_decimal, expected", [
    ("3,25ct", True, Decimal("3.25")),
    ("3.25 cts", True, Decimal("3.25")),
    ("$ 4,500.00", False, Decimal("4500.00")),
    ("LKR 1.250.000", False, Decimal("1250000")),
    ("1.250,50", False, Decimal("1250.50")),
    ("4.5k", False, Decimal("4500.0")),
    (2.1, True, Decimal("2.1")),
])
def test_numbers_in_any_format(text, comma_decimal, expected):
    assert parse_decimal(text, comma_is_decimal=comma_decimal) == expected


def test_empty_numbers_and_bad_numbers():
    assert parse_decimal("", comma_is_decimal=False) is None
    assert parse_decimal("n/a", comma_is_decimal=False) is None
    with pytest.raises(ValueError):
        parse_decimal("about three", comma_is_decimal=False)


@pytest.mark.parametrize("text, clarity", [
    ("LC", "LOUPE_CLEAN"), ("loop clean", "LOUPE_CLEAN"), ("Eye Clean", "EYE_CLEAN"), ("EC", "EYE_CLEAN"),
    ("Not clean", "INCLUDED"), ("slightly included", "INCLUDED"), ("", None),
])
def test_clarity_words(text, clarity):
    assert parse_clarity(text) == clarity


def test_unknown_clarity_is_a_problem():
    with pytest.raises(ValueError, match="clarity"):
        parse_clarity("sparkly")


def test_yes_no_and_status():
    assert parse_yes_no("Yes") is True
    assert parse_yes_no("no") is False
    assert parse_yes_no("GRS") is True
    assert parse_yes_no(None) is None
    assert parse_status("Sold") == "SOLD"
    assert parse_status("on memo") == "PENDING"
    assert parse_status("") == "AVAILABLE"


@pytest.fixture
def countries(catalog):
    return {c["code"]: c["name"] for c in catalog["countries"]}


@pytest.mark.parametrize("text, code", [
    ("Sri Lanka", "LK"), ("Ceylon", "LK"), ("Burma", "MM"), ("Myanmar", "MM"), ("mozambique", "MZ"),
    ("TH", "TH"), ("Madagascar", "MG"), ("unknown", None), ("", None),
])
def test_origins_including_trade_names(countries, text, code):
    assert parse_origin(text, countries) == code


def test_unknown_origin_is_a_problem(countries):
    with pytest.raises(ValueError, match="origin"):
        parse_origin("Atlantis", countries)


@pytest.fixture
def gem_names(catalog):
    return {g["id"]: g["name"] for g in catalog["gems"]}


@pytest.mark.parametrize("text, gem_id", [
    ("Blue Sapphire", "blue-sapphire"), ("BS", "blue-sapphire"), ("Sapphire", "blue-sapphire"),
    ("Padparadscha", "padparadscha"), ("Pink sapphire", "pink-sapphire"), ("Spinel", "spinel"),
    ("Moonstone", "moonstone"), ("Ruby", "ruby"), ("Cat's eye", "chrysoberyl-cats-eye"),
])
def test_gem_names_and_trade_words(gem_names, text, gem_id):
    assert parse_gem(text, gem_names) == (gem_id, None)


def test_unknown_gem_keeps_its_name(gem_names):
    assert parse_gem("Sinhalite", gem_names) == ("other", "Sinhalite")
