import json
from pathlib import Path

import pytest

CATALOG_DIR = Path(__file__).resolve().parents[3] / "backend" / "src" / "main" / "resources" / "catalog"


@pytest.fixture(scope="session")
def catalog() -> dict:
    """The same catalogue the server sends from GET /api/catalog."""
    gems = json.loads((CATALOG_DIR / "gem-catalog.json").read_text(encoding="utf-8"))
    countries = json.loads((CATALOG_DIR / "countries.json").read_text(encoding="utf-8"))
    return {**gems, "countries": countries}
