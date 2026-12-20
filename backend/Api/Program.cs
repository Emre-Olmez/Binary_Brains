using Microsoft.EntityFrameworkCore;

if (args is ["--migrate"])
{
    await using var catalog = Catalog.Open(Database.ConnectionString(migration: true));
    await catalog.Database.MigrateAsync();
    return;
}

// Demo web UI ships next to the API. Probe both the repo layout and the container layout.
var webRoot = new[] { "wwwroot", "Api/wwwroot" }.Select(Path.GetFullPath).FirstOrDefault(Directory.Exists);
var builder = WebApplication.CreateBuilder(new WebApplicationOptions { Args = args, WebRootPath = webRoot });
builder.Logging.ClearProviders();
builder.Services.AddScoped(_ => Catalog.Open(Database.ConnectionString()));
builder.Services.AddSingleton<AuthorizationEvents>();
builder.Services.AddHostedService(sp => sp.GetRequiredService<AuthorizationEvents>());
var app = builder.Build();
app.UseDefaultFiles();
app.UseStaticFiles();
app.MapGet("/health/live", () => Results.Ok());
app.MapGet("/health/ready", async (Catalog catalog, CancellationToken cancellation) =>
    await catalog.IsReady(cancellation) ? Results.Ok() : Results.StatusCode(503));

// Synthetic selectors must not provide access outside the isolated demo.
if (app.Environment.IsEnvironment("Demo"))
    app.MapGet("/v1/organizations/{id}", OrganizationAccess.Get);

// Jury demo slice: event, join, points, sponsorship and point donation. In-memory, synthetic data.
if (app.Environment.IsEnvironment("Demo") || app.Environment.IsDevelopment())
    Demo.Map(app);

await app.RunAsync();
