# How Gemstock fits together

```mermaid
flowchart LR
    subgraph Seller
        Browser["Web app<br/>React + TypeScript"]
        Phone["Phone camera"]
        Laptop["gemstock-pocket<br/>C++, offline"]
        Excel["Excel sheet"]
    end

    subgraph Server
        Nginx["nginx<br/>serves the app, passes /api"]
        API["Gemstock API<br/>Java 21, Spring Boot"]
        DB[("PostgreSQL<br/>Flyway migrations")]
        Files[("Photos and<br/>certificates")]
    end

    Importer["gemstock import<br/>Python"]
    Labels["gemstock-labels<br/>C#"]
    Eleven["ElevenLabs<br/>text to speech"]

    Browser --> Nginx --> API
    API --> DB
    API --> Files
    API -- "Read aloud" --> Eleven
    Excel --> Importer -- "POST /api/stones" --> API
    API -- "export.csv" --> Labels -- "QR stickers" --> Phone
    Phone -- "opens /s/CODE" --> Browser
    API -- "export.csv" --> Laptop
```

## The one job everything serves

A customer points at a stone; the seller needs its price and details now. So the fastest path
in every part of the system is **code to stone**:

- **API:** `GET /api/stones/lookup?code=` first tries the code exactly as written (after removing
  spaces and capitalising), then a forgiving match that also ignores `-`, `/`, `.` and `_`, so
  `bs0001`, `BS 0001` and `bs-0001` all find `BS-0001`. If the forgiving match fits two stones it
  returns nothing, rather than guess. Codes are unique per seller, enforced by a database constraint.
- **Web app:** the lookup page opens with the cursor in the code box; matching codes appear while
  typing; Enter shows the card; `/` jumps back to the box. On a phone the keyboard closes and the
  card scrolls into view. `/s/CODE` opens a stone directly, which is what the QR stickers point at.
- **Offline:** `gemstock-pocket` repeats the same matching rules over the CSV export, with a prefix
  tree for type-ahead, for halls with no Wi-Fi.

## API (Java)

Packages by feature under `backend/src/main/java/com/gemstock`:

| Package | Holds |
|---|---|
| `auth` | Sellers, BCrypt passwords, JWT tokens, the filter that reads them |
| `stone` | The stone entity, codes, filters as JPA Specifications, CSV export, endpoints |
| `storage` | Saving photos and certificates; file type decided by content, random file names |
| `catalog` | Gemstones and their colours, labs, shapes, all countries (from JSON files) |
| `stats` | Value in hand, cost, sales and profit, by gemstone and by month |
| `speech` | The sentence a stone is read as, and the ElevenLabs call with a small cache |
| `demo` | Optional demo seller with 18 stones |
| `common` | One error format for every failure, with field messages for forms |

Every stone query includes the signed-in seller's id, so one seller can never read or change
another's stones; a stone of someone else's answers "not found". Money is `NUMERIC(14,2)` and
`BigDecimal`, never floating point. The schema is owned by Flyway migrations; Hibernate never
changes it.

The default database is an H2 file in PostgreSQL mode, so the API runs with no setup; Docker
Compose and production use PostgreSQL.

## Web app (TypeScript)

- `api/`: a typed client for every endpoint; the token is kept in local storage.
- `catalog/`, `auth/`: React contexts loaded once.
- `components/`: the stone card, the searchable picker (gems, colours, countries with flags),
  the status switch, photo with an authorised fetch.
- `pages/`: lookup, inventory (filters kept in the URL, so a filtered view can be bookmarked),
  add/edit form, account with charts.
- One hand-written stylesheet. Price is always on the brass band; status colours (green
  available, amber pending, grey sold) always come with a word, never colour alone.

## Tools

| Tool | Reads | Writes |
|---|---|---|
| `tools/importer` (Python) | A seller's `.xlsx`/`.csv`, any column names | Stones through the API; PDF price list; Excel workbook |
| `tools/labels` (C#) | The CSV export, or the API directly | Printable A4 sheets of QR stickers (HTML with vector QR codes) |
| `tools/pocket` (C++) | The CSV export | The stone card in a terminal |

The CSV export is the shared format between the API and the tools; its columns are fixed in
`CsvExporter.java` and each tool's tests use that exact header.

## Building and checking

`.github/workflows/ci.yml` runs on every push: Maven `verify`, Vitest and the production build,
pytest, `dotnet test`, CMake and CTest on Linux, Windows and macOS, and both Docker image builds.
