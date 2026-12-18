namespace Gemstock.Labels.Tests;

public class StoneLabelTests
{
    [Fact]
    public void ReadsTheGemstockExport()
    {
        var stones = Fixtures.Stones();
        Assert.Equal(3, stones.Count);

        var sapphire = stones[0];
        Assert.Equal("BS-0001", sapphire.Code);
        Assert.Equal("Blue Sapphire", sapphire.Gem);
        Assert.Equal("Royal Blue", sapphire.Color);
        Assert.Equal(3.25m, sapphire.WeightCt);
        Assert.Equal("GRS", sapphire.Lab);
        Assert.Equal("AVAILABLE", sapphire.Status);

        Assert.Null(stones[1].Lab);
        Assert.Equal("SOLD", stones[1].Status);
        Assert.Null(stones[2].Color);
    }

    [Theory]
    [InlineData(3.25, 1, "3.25 ct")]
    [InlineData(1.1, 1, "1.10 ct")]
    [InlineData(0.875, 1, "0.875 ct")]
    [InlineData(12.4, 6, "12.40 ct, 6 pcs")]
    public void WeightIsWrittenTheWayDealersReadIt(double weight, int pieces, string expected)
    {
        var label = Fixtures.Stones()[0] with { WeightCt = (decimal)weight, Pieces = pieces };
        Assert.Equal(expected, label.WeightText());
    }

    [Fact]
    public void PriceUsesTheSellersCurrency()
    {
        var stones = Fixtures.Stones();
        Assert.Equal("$4,500", stones[0].PriceText());
        Assert.Equal("$480.50", stones[2].PriceText());
        Assert.Equal("LKR 1,250,000", (stones[0] with { Price = 1_250_000, Currency = "LKR" }).PriceText());
    }

    [Fact]
    public void ExplainsWhatIsWrongWithAForeignFile()
    {
        var error = Assert.Throws<FormatException>(() =>
            StoneLabel.FromExport(CsvTable.Parse("Stone No,Wt\nA,1\n")));
        Assert.Contains("not a Gemstock export", error.Message);

        var badNumber = Assert.Throws<FormatException>(() =>
            StoneLabel.FromExport(CsvTable.Parse("code,gem,weight_ct,price\nA,Ruby,heavy,10\n")));
        Assert.Contains("Line 2", badNumber.Message);
    }
}
