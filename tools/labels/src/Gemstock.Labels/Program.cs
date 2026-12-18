using Gemstock.Labels;

try
{
    var options = Options.Parse(args);
    if (options.Help)
    {
        Console.WriteLine(Options.Usage);
        return 0;
    }

    var csv = options.CsvPath is not null
        ? await File.ReadAllTextAsync(options.CsvPath)
        : await DownloadAsync(options);

    var stones = StoneLabel.FromExport(CsvTable.Parse(csv))
        .Where(s => options.IncludeSold || s.Status != "SOLD")
        .Where(s => options.Codes.Count == 0 || options.Codes.Contains(Options.Normalize(s.Code)))
        .OrderBy(s => s.Code, StringComparer.OrdinalIgnoreCase)
        .ToList();

    if (stones.Count == 0)
    {
        Console.Error.WriteLine("No stones to print. Check --codes, or add --include-sold for sold stones.");
        return 2;
    }
    if (options.Codes.Count > stones.Count)
    {
        var found = stones.Select(s => Options.Normalize(s.Code)).ToHashSet();
        Console.Error.WriteLine($"Not found: {string.Join(", ", options.Codes.Where(c => !found.Contains(c)))}");
    }

    var layout = SheetLayout.Find(options.Layout);
    var labelOptions = new LabelOptions(options.AppUrl, layout, options.ShowPrice, options.Skip);
    await File.WriteAllTextAsync(options.Output, LabelSheet.Render(stones, labelOptions));

    var sheets = LabelSheet.Pages(stones, labelOptions).Count;
    Console.WriteLine($"Wrote {stones.Count} labels on {sheets} sheet{(sheets == 1 ? "" : "s")} to {options.Output}");
    Console.WriteLine("Open it in a browser and print at 100% scale.");
    return 0;
}
catch (Exception ex) when (ex is ArgumentException or FormatException or IOException or InvalidOperationException
                               or HttpRequestException or UnauthorizedAccessException)
{
    Console.Error.WriteLine($"Error: {ex.Message}");
    return 1;
}

static async Task<string> DownloadAsync(Options options)
{
    var email = options.Email ?? Environment.GetEnvironmentVariable("GEMSTOCK_EMAIL") ?? Prompt("Gemstock email: ");
    var password = Environment.GetEnvironmentVariable("GEMSTOCK_PASSWORD") ?? ReadPassword();
    using var http = new HttpClient { BaseAddress = new Uri(options.ApiUrl!), Timeout = TimeSpan.FromSeconds(30) };
    return await new GemstockApi(http).DownloadExportAsync(email, password);
}

static string Prompt(string label)
{
    Console.Write(label);
    return Console.ReadLine()?.Trim() ?? "";
}

static string ReadPassword()
{
    Console.Write("Gemstock password: ");
    if (Console.IsInputRedirected)
    {
        return Console.ReadLine() ?? "";
    }
    var password = new System.Text.StringBuilder();
    while (true)
    {
        var key = Console.ReadKey(intercept: true);
        if (key.Key == ConsoleKey.Enter)
        {
            Console.WriteLine();
            return password.ToString();
        }
        if (key.Key == ConsoleKey.Backspace && password.Length > 0)
        {
            password.Length--;
        }
        else if (!char.IsControl(key.KeyChar))
        {
            password.Append(key.KeyChar);
        }
    }
}
