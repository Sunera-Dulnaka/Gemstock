namespace Gemstock.Labels.Tests;

public class OptionsTests
{
    [Fact]
    public void ReadsEveryOption()
    {
        var o = Options.Parse(["--csv", "s.csv", "--out", "l.html", "--app-url", "https://g.example", "--layout", "L7651",
            "--codes", "bs-0001, rb 0002", "--price", "--include-sold", "--skip", "4"]);
        Assert.Equal("s.csv", o.CsvPath);
        Assert.Equal("l.html", o.Output);
        Assert.Equal("L7651", o.Layout);
        Assert.Equal(new HashSet<string> { "BS-0001", "RB0002" }, o.Codes);
        Assert.True(o.ShowPrice);
        Assert.True(o.IncludeSold);
        Assert.Equal(4, o.Skip);
    }

    [Theory]
    [InlineData(new string[0], "either --csv")]
    [InlineData(new[] { "--csv", "a.csv", "--api", "http://x" }, "either --csv")]
    [InlineData(new[] { "--csv" }, "needs a value")]
    [InlineData(new[] { "--csv", "a.csv", "--layout", "big" }, "Unknown layout")]
    [InlineData(new[] { "--csv", "a.csv", "--app-url", "gems" }, "web address")]
    [InlineData(new[] { "--csv", "a.csv", "--skip", "-1" }, "whole number")]
    [InlineData(new[] { "--csv", "a.csv", "--colour" }, "Unknown option")]
    public void ExplainsMistakes(string[] args, string message)
    {
        var error = Assert.Throws<ArgumentException>(() => Options.Parse(args));
        Assert.Contains(message, error.Message);
    }

    [Fact]
    public void HelpNeedsNothingElse() => Assert.True(Options.Parse(["--help"]).Help);
}
