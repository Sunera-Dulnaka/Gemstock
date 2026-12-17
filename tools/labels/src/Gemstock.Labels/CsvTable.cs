using System.Text;

namespace Gemstock.Labels;

/// <summary>A CSV file read into rows, with columns looked up by header name (RFC 4180).</summary>
public sealed class CsvTable
{
    private readonly Dictionary<string, int> _columns;

    public CsvTable(IReadOnlyList<string> header, IReadOnlyList<IReadOnlyList<string>> rows)
    {
        Header = header;
        Rows = rows;
        _columns = header
            .Select((name, index) => (name: name.Trim().ToLowerInvariant(), index))
            .GroupBy(c => c.name)
            .ToDictionary(g => g.Key, g => g.First().index);
    }

    public IReadOnlyList<string> Header { get; }
    public IReadOnlyList<IReadOnlyList<string>> Rows { get; }

    public bool Has(string column) => _columns.ContainsKey(column);

    /// <summary>The cell in <paramref name="row"/> under <paramref name="column"/>, or "" when missing.</summary>
    public string Get(IReadOnlyList<string> row, string column) =>
        _columns.TryGetValue(column, out var i) && i < row.Count ? Unguard(row[i]) : "";

    public static CsvTable Parse(string text)
    {
        var rows = ReadRecords(text).Where(r => r.Any(c => c.Length > 0)).ToList();
        if (rows.Count == 0)
        {
            throw new FormatException("The CSV file is empty.");
        }
        return new CsvTable(rows[0], rows.Skip(1).ToList());
    }

    /// <summary>
    /// The Gemstock export puts an apostrophe before text that starts with = + - or @ so that
    /// spreadsheets do not run it as a formula. Labels should show the original text.
    /// </summary>
    private static string Unguard(string value) =>
        value.Length > 1 && value[0] == '\'' && "=+-@".Contains(value[1]) ? value[1..] : value;

    private static IEnumerable<List<string>> ReadRecords(string text)
    {
        var record = new List<string>();
        var cell = new StringBuilder();
        var quoted = false;
        var i = 0;
        if (text.Length > 0 && text[0] == '\uFEFF')
        {
            i = 1; // byte order mark written by Excel
        }
        for (; i < text.Length; i++)
        {
            var c = text[i];
            if (quoted)
            {
                if (c == '"' && i + 1 < text.Length && text[i + 1] == '"')
                {
                    cell.Append('"');
                    i++;
                }
                else if (c == '"')
                {
                    quoted = false;
                }
                else
                {
                    cell.Append(c);
                }
            }
            else if (c == '"' && cell.Length == 0)
            {
                quoted = true;
            }
            else if (c == ',')
            {
                record.Add(cell.ToString());
                cell.Clear();
            }
            else if (c is '\r' or '\n')
            {
                if (c == '\r' && i + 1 < text.Length && text[i + 1] == '\n')
                {
                    i++;
                }
                record.Add(cell.ToString());
                cell.Clear();
                yield return record;
                record = new List<string>();
            }
            else
            {
                cell.Append(c);
            }
        }
        if (quoted)
        {
            throw new FormatException("The CSV file ends inside a quoted value.");
        }
        if (cell.Length > 0 || record.Count > 0)
        {
            record.Add(cell.ToString());
            yield return record;
        }
    }
}
