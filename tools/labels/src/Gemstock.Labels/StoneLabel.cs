using System.Globalization;

namespace Gemstock.Labels;

/// <summary>What one sticker shows.</summary>
public sealed record StoneLabel(
    string Code,
    string Gem,
    string? Color,
    decimal WeightCt,
    int Pieces,
    string? Shape,
    string? Origin,
    string? Lab,
    decimal Price,
    string Currency,
    string Status)
{
    private static readonly string[] Required = ["code", "gem", "weight_ct", "price"];

    /// <summary>Reads the stones from a Gemstock CSV export (Inventory, then Export CSV).</summary>
    public static IReadOnlyList<StoneLabel> FromExport(CsvTable table)
    {
        var missing = Required.Where(c => !table.Has(c)).ToList();
        if (missing.Count > 0)
        {
            throw new FormatException(
                $"This is not a Gemstock export: it has no {string.Join(", ", missing)} column. " +
                "Export it from Inventory > Export CSV in the app.");
        }

        var labels = new List<StoneLabel>();
        for (var n = 0; n < table.Rows.Count; n++)
        {
            var row = table.Rows[n];
            var code = table.Get(row, "code").Trim();
            if (code.Length == 0)
            {
                continue;
            }
            labels.Add(new StoneLabel(
                Code: code,
                Gem: table.Get(row, "gem").Trim(),
                Color: Blank(table.Get(row, "color")),
                WeightCt: Number(table.Get(row, "weight_ct"), "weight_ct", n + 2),
                Pieces: int.TryParse(table.Get(row, "pieces"), out var pieces) && pieces > 0 ? pieces : 1,
                Shape: Blank(table.Get(row, "shape")),
                Origin: Blank(table.Get(row, "origin")),
                Lab: table.Get(row, "certified").Equals("yes", StringComparison.OrdinalIgnoreCase)
                    ? Blank(table.Get(row, "cert_lab")) ?? "Certified"
                    : null,
                Price: Number(table.Get(row, "price"), "price", n + 2),
                Currency: Blank(table.Get(row, "currency")) ?? "USD",
                Status: Blank(table.Get(row, "status"))?.ToUpperInvariant() ?? "AVAILABLE"));
        }
        return labels;
    }

    /// <summary>"3.25 ct", or "12.40 ct, 6 pcs" for a parcel.</summary>
    public string WeightText()
    {
        var weight = WeightCt.ToString("0.00#", CultureInfo.InvariantCulture) + " ct";
        return Pieces > 1 ? $"{weight}, {Pieces} pcs" : weight;
    }

    public string PriceText()
    {
        var amount = Price.ToString(Price == decimal.Truncate(Price) ? "#,0" : "#,0.00", CultureInfo.InvariantCulture);
        return Currency == "USD" ? "$" + amount : $"{Currency} {amount}";
    }

    private static string? Blank(string value) => string.IsNullOrWhiteSpace(value) ? null : value.Trim();

    private static decimal Number(string value, string column, int line) =>
        decimal.TryParse(value, NumberStyles.Number, CultureInfo.InvariantCulture, out var number)
            ? number
            : throw new FormatException($"Line {line}: '{value}' in {column} is not a number.");
}
