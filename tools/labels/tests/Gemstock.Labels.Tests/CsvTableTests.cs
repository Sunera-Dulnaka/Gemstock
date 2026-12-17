namespace Gemstock.Labels.Tests;

public class CsvTableTests
{
    [Fact]
    public void ReadsQuotedCommasAndLineBreaks()
    {
        var table = CsvTable.Parse("code,notes\n\"A,1\",\"line one\nline \"\"two\"\"\"\nB,plain");
        Assert.Equal(2, table.Rows.Count);
        Assert.Equal("A,1", table.Get(table.Rows[0], "code"));
        Assert.Equal("line one\nline \"two\"", table.Get(table.Rows[0], "notes"));
        Assert.Equal("plain", table.Get(table.Rows[1], "notes"));
    }

    [Fact]
    public void HeadersAreMatchedWithoutCaseAndMissingCellsAreEmpty()
    {
        var table = CsvTable.Parse("\uFEFFCode , Gem\r\nX\r\n");
        Assert.True(table.Has("code"));
        Assert.Equal("X", table.Get(table.Rows[0], "code"));
        Assert.Equal("", table.Get(table.Rows[0], "gem"));
        Assert.Equal("", table.Get(table.Rows[0], "price"));
    }

    [Fact]
    public void RemovesTheFormulaGuardTheExportAdds()
    {
        var table = CsvTable.Parse("notes\r\n'=SUM(A1)\r\n'plain quote\r\n");
        Assert.Equal("=SUM(A1)", table.Get(table.Rows[0], "notes"));
        Assert.Equal("'plain quote", table.Get(table.Rows[1], "notes"));
    }

    [Fact]
    public void RejectsBrokenFiles()
    {
        Assert.Throws<FormatException>(() => CsvTable.Parse(""));
        Assert.Throws<FormatException>(() => CsvTable.Parse("code\n\"never closed"));
    }
}
