namespace Gemstock.Labels;

/// <summary>A sheet of stickers: label size and position on A4, in millimetres.</summary>
public sealed record SheetLayout(
    string Id,
    string Description,
    int Columns,
    int Rows,
    double LabelWidth,
    double LabelHeight,
    double Top,
    double Left,
    double ColumnPitch,
    double RowPitch,
    bool Compact)
{
    public const double PageWidth = 210;
    public const double PageHeight = 297;

    public int PerSheet => Columns * Rows;

    /// <summary>21 labels, 63.5 x 38.1 mm (Avery L7160 and compatible sheets).</summary>
    public static readonly SheetLayout Standard = new(
        "l7160", "21 per A4 sheet, 63.5 x 38.1 mm", 3, 7, 63.5, 38.1, 15.15, 7.25, 66.04, 38.1, Compact: false);

    /// <summary>65 small labels, 38.1 x 21.2 mm (Avery L7651), for gem papers and small boxes.</summary>
    public static readonly SheetLayout Small = new(
        "l7651", "65 per A4 sheet, 38.1 x 21.2 mm", 5, 13, 38.1, 21.2, 10.7, 4.75, 40.64, 21.2, Compact: true);

    public static IReadOnlyList<SheetLayout> All { get; } = [Standard, Small];

    public static SheetLayout Find(string id) =>
        All.FirstOrDefault(l => l.Id.Equals(id, StringComparison.OrdinalIgnoreCase))
        ?? throw new ArgumentException(
            $"Unknown layout '{id}'. Use one of: {string.Join(", ", All.Select(l => $"{l.Id} ({l.Description})"))}.");

    /// <summary>Top-left corner of the label in slot <paramref name="slot"/> (0-based, row by row).</summary>
    public (double X, double Y) Position(int slot)
    {
        var column = slot % Columns;
        var row = slot / Columns;
        return (Left + column * ColumnPitch, Top + row * RowPitch);
    }
}
