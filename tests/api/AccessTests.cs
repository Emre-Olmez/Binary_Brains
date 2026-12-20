using System.Text.Json.Nodes;
using Xunit;

public sealed class AccessTests
{
    private static readonly HttpClient Client = new() { BaseAddress = new Uri("http://api:8080/") };

    [Theory]
    [InlineData(null, 401)]
    [InlineData("unknown", 401)]
    [InlineData("participant", 403)]
    [InlineData("organizer", 403)]
    [InlineData("ngo-b", 403)]
    [InlineData("company-a", 403)]
    [InlineData("ngo-a", 200)]
    public async Task Contract_examples_match_real_access_decisions(string? account, int status)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, "v1/organizations/ngo-a");
        if (account != null) request.Headers.Add("X-Demo-Account", account);
        request.Headers.Add("X-Role", "ngo");
        using var response = await Client.SendAsync(request);
        Assert.Equal(status, (int)response.StatusCode);
        Assert.True(response.Headers.CacheControl?.NoStore);
        Assert.Matches("^[a-f0-9]{32}$", Assert.Single(response.Headers.GetValues("X-Trace-Id")));
        var media = status == 200 ? "application/json" : "application/problem+json";
        Assert.Equal(media, response.Content.Headers.ContentType?.MediaType);
        var spec = JsonNode.Parse(File.ReadAllText("/contracts/openapi.yaml"))!;
        var content = spec["paths"]!["/v1/organizations/{id}"]!["get"]!["responses"]![status.ToString()]!["content"]!;
        var expected = JsonNode.Parse(File.ReadAllText($"/contracts/examples/organization-{status}.json"));
        Assert.True(JsonNode.DeepEquals(expected, content[media]!["example"]));
        Assert.True(JsonNode.DeepEquals(expected, JsonNode.Parse(await response.Content.ReadAsStringAsync())));
        if (status == 401) Assert.NotEmpty(response.Headers.WwwAuthenticate);
    }

    [Theory]
    [InlineData("ngo-b", "ngo-b", 200)]
    [InlineData("company-a", "company-a", 200)]
    [InlineData("ngo-a", "company-a", 403)]
    [InlineData("ngo-a", "missing", 403)]
    [InlineData("ngo-b, ngo-a", "ngo-b", 401)]
    public async Task A_role_never_grants_access_to_another_organization(string account, string id, int status)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, $"v1/organizations/{id}");
        request.Headers.Add("X-Demo-Account", account);
        using var response = await Client.SendAsync(request);
        Assert.Equal(status, (int)response.StatusCode);
    }
}
