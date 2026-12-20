using System.Diagnostics;
using Microsoft.EntityFrameworkCore;

public static class OrganizationAccess
{
    public static async Task<IResult> Get(string id, HttpContext context, Catalog catalog,
        CancellationToken cancellation)
    {
        var trace = ActivityTraceId.CreateRandom().ToHexString();
        var headers = context.Response.Headers;
        headers["X-Trace-Id"] = trace;
        headers.CacheControl = "no-store";

        var selector = context.Request.Headers["X-Demo-Account"];
        var account = selector.Count == 1 && selector[0] is { Length: > 0 and <= 64 } key
            ? await catalog.Accounts.AsNoTracking().SingleOrDefaultAsync(a => a.Id == key, cancellation)
            : null;
        if (account == null)
        {
            headers.WWWAuthenticate = "Demo";
            return Problem(401, "Unauthorized");
        }

        // Do not reveal whether another organization exists.
        if (account.OrganizationId != id || account.Role is not ("company" or "ngo"))
            return Problem(403, "Forbidden");

        var organization = await catalog.Organizations.AsNoTracking()
            .SingleAsync(o => o.Id == id && o.Kind == account.Role, cancellation);
        return Results.Ok(organization);
    }

    private static IResult Problem(int status, string title) =>
        Results.Json(new { type = $"urn:bb:{title.ToLowerInvariant()}", title, status },
            contentType: "application/problem+json", statusCode: status);
}
