using System.Text.Json;
using System.Threading.Channels;

public sealed class AuthorizationEvents : BackgroundService
{
    // Bounded best-effort telemetry. Never block the application or replay a decision.
    private readonly Channel<(string Trace, bool Allowed)> pending =
        Channel.CreateBounded<(string, bool)>(new BoundedChannelOptions(64) { SingleReader = true });

    public void Report(string trace, bool allowed) => pending.Writer.TryWrite((trace, allowed));

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        using var client = new HttpClient(new SocketsHttpHandler { AllowAutoRedirect = false })
        {
            Timeout = TimeSpan.FromSeconds(2)
        };
        await foreach (var entry in pending.Reader.ReadAllAsync(stoppingToken))
        {
            // Known-length content is required by the gateway. Never serialize HTTP context.
            var payload = JsonSerializer.SerializeToUtf8Bytes(new
            {
                service = "api", @event = "authorization", trace_id = entry.Trace,
                outcome = entry.Allowed ? "ok" : "rejected",
                level = entry.Allowed ? "info" : "warn"
            });
            using var body = new ByteArrayContent(payload);
            body.Headers.ContentType = new("application/json");
            try
            {
                using var response = await client.PostAsync("http://log-gateway:8080/events", body, stoppingToken);
            }
            catch (Exception error) when (error is HttpRequestException or OperationCanceledException)
            {
                // A lost event cannot change the response or trigger an application retry.
            }
        }
    }
}
