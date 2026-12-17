using System.Globalization;
using System.Net;
using System.Text;

namespace Gemstock.Labels;

public sealed record LabelOptions(
    string AppUrl,
    SheetLayout Layout,
    bool ShowPrice = false,
    int Skip = 0);

/// <summary>Builds a print-ready HTML page of QR stickers for stone parcels.</summary>
public static class LabelSheet
{
    /// <summary>The address a sticker's QR code opens: the stone's card in the Gemstock app.</summary>
    public static string StoneUrl(string appUrl, string code) =>
        $"{appUrl.TrimEnd('/')}/s/{Uri.EscapeDataString(code)}";

    /// <summary>Splits the labels into printed sheets, leaving the first <c>Skip</c> slots empty.</summary>
    public static IReadOnlyList<IReadOnlyList<StoneLabel?>> Pages(IReadOnlyList<StoneLabel> labels, LabelOptions options)
    {
        var skip = Math.Clamp(options.Skip, 0, options.Layout.PerSheet - 1);
        var slots = Enumerable.Repeat<StoneLabel?>(null, skip).Concat(labels).ToList();
        return slots.Chunk(options.Layout.PerSheet).Select(page => (IReadOnlyList<StoneLabel?>)page).ToList();
    }

    public static string Render(IReadOnlyList<StoneLabel> labels, LabelOptions options, DateTimeOffset? now = null)
    {
        var layout = options.Layout;
        var pages = Pages(labels, options);
        var html = new StringBuilder();
        html.Append($$"""
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <title>Gemstock labels ({{labels.Count}} stones)</title>
            <style>
            @page { size: A4; margin: 0; }
            * { box-sizing: border-box; }
            body { margin: 0; font-family: "Manrope", "Segoe UI", system-ui, sans-serif; color: #16213e; background: #e9edf5; }
            .note { max-width: 210mm; margin: 16px auto; font-size: 13px; line-height: 1.5; }
            .note strong { color: #1d3b8b; }
            .sheet { position: relative; width: {{Mm(SheetLayout.PageWidth)}}; height: {{Mm(SheetLayout.PageHeight)}}; margin: 0 auto 16px; background: #fff; box-shadow: 0 1px 4px rgba(22,33,62,.18); overflow: hidden; page-break-after: always; break-after: page; }
            .label { position: absolute; width: {{Mm(layout.LabelWidth)}}; height: {{Mm(layout.LabelHeight)}}; display: flex; align-items: center; gap: 2.5mm; padding: 2.5mm 3mm; overflow: hidden; }
            .label.compact { gap: 1.5mm; padding: 1.5mm 2mm; }
            .qr { flex: none; width: {{Mm(layout.LabelHeight - 5)}}; height: {{Mm(layout.LabelHeight - 5)}}; fill: #000; }
            .text { min-width: 0; display: flex; flex-direction: column; gap: .6mm; }
            .code { font-size: {{(layout.Compact ? "8.5pt" : "12.5pt")}}; font-weight: 800; letter-spacing: {{(layout.Compact ? "0" : ".02em")}}; line-height: 1.1; overflow-wrap: anywhere; }
            .gem { font-size: 8pt; font-weight: 600; line-height: 1.15; }
            .color { font-size: 7pt; color: #4a5675; line-height: 1.15; }
            .weight { font-size: {{(layout.Compact ? "7.5pt" : "9pt")}}; font-weight: 700; }
            .meta { display: flex; flex-wrap: wrap; gap: 1mm; align-items: center; margin-top: .4mm; }
            .lab { font-size: 6.5pt; font-weight: 700; border: .25mm solid #1d3b8b; color: #1d3b8b; border-radius: 1mm; padding: 0 1mm; }
            .price { font-size: 8.5pt; font-weight: 800; color: #8a6412; background: #fdf3d8; border-radius: 1mm; padding: 0 1mm; }
            @media screen { .label { outline: .2mm dashed #c9d1e3; } }
            @media print { body { background: #fff; } .note { display: none; } .sheet { margin: 0; box-shadow: none; } }
            </style>
            </head>
            <body>
            <p class="note"><strong>{{labels.Count}} labels on {{pages.Count}} sheet{{(pages.Count == 1 ? "" : "s")}}</strong> ({{layout.Description}}).
            Print at 100% scale with "Fit to page" turned off. Scanning a label opens the stone in Gemstock.
            Made {{(now ?? DateTimeOffset.Now).ToString("d MMMM yyyy", CultureInfo.InvariantCulture)}}.</p>

            """);

        foreach (var page in pages)
        {
            html.Append("<section class=\"sheet\">\n");
            for (var slot = 0; slot < page.Count; slot++)
            {
                if (page[slot] is { } label)
                {
                    html.Append(RenderLabel(label, layout.Position(slot), options)).Append('\n');
                }
            }
            html.Append("</section>\n");
        }
        html.Append("</body>\n</html>\n");
        return html.ToString();
    }

    private static string RenderLabel(StoneLabel label, (double X, double Y) at, LabelOptions options)
    {
        var compact = options.Layout.Compact;
        var text = new StringBuilder();
        text.Append($"<span class=\"code\">{E(label.Code)}</span>");
        if (!compact)
        {
            text.Append($"<span class=\"gem\">{E(label.Gem)}</span>");
            if (label.Color is not null)
            {
                text.Append($"<span class=\"color\">{E(label.Color)}</span>");
            }
        }
        text.Append($"<span class=\"weight\">{E(label.WeightText())}</span>");

        var meta = new StringBuilder();
        if (label.Lab is not null && !compact)
        {
            meta.Append($"<span class=\"lab\">{E(label.Lab)}</span>");
        }
        if (options.ShowPrice)
        {
            meta.Append($"<span class=\"price\">{E(label.PriceText())}</span>");
        }
        if (meta.Length > 0)
        {
            text.Append($"<span class=\"meta\">{meta}</span>");
        }

        var url = StoneUrl(options.AppUrl, label.Code);
        return $"<div class=\"label{(compact ? " compact" : "")}\" style=\"left:{Mm(at.X)};top:{Mm(at.Y)}\" " +
               $"data-url=\"{E(url)}\">{QrSvg.Render(url)}<div class=\"text\">{text}</div></div>";
    }

    private static string Mm(double value) => value.ToString("0.##", CultureInfo.InvariantCulture) + "mm";

    private static string E(string value) => WebUtility.HtmlEncode(value);
}
