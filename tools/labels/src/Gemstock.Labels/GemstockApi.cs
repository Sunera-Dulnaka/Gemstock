using System.Net.Http.Json;
using System.Text.Json;

namespace Gemstock.Labels;

/// <summary>Signs in to a Gemstock server and downloads the seller's CSV export.</summary>
public sealed class GemstockApi(HttpClient http)
{
    public async Task<string> DownloadExportAsync(string email, string password, CancellationToken cancel = default)
    {
        using var login = await http.PostAsJsonAsync("/api/auth/login", new { email, password }, cancel);
        if (!login.IsSuccessStatusCode)
        {
            throw new InvalidOperationException(await ErrorMessage(login, cancel));
        }
        using var auth = JsonDocument.Parse(await login.Content.ReadAsStringAsync(cancel));
        var token = auth.RootElement.GetProperty("token").GetString();

        using var request = new HttpRequestMessage(HttpMethod.Get, "/api/stones/export.csv");
        request.Headers.Authorization = new("Bearer", token);
        using var export = await http.SendAsync(request, cancel);
        if (!export.IsSuccessStatusCode)
        {
            throw new InvalidOperationException(await ErrorMessage(export, cancel));
        }
        return await export.Content.ReadAsStringAsync(cancel);
    }

    private static async Task<string> ErrorMessage(HttpResponseMessage response, CancellationToken cancel)
    {
        var body = await response.Content.ReadAsStringAsync(cancel);
        try
        {
            using var json = JsonDocument.Parse(body);
            if (json.RootElement.TryGetProperty("message", out var message) && message.GetString() is { } text)
            {
                return text;
            }
        }
        catch (JsonException)
        {
            // Not a Gemstock error body; fall back to the status line.
        }
        return $"The server answered {(int)response.StatusCode} {response.ReasonPhrase}.";
    }
}
