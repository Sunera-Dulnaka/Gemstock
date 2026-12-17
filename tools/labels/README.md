# gemstock-labels (C# / .NET 8)

Prints QR stickers for stone parcels. Stick one on each gem paper or box; at the exhibition,
scan it with any phone camera and the stone's card opens in Gemstock with its price, weight,
certificate and photo.

C# fits this job: a single self-contained executable for the Windows PCs most sellers use
in the office, with the QR encoding from the well-tested `QRCoder` library.

## Use it

Export your stones from the app (Inventory, then Export CSV), then:

```bash
dotnet run --project src/Gemstock.Labels -- --csv gemstock-stones.csv --app-url https://your-gemstock-address
```

or read them straight from your Gemstock server:

```bash
GEMSTOCK_PASSWORD=... dotnet run --project src/Gemstock.Labels -- \
  --api http://localhost:8080 --email you@example.com
```

Open `gemstock-labels.html` in a browser and print it at 100% scale, with "Fit to page" off.

| Option | What it does |
|---|---|
| `--layout l7160` | 21 stickers per A4 sheet, 63.5 x 38.1 mm (Avery L7160 and compatible). The default. |
| `--layout l7651` | 65 small stickers per A4 sheet, 38.1 x 21.2 mm (Avery L7651): code and weight only, for gem papers. |
| `--codes BS-0001,RB-0002` | Only these stones. Case and spaces do not matter. |
| `--price` | Shows the price. Off by default, because many sellers keep prices off the parcel. |
| `--include-sold` | Also prints sold stones (they are left out by default). |
| `--skip 5` | Leaves the first 5 stickers empty, to finish a part-used sheet. |
| `--app-url URL` | The Gemstock address the QR codes open (default `http://localhost:5173`). |
| `--out FILE` | Where to write the page (default `gemstock-labels.html`). |

Sold stones are left out, labels are sorted by code, and any code given with `--codes` that is not
found is reported.

## How it is built

```
src/Gemstock.Labels/
  CsvTable.cs     RFC 4180 reader (quoted commas, line breaks, Excel's byte order mark)
  StoneLabel.cs   one sticker's content, read from the Gemstock CSV export
  QrSvg.cs        the QR code as a single SVG path, sharp at any print size
  SheetLayout.cs  sticker sizes and positions on A4, in millimetres
  LabelSheet.cs   the printable HTML page
  GemstockApi.cs  signs in and downloads the export
  Options.cs      command line options and their error messages
tests/Gemstock.Labels.Tests/   28 xUnit tests
```

Each QR code is drawn as vector rectangles, one per run of dark modules, so the printer gets
sharp edges rather than a scaled bitmap. The codes were checked by rendering the sheets in
Chromium and decoding every sticker with the ZXing and OpenCV QR readers.

## Build and test

```bash
dotnet build
dotnet test
dotnet publish src/Gemstock.Labels -c Release -r win-x64 --self-contained -p:PublishSingleFile=true
```

The last command makes one `gemstock-labels.exe` that runs on Windows without .NET installed.
