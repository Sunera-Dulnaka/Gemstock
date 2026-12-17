"""Understanding the columns and values in real-world gem stock sheets.

Every seller names columns differently ("Wt", "Carats", "Weight (ct)", "Stone No"),
and writes values differently ("3,25ct", "$4,500", "LC", "Ceylon"). This module
turns all of that into the fields Gemstock uses.
"""
from __future__ import annotations

import re
import unicodedata
from decimal import Decimal, InvalidOperation

# Canonical field -> header words that mean it (compared after normalising).
HEADER_SYNONYMS: dict[str, tuple[str, ...]] = {
    "code": ("code", "stone code", "stone no", "stone number", "stone id", "id", "ref", "reference", "sku",
             "item", "item no", "lot", "lot no", "no", "number", "parcel no"),
    "gem": ("gem", "gemstone", "stone", "type", "stone type", "gem type", "variety", "name", "description"),
    "color": ("color", "colour", "shade", "hue"),
    "weight": ("weight", "wt", "weight ct", "weight cts", "carat", "carats", "ct", "cts", "cwt"),
    "pieces": ("pieces", "pcs", "pc", "qty", "quantity"),
    "shape": ("shape", "cut", "cutting"),
    "clarity": ("clarity", "clean", "cleanliness", "inclusions"),
    "origin": ("origin", "country", "source", "mine", "locality"),
    "treatment": ("treatment", "heat", "heated", "enhancement", "treated"),
    "dimensions": ("dimensions", "size", "measurements", "mm", "size mm"),
    "certified": ("certified", "certificate", "cert", "certification", "report"),
    "cert_lab": ("lab", "laboratory", "cert lab", "certificate lab", "lab name"),
    "cert_number": ("cert no", "cert number", "certificate no", "certificate number", "report no", "report number"),
    "price": ("price", "selling price", "sale price", "asking price", "asking", "list price", "retail", "value",
              "price usd", "price lkr", "sp"),
    "cost": ("cost", "cost price", "purchase price", "buying price", "bought", "bp", "cp"),
    "status": ("status", "sold", "availability", "state"),
    "location": ("location", "box", "kept in", "tray", "place"),
    "notes": ("notes", "note", "remarks", "remark", "comments", "comment"),
}

CLARITY_WORDS = {
    "LOUPE_CLEAN": ("loupe clean", "loop clean", "lc", "loupe", "if", "fl", "flawless", "vvs", "very clean"),
    "EYE_CLEAN": ("eye clean", "ec", "eye", "clean", "vs", "si"),
    "INCLUDED": ("included", "not clean", "inclusions", "i", "i1", "i2", "i3", "silky", "dirty"),
}

# Trade names that differ from country names.
ORIGIN_ALIASES = {
    "ceylon": "LK", "srilanka": "LK", "sl": "LK", "ratnapura": "LK", "elahera": "LK",
    "burma": "MM", "burmese": "MM", "mogok": "MM",
    "siam": "TH", "chanthaburi": "TH",
    "kashmir": "IN",
    "montana": "US", "usa": "US", "america": "US",
    "uk": "GB", "england": "GB",
    "tanzania": "TZ", "umba": "TZ", "mahenge": "TZ", "winza": "TZ",
    "madagascar": "MG", "ilakaka": "MG",
    "mozambique": "MZ", "montepuez": "MZ",
    "colombia": "CO", "muzo": "CO", "chivor": "CO",
    "vietnam": "VN", "russia": "RU", "iran": "IR", "laos": "LA", "korea": "KR",
    "unknown": "", "n/a": "", "na": "", "-": "",
}

# Trade words for gemstones, checked before the catalog names. Order matters: specific first.
GEM_ALIASES: tuple[tuple[str, str], ...] = (
    ("padparadscha", "padparadscha"), ("padparadsha", "padparadscha"), ("padpa", "padparadscha"),
    ("star sapphire", "star-sapphire"), ("color change sapphire", "color-change-sapphire"),
    ("colour change sapphire", "color-change-sapphire"),
    ("pink sapphire", "pink-sapphire"), ("yellow sapphire", "yellow-sapphire"), ("green sapphire", "green-sapphire"),
    ("teal sapphire", "teal-sapphire"), ("purple sapphire", "purple-sapphire"), ("violet sapphire", "purple-sapphire"),
    ("white sapphire", "white-sapphire"), ("blue sapphire", "blue-sapphire"), ("sapphire blue", "blue-sapphire"),
    ("cats eye", "chrysoberyl-cats-eye"), ("cat's eye", "chrysoberyl-cats-eye"), ("catseye", "chrysoberyl-cats-eye"),
    ("alexandrite", "alexandrite"), ("paraiba", "paraiba-tourmaline"), ("rubellite", "tourmaline"),
    ("tsavorite", "tsavorite"), ("spessartite", "spessartite"), ("spessartine", "spessartite"),
    ("mandarin garnet", "spessartite"), ("rhodolite", "rhodolite"), ("hessonite", "hessonite"),
    ("demantoid", "demantoid"), ("garnet", "garnet"), ("spinel", "spinel"), ("moonstone", "moonstone"),
    ("ruby", "ruby"), ("emerald", "emerald"), ("aquamarine", "aquamarine"), ("aqua", "aquamarine"),
    ("morganite", "morganite"), ("tanzanite", "tanzanite"), ("tourmaline", "tourmaline"), ("zircon", "zircon"),
    ("topaz", "topaz"), ("peridot", "peridot"), ("amethyst", "amethyst"), ("citrine", "citrine"), ("opal", "opal"),
    ("kunzite", "kunzite"), ("iolite", "iolite"), ("apatite", "apatite"), ("diamond", "diamond"),
    ("chrysoberyl", "chrysoberyl"), ("sapphire", "blue-sapphire"),
    ("bs", "blue-sapphire"), ("ys", "yellow-sapphire"), ("ps", "pink-sapphire"),
)


