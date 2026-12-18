namespace Gemstock.Labels;

/// <summary>Command line options for gemstock-labels.</summary>
public sealed record Options
{
    public string? CsvPath { get; init; }
    public string? ApiUrl { get; init; }
    public string? Email { get; init; }
    public string Output { get; init; } = "gemstock-labels.html";
    public string AppUrl { get; init; } = "http://localhost:5173";
    public string Layout { get; init; } = SheetLayout.Standard.Id;
    public bool ShowPrice { get; init; }
    public bool IncludeSold { get; init; }
    public int Skip { get; init; }
    public IReadOnlySet<string> Codes { get; init; } = new HashSet<string>();
    public bool Help { get; init; }

    public const string Usage = """
        gemstock-labels: print QR stickers for your stone parcels.
        Scanning a sticker opens that stone in Gemstock.

        From a CSV export (Inventory > Export CSV in the app):
          gemstock-labels --csv gemstock-stones.csv

        Straight from your Gemstock server (password from GEMSTOCK_PASSWORD, or asked for):
          gemstock-labels --api http://localhost:8080 --email you@example.com

        Options:
          --out FILE         Where to write the printable page (default gemstock-labels.html)
          --app-url URL      Address of the Gemstock app the QR codes open (default http://localhost:5173)
          --layout ID        l7160: 21 per A4, 63.5 x 38.1 mm (default)
                             l7651: 65 per A4, 38.1 x 21.2 mm, for gem papers
          --codes A,B,C      Only these stone codes
          --price            Show the price on the sticker (hidden by default)
          --include-sold     Also print sold stones
          --skip N           Leave the first N stickers empty, to reuse a part-used sheet
          --help             Show this help
        """;

    public static Options Parse(IReadOnlyList<string> args)
    {
        var options = new Options();
        for (var i = 0; i < args.Count; i++)
        {
            var arg = args[i];
            string Value() => i + 1 < args.Count && !args[i + 1].StartsWith("--", StringComparison.Ordinal)
                ? args[++i]
                : throw new ArgumentException($"{arg} needs a value.");

            options = arg switch
            {
                "--csv" => options with { CsvPath = Value() },
                "--api" => options with { ApiUrl = Value() },
                "--email" => options with { Email = Value() },
                "--out" or "-o" => options with { Output = Value() },
                "--app-url" => options with { AppUrl = Value() },
                "--layout" => options with { Layout = Value() },
                "--codes" => options with
                {
                    Codes = Value().Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
                        .Select(Normalize).ToHashSet(),
                },
                "--skip" => options with
                {
                    Skip = int.TryParse(Value(), out var skip) && skip >= 0
                        ? skip
                        : throw new ArgumentException("--skip needs a whole number, like 5."),
                },
                "--price" => options with { ShowPrice = true },
                "--include-sold" => options with { IncludeSold = true },
                "--help" or "-h" => options with { Help = true },
                _ => throw new ArgumentException($"Unknown option '{arg}'. Run with --help to see the options."),
            };
        }

        if (!options.Help && (options.CsvPath is null) == (options.ApiUrl is null))
        {
            throw new ArgumentException("Give either --csv FILE or --api URL. Run with --help for examples.");
        }
        if (!Uri.TryCreate(options.AppUrl, UriKind.Absolute, out var app) || app.Scheme is not ("http" or "https"))
        {
            throw new ArgumentException($"--app-url must be a web address like https://gemstock.example.com, not '{options.AppUrl}'.");
        }
        SheetLayout.Find(options.Layout);
        return options;
    }

    /// <summary>The same forgiving match the app uses: case and spaces do not matter.</summary>
    public static string Normalize(string code) =>
        string.Concat(code.Where(c => !char.IsWhiteSpace(c))).ToUpperInvariant();
}
