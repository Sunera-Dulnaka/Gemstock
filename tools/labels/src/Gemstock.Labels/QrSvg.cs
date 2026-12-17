using System.Globalization;
using System.Text;
using QRCoder;

namespace Gemstock.Labels;

/// <summary>Draws a QR code as one SVG path: sharp at any print size and tiny in the file.</summary>
public static class QrSvg
{
    /// <summary>The module grid (true = dark), without the quiet zone.</summary>
    public static bool[,] Modules(string text)
    {
        using var generator = new QRCodeGenerator();
        using var data = generator.CreateQrCode(text, QRCodeGenerator.ECCLevel.M);
        var matrix = data.ModuleMatrix;
        // QRCoder includes a 4-module quiet zone; the label layout provides its own margin.
        const int quiet = 4;
        var size = matrix.Count - quiet * 2;
        var modules = new bool[size, size];
        for (var y = 0; y < size; y++)
        {
            for (var x = 0; x < size; x++)
            {
                modules[y, x] = matrix[y + quiet][x + quiet];
            }
        }
        return modules;
    }

    public static string Render(string text, string cssClass = "qr")
    {
        var modules = Modules(text);
        var size = modules.GetLength(0);
        var path = new StringBuilder();
        for (var y = 0; y < size; y++)
        {
            var x = 0;
            while (x < size)
            {
                if (!modules[y, x])
                {
                    x++;
                    continue;
                }
                var start = x;
                while (x < size && modules[y, x])
                {
                    x++;
                }
                // One rectangle per run of dark modules in the row.
                path.Append(CultureInfo.InvariantCulture, $"M{start} {y}h{x - start}v1h-{x - start}z");
            }
        }
        return $"<svg class=\"{cssClass}\" xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 {size} {size}\" " +
               $"shape-rendering=\"crispEdges\" role=\"img\" aria-label=\"QR code\"><path d=\"{path}\"/></svg>";
    }
}