def norm(text: object) -> str:
    """Lower case, accents removed, punctuation turned into single spaces."""
    if text is None:
        return ""
    value = unicodedata.normalize("NFKD", str(text)).encode("ascii", "ignore").decode()
    value = re.sub(r"[^a-z0-9/']+", " ", value.lower())
    return re.sub(r"\s+", " ", value).strip()


def match_header(header: object) -> str | None:
    """Returns the Gemstock field a column header means, or None."""
    h = norm(header).replace("'", "")
    if not h:
        return None
    h_compact = re.sub(r"\s*\(.*?\)\s*", " ", h).strip()
    for candidate in (h, h_compact):
        for field, words in HEADER_SYNONYMS.items():
            if candidate in words:
                return field
    # "Weight in carats", "Selling price USD": look for a known word anywhere.
    for field in ("cert_number", "cert_lab", "cost", "price", "weight", "color", "origin", "clarity", "code",
                  "treatment", "shape", "certified", "location", "notes", "pieces", "status", "gem"):
        for word in HEADER_SYNONYMS[field]:
            if len(word) > 2 and re.search(rf"\b{re.escape(word)}\b", h):
                return field
    return None


def parse_decimal(value: object, *, comma_is_decimal: bool) -> Decimal | None:
    """Reads numbers like "3,25ct", "$ 4,500.00", "LKR 1.250.000", "4.5k". Returns None when empty."""
    if value is None:
        return None
    if isinstance(value, (int, float, Decimal)) and not isinstance(value, bool):
        return Decimal(str(value))
    text = str(value).strip().lower()
    if not text or text in {"-", "n/a", "na", "nil"}:
        return None
    multiplier = Decimal(1)
    if re.search(r"\d\s*k$", text):
        multiplier, text = Decimal(1000), text[:-1]
    text = re.sub(r"[^\d.,\-]", "", text)
    if comma_is_decimal and text.count(",") == 1 and "." not in text:
        text = text.replace(",", ".")
    elif text.count(".") > 1 and "," not in text:  # 1.250.000 written European style
        text = text.replace(".", "")
    elif "," in text and "." in text and text.rfind(",") > text.rfind("."):  # 1.250,50
        text = text.replace(".", "").replace(",", ".")
    else:
        text = text.replace(",", "")
    try:
        return Decimal(text) * multiplier
    except InvalidOperation as exc:
        raise ValueError(f"'{value}' is not a number") from exc


def parse_clarity(value: object) -> str | None:
    text = norm(value)
    if not text:
        return None
    for clarity, words in CLARITY_WORDS.items():
        if text in words:
            return clarity
    for clarity, words in CLARITY_WORDS.items():
        if any(len(w) > 2 and w in text for w in words):
            return clarity
    raise ValueError(f"clarity '{value}' is not loupe clean, eye clean or not clean")


def parse_yes_no(value: object) -> bool | None:
    text = norm(value)
    if not text:
        return None
    if text in {"y", "yes", "true", "1", "certified", "cert", "x", "ok"}:
        return True
    if text in {"n", "no", "false", "0", "none", "nil", "not certified", "uncertified"}:
        return False
    return True  # Anything else written in a certificate column is usually the lab or report number.


def parse_status(value: object) -> str:
    text = norm(value)
    if text in {"sold", "s", "yes", "y", "1", "true", "gone"}:
        return "SOLD"
    if text in {"pending", "hold", "on hold", "memo", "on memo", "reserved", "p"}:
        return "PENDING"
    return "AVAILABLE"


def parse_origin(value: object, countries: dict[str, str]) -> str | None:
    """countries maps ISO code -> name. Accepts names, codes and trade names like Ceylon or Burma."""
    raw = norm(value)
    if not raw:
        return None
    compact = raw.replace(" ", "")
    if compact in ORIGIN_ALIASES:
        return ORIGIN_ALIASES[compact] or None
    if raw in ORIGIN_ALIASES:
        return ORIGIN_ALIASES[raw] or None
    if len(compact) == 2 and compact.upper() in countries:
        return compact.upper()
    by_name = {norm(name): code for code, name in countries.items()}
    if raw in by_name:
        return by_name[raw]
    for name, code in by_name.items():
        if name.startswith(raw) or raw.startswith(name):
            return code
    raise ValueError(f"origin '{value}' is not a country Gemstock knows")


def parse_gem(value: object, gem_names: dict[str, str]) -> tuple[str, str | None]:
    """Returns (gem id, custom name). Unknown stones become ("other", the written name)."""
    text = norm(value)
    if not text:
        raise ValueError("the gemstone is empty")
    for gem_id, name in gem_names.items():
        if text == norm(name) or text == gem_id.replace("-", " "):
            return gem_id, None
    padded = f" {text} "
    for word, gem_id in GEM_ALIASES:
        if f" {word} " in padded or (len(word) > 3 and word in text):
            return gem_id, None
    return "other", str(value).strip()[:80]
