namespace Gemstock.Labels.Tests;

public class QrSvgTests
{
    [Fact]
    public void HasTheThreeFinderSquares()
    {
        var m = QrSvg.Modules("https://gems.example.com/s/BS-0001");
        var size = m.GetLength(0);
        Assert.Equal(0, (size - 21) % 4); // QR sizes are 21, 25, 29, ...
        foreach (var (row, col) in new[] { (0, 0), (0, size - 7), (size - 7, 0) })
        {
            for (var i = 0; i < 7; i++)
            {
                Assert.True(m[row, col + i]);     // top edge
                Assert.True(m[row + 6, col + i]); // bottom edge
                Assert.True(m[row + i, col]);     // left edge
            }
            Assert.False(m[row + 1, col + 1]);    // white ring
            Assert.True(m[row + 3, col + 3]);     // dark centre
        }
    }

    [Fact]
    public void RendersAScalableSvgPath()
    {
        var svg = QrSvg.Render("BS-0001");
        Assert.StartsWith("<svg class=\"qr\"", svg);
        Assert.Contains("viewBox=\"0 0 21 21\"", svg);
        Assert.Contains("shape-rendering=\"crispEdges\"", svg);
        Assert.Matches("d=\"(M\\d+ \\d+h\\d+v1h-\\d+z)+\"", svg);
    }
}
