global using Xunit;

namespace Gemstock.Labels.Tests;

internal static class Fixtures
{
    /// <summary>A CSV exactly as the Gemstock API writes it (CsvExporter.java).</summary>
    public const string Export =
        "code,gem,color,weight_ct,pieces,shape,clarity,origin,treatment,dimensions,certified,cert_lab,cert_number," +
        "price,cost_price,currency,status,sold_price,location,notes\r\n" +
        "BS-0001,Blue Sapphire,Royal Blue,3.25,1,Oval,EYE_CLEAN,LK,Unheated,9.1 x 7.2 x 4.8 mm,yes,GRS,GRS2025-1," +
        "4500,3000,USD,AVAILABLE,,Box A,\"Bright, no window\"\r\n" +
        "RB/0002,Ruby,Pigeon Blood,1.1,1,Cushion,LOUPE_CLEAN,MM,,,no,,,9000,,USD,SOLD,8550,,\r\n" +
        "MS-0003,Moonstone,,12.4,6,Cabochon,,LK,,,no,,,480.5,,USD,PENDING,,,'=not a formula\r\n";

    public static IReadOnlyList<StoneLabel> Stones() => StoneLabel.FromExport(CsvTable.Parse(Export));
}
