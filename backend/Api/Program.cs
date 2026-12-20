using Microsoft.EntityFrameworkCore;

if (args is ["--migrate"])
{
    await using var catalog = Catalog.Open(Database.ConnectionString(migration: true));
    await catalog.Database.MigrateAsync();
    return;
}

var builder = WebApplication.CreateBuilder(args);
builder.Logging.ClearProviders();
builder.Services.AddScoped(_ => Catalog.Open(Database.ConnectionString()));
builder.Services.AddSingleton<AuthorizationEvents>();
builder.Services.AddHostedService(sp => sp.GetRequiredService<AuthorizationEvents>());
var app = builder.Build();
app.MapGet("/health/live", () => Results.Ok());
app.MapGet("/health/ready", async (Catalog catalog, CancellationToken cancellation) =>
    await catalog.IsReady(cancellation) ? Results.Ok() : Results.StatusCode(503));

// Synthetic selectors must not provide access outside the isolated demo.
if (app.Environment.IsEnvironment("Demo"))
    app.MapGet("/v1/organizations/{id}", OrganizationAccess.Get);

await app.RunAsync();
