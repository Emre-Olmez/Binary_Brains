using System.Text.Json;
using Xunit;

public sealed class LogTests
{
    private static readonly HttpClient Client = new() { Timeout = TimeSpan.FromSeconds(4) };

    [Theory]
    [InlineData("ngo-a", 200, "ok")]
    [InlineData("ngo-b", 403, "rejected")]
    public async Task Logging_is_separate_from_authorization(string account, int expected, string outcome)
    {
        var outage = Environment.GetEnvironmentVariable("EXPECT_LOG_OUTAGE") == "1";
        if (outage)
        {
            var error = await Record.ExceptionAsync(async () =>
            {
                using var response = await Client.GetAsync("http://log-gateway:8080/health");
            });
            Assert.True(error is HttpRequestException or TaskCanceledException,
                "Expected log gateway to be stopped");
        }

        using var request = new HttpRequestMessage(HttpMethod.Get,
            "http://api:8080/v1/organizations/ngo-a?probe=synthetic");
        request.Headers.Add("X-Demo-Account", account);
        request.Headers.Add("X-Trace-Id", "untrusted");
        using var decision = await Client.SendAsync(request);
        Assert.Equal(expected, (int)decision.StatusCode);
        var trace = Assert.Single(decision.Headers.GetValues("X-Trace-Id"));
        Assert.Matches("^[0-9a-f]{32}$", trace);
        if (outage) return;

        var url = $"http://log-ui:8080/select/logsql/query?query=trace_id%3A%3D%22{trace}%22&limit=2";
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(20));
        string output;
        while (string.IsNullOrWhiteSpace(output = await Client.GetStringAsync(url, timeout.Token)))
            await Task.Delay(300, timeout.Token);

        using var record = JsonDocument.Parse(output);
        var row = record.RootElement;
        var allowed = new HashSet<string> { "service", "event", "trace_id", "outcome", "level",
            "environment", "_msg", "_time", "_stream", "_stream_id" };
        Assert.All(row.EnumerateObject(), field => Assert.Contains(field.Name, allowed));
        Assert.Equal(trace, row.GetProperty("trace_id").GetString());
        Assert.Equal("api", row.GetProperty("service").GetString());
        Assert.Equal("authorization", row.GetProperty("event").GetString());
        Assert.Equal("authorization", row.GetProperty("_msg").GetString());
        Assert.Equal(outcome, row.GetProperty("outcome").GetString());
        Assert.Equal("local", row.GetProperty("environment").GetString());
        Assert.Equal(expected == 200 ? "info" : "warn", row.GetProperty("level").GetString());
        Assert.DoesNotContain("synthetic", output);
        Assert.DoesNotContain(account, output);
    }
}
