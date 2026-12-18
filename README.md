# Gemstock

**Type a stone's code, see its price.** Gemstock is an inventory app for gemstone sellers. At an
exhibition, when a customer points at a stone, the seller types its code and the stone's card
appears at once: price, weight, clarity, origin, certificate and photo.

[![CI](https://github.com/Sunera-Dulnaka/Gemstock/actions/workflows/ci.yml/badge.svg)](https://github.com/Sunera-Dulnaka/Gemstock/actions/workflows/ci.yml)

![Looking up stone BS-0001: the card shows the price, specs and GRS certificate](docs/screenshots/lookup-result.png)

**New here? [See the 12-slide presentation](docs/presentation/Gemstock.pdf)** for the problem, how it works
(including the QR code method) and the languages behind it. Also as
[PowerPoint](docs/presentation/Gemstock.pptx).

## The problem

Gem sellers carry hundreds of stones to shows, each in a paper or box with a code. Their records
live in Excel. When a customer asks "how many carats, is it certified, what's the price?", the
seller has to scroll a spreadsheet while the customer waits. Gemstock makes that answer instant,
and keeps the whole stock, sales and value in one place.

## What a seller can do

- **Find any stone in a second.** One big search box. Codes match without caring about capitals,
  spaces or dashes (`bs0001` finds `BS-0001`), and matching codes appear while typing.
- **Add stones quickly.** Pick the gemstone (39 varieties, from blue sapphire to spinel and
  moonstone) and the next code is filled in for you. Colours follow the gem: Royal Blue and
  Cornflower for sapphire, Pigeon Blood for ruby. Clarity is Loupe clean, Eye clean or Not clean.
  Origin lists every country with its flag, with the main gem sources first (Sri Lanka,
  Mozambique, Thailand, Nigeria, Australia, India, Madagascar, Myanmar...).
- **Keep the certificate with the stone.** Mark it certified, choose the lab (GRS, GIA, Gübelin,
  SSEF, NGJA...) and upload the report as PDF, Word or an image.
- **Show the price clearly.** Every card has the price on its own highlighted band, with the price
  per carat. The cost price stays private and is never shown on the card.
- **Mark stones Available, Pending or Sold**, with the sold price.
- **See the business.** The account page shows the value and cost of stones in hand, sales and
  profit, value by gemstone and sales for the last six months.
- **Filter the inventory** by gemstone, weight, certificate, status, origin and price, then export
  it as CSV.
- **Hear a stone read aloud** in a natural voice through ElevenLabs (or the browser's own voice
  when no key is set), useful when busy with a customer.
- **Work from a phone.** The layout turns into a one-hand app with a bottom bar; after a search the
  card, with its price, fills the screen.

| Inventory | Account |
|---|---|
| ![Inventory with filters and totals](docs/screenshots/inventory.png) | ![Account page with value, sales and charts](docs/screenshots/account.png) |

| Add a stone | On a phone |
|---|---|
| ![Form to add a stone](docs/screenshots/add-stone.png) | ![Stone card on a phone](docs/screenshots/mobile-lookup.png) |

## Built with the right language for each job

| Part | Language | Why this language | Folder |
|---|---|---|---|
| API server | **Java 21**, Spring Boot 3.5 | Strong typing, mature security, JPA and database migrations for data that must not be lost | [`backend/`](backend) |
| Web app | **TypeScript**, React 19, Vite | Fast, typed UI that works on desktop and phone | [`web/`](web) |
| Excel importer and reports | **Python 3.13** | `openpyxl` reads real Excel sheets; `reportlab` draws PDF price lists | [`tools/importer/`](tools/importer) |
| QR sticker printer | **C#**, .NET 8 | One `.exe` for the Windows PCs most sellers use | [`tools/labels/`](tools/labels) |
| Offline lookup | **C++17** | A tiny native program for shows with no Wi-Fi, with a prefix tree for type-ahead | [`tools/pocket/`](tools/pocket) |
| Database schema | **SQL** (Flyway) | Versioned migrations for PostgreSQL | [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration) |
| Delivery | Docker, nginx, GitHub Actions | One command to run it all; every language built and tested on each push | [`docker-compose.yml`](docker-compose.yml), [`.github/workflows/`](.github/workflows) |

How the parts fit together is in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

### The tools around the app

- **Move from Excel in one command.** `gemstock import stock.xlsx` reads a seller's own sheet,
  whatever the columns are called ("Wt", "Stone No", "Cert", "Selling Price USD"), checks each row
  and adds the stones. It also prints a PDF stock list for the show table.
  [More](tools/importer/README.md)
- **QR stickers for every parcel.** `gemstock-labels` prints QR stickers on standard A4 sticker
  sheets. Scanning one with a phone camera opens that stone's card.
  [More](tools/labels/README.md)
- **Lookup with no internet.** `gemstock-pocket stones.csv` finds stones from the CSV export on a
  laptop with no connection. [More](tools/pocket/README.md)

![QR stickers for stone parcels](docs/screenshots/labels.png)

## Run it

### With Docker (everything in one command)

```bash
cp .env.example .env        # then set JWT_SECRET to a long random value
docker compose up --build
```

Open <http://localhost:8080> and sign in with the demo account **demo@gemstock.app** /
**gemstock123** (created because `.env` has `DEMO_DATA=true`). This runs PostgreSQL 17, the API and
the web app behind nginx.

### For development

Needs Java 21 and Node 22.

```bash
# API on http://localhost:8080, with an H2 database file in backend/data (no setup needed)
cd backend
DEMO_DATA=true mvn spring-boot:run

# Web app on http://localhost:5173 (passes /api to the API)
cd web
npm install
npm run dev
```

### Settings

| Variable | Default | Meaning |
|---|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | H2 file in `./data` | Use PostgreSQL by giving a `jdbc:postgresql://...` URL |
| `JWT_SECRET` | development value | Signs sign-in tokens. Set your own, at least 32 characters |
| `STORAGE_DIR` | `./data/uploads` | Where photos and certificates are kept |
| `DEMO_DATA` | `false` | `true` creates the demo account with 18 stones |
| `ELEVENLABS_API_KEY` | empty | Turns on the natural "Read aloud" voice |
| `ELEVENLABS_VOICE_ID` | `JBFqnCBsd6RMkjVDRZzb` | ElevenLabs voice ("George", a built-in voice) |

## API

Every `/api` route except sign-in and the catalogue needs `Authorization: Bearer <token>`.
Sellers only ever see their own stones.

| Method and path | Does |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Create an account or sign in; returns a token |
| `GET`, `PUT /api/me`; `PUT /api/me/password` | Profile, business name, currency, password |
| `GET /api/catalog` | Gemstones, colours, shapes, clarities, labs, countries |
| `GET /api/stones/lookup?code=` | One stone by code, forgiving case and separators |
| `GET /api/stones/suggest?prefix=` | Codes starting with what has been typed |
| `GET /api/stones/next-code?gemType=` | Next free code in the seller's series, such as `BS-0019` |
| `GET /api/stones` | Filtered, sorted, paged list with totals for the whole filter |
| `GET /api/stones/export.csv` | The same list as CSV |
| `POST`, `GET`, `PUT`, `DELETE /api/stones/{id}` | Create, read, update, delete |
| `PATCH /api/stones/{id}/status` | Available, Pending or Sold (with sold price) |
| `POST`, `GET`, `DELETE /api/stones/{id}/photo` and `/certificate` | Upload, view, remove files |
| `GET /api/stones/{id}/speech` | The stone read aloud, as MP3 (ElevenLabs) |
| `GET /api/stats` | Value, cost, sales, profit, by gemstone and by month |

## Quality

| Part | Tests |
|---|---|
| API | 34 tests: sign-in, every stone route, filters, totals, uploads, CSV, stats, speech (JUnit, MockMvc) |
| Web app | 14 tests: formatting, the picker, the stone card (Vitest, Testing Library) |
| Importer | 69 tests: headers, numbers, names, import plan, API client, PDF and Excel output (pytest) |
| Labels | 28 tests: CSV, layout, escaping, QR structure, options (xUnit) |
| Offline lookup | 11 unit tests plus 2 command line tests (CTest); also clean under AddressSanitizer |

GitHub Actions runs all of them on every push, builds the C++ tool on Linux, Windows and macOS,
and builds both Docker images.

Security choices: passwords hashed with BCrypt; stateless signed tokens; every stone query
scoped to the signed-in seller; uploads judged by their content (not their name) and stored under
random names outside the web root; CSV export guarded against spreadsheet formula injection.

## Stone photos

Each seller photographs their own stones and uploads them on the stone's page (a phone can use
its camera directly). Until a photo is added, the card shows a gem mark in the stone's colour, as
in the screenshots above. The demo can show real photos too: put files named after the gemstone,
such as `blue-sapphire.jpg`, in [`docs/demo-photos/`](docs/demo-photos), with their sources and
licences listed in its `CREDITS.md`.

## Project layout

```
backend/          Java API (Spring Boot): auth, stones, files, stats, speech, demo data
web/              React app: lookup, inventory, add/edit stone, account
tools/importer/   Python: Excel/CSV import, PDF and Excel reports
tools/labels/     C#: QR sticker sheets
tools/pocket/     C++: offline lookup from the CSV export
docs/             Architecture notes, screenshots, demo photos, presentation
```
