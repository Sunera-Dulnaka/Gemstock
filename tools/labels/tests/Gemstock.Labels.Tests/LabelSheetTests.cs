using System.Text.RegularExpressions;

namespace Gemstock.Labels.Tests;

public class LabelSheetTests
{
    private static readonly LabelOptions Options = new("https://gems.example.com/", SheetLayout.Standard);

    [Fact]
    public void QrCodesOpenTheStoneInTheApp()
    {
        Assert.Equal("https://gems.example.com/s/BS-0001", LabelSheet.StoneUrl("https://gems.example.com/", "BS-0001"));
        Assert.Equal("https://gems.example.com/s/RB%2F0002", LabelSheet.StoneUrl("https://gems.example.com", "RB/0002"));
    }

    [Fact]
    public void RendersOneLabelPerStoneWithItsDetails()
    {
        var html = LabelSheet.Render(Fixtures.Stones(), Options);
        Assert.Equal(3, Regex.Matches(html, "class=\"label\"").Count);
        Assert.Equal(3, Regex.Matches(html, "<svg class=\"qr\"").Count);
        Assert.Contains("data-url=\"https://gems.example.com/s/RB%2F0002\"", html);
        Assert.Contains(">Royal Blue<", html);
        Assert.Contains("class=\"lab\">GRS<", html);
        Assert.Contains(">12.40 ct, 6 pcs<", html);
        Assert.DoesNotContain("class=\"price\"", html);
    }

    [Fact]
    public void PriceOnlyWhenAskedFor()
    {
        var html = LabelSheet.Render(Fixtures.Stones(), Options with { ShowPrice = true });
        Assert.Contains("class=\"price\">$4,500<", html);
    }

    [Fact]
    public void TextIsEscaped()
    {
        var stone = Fixtures.Stones()[0] with { Gem = "<script>alert(1)</script>" };
        var html = LabelSheet.Render([stone], Options);
        Assert.DoesNotContain("<script>", html);
        Assert.Contains("&lt;script&gt;", html);
    }

    [Fact]
    public void FillsSheetsAndCanStartPartWayThroughOne()
    {
        var many = Enumerable.Range(1, 30).Select(n => Fixtures.Stones()[0] with { Code = $"BS-{n:0000}" }).ToList();

        var pages = LabelSheet.Pages(many, Options);
        Assert.Equal(2, pages.Count);
        Assert.Equal(21, pages[0].Count);
        Assert.Equal(9, pages[1].Count);

        var skipped = LabelSheet.Pages(many, Options with { Skip = 20 });
        Assert.Equal(3, skipped.Count);
        Assert.Null(skipped[0][19]);
        Assert.Equal("BS-0001", skipped[0][20]!.Code);
    }

    [Fact]
    public void LabelsSitWhereTheStickersAre()
    {
        var layout = SheetLayout.Standard;
        Assert.Equal((7.25, 15.15), layout.Position(0));
        var (x, y) = layout.Position(20);
        Assert.Equal(7.25 + 2 * 66.04, x, 3);
        Assert.Equal(15.15 + 6 * 38.1, y, 3);
        // The last sticker stays on the page.
        Assert.True(x + layout.LabelWidth <= SheetLayout.PageWidth);
        Assert.True(y + layout.LabelHeight <= SheetLayout.PageHeight);
        var small = SheetLayout.Small;
        var last = small.Position(small.PerSheet - 1);
        Assert.True(last.X + small.LabelWidth <= SheetLayout.PageWidth);
        Assert.True(last.Y + small.LabelHeight <= SheetLayout.PageHeight);
    }
}
