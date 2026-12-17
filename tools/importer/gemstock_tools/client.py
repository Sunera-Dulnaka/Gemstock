"""A small client for the Gemstock REST API."""
from __future__ import annotations

from typing import Any, Iterator

import requests


class GemstockError(Exception):
    def __init__(self, status: int, message: str):
        super().__init__(message)
        self.status = status


class GemstockClient:
    def __init__(self, base_url: str, token: str | None = None, session: requests.Session | None = None):
        self.base_url = base_url.rstrip("/")
        self.session = session or requests.Session()
        self.token = token

    # -------------------------------------------------------------- plumbing

    def _request(self, method: str, path: str, **kwargs: Any) -> Any:
        headers = kwargs.pop("headers", {})
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        try:
            response = self.session.request(method, self.base_url + path, headers=headers, timeout=30, **kwargs)
        except requests.ConnectionError as exc:
            raise GemstockError(0, f"Can't reach Gemstock at {self.base_url}. Is the server running?") from exc
        if not response.ok:
            try:
                message = response.json().get("message") or response.reason
            except ValueError:
                message = response.reason or f"HTTP {response.status_code}"
            raise GemstockError(response.status_code, message)
        if response.status_code == 204 or not response.content:
            return None
        if "application/json" in response.headers.get("Content-Type", ""):
            return response.json()
        return response.content

    # -------------------------------------------------------------- API

    def login(self, email: str, password: str) -> dict:
        data = self._request("POST", "/api/auth/login", json={"email": email, "password": password})
        self.token = data["token"]
        return data["seller"]

    def catalog(self) -> dict:
        return self._request("GET", "/api/catalog")

    def create_stone(self, stone: dict) -> dict:
        return self._request("POST", "/api/stones", json=stone)

    def next_code(self, gem_type: str) -> str:
        return self._request("GET", "/api/stones/next-code", params={"gemType": gem_type})["code"]

    def set_status(self, stone_id: int, status: str, sold_price: str | None = None) -> dict:
        body = {"status": status}
        if sold_price:
            body["soldPrice"] = sold_price
        return self._request("PATCH", f"/api/stones/{stone_id}/status", json=body)

    def stats(self) -> dict:
        return self._request("GET", "/api/stats")

    def all_stones(self, page_size: int = 200, **filters: Any) -> Iterator[dict]:
        page = 0
        while True:
            params = {**filters, "page": page, "size": page_size, "sort": filters.get("sort", "code")}
            data = self._request("GET", "/api/stones", params=params)
            yield from data["items"]
            page += 1
            if page >= data["totalPages"]:
                return
