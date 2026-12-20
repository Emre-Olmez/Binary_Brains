using Microsoft.EntityFrameworkCore;
using Xunit;

public sealed class SchemaTests
{
    [Fact]
    public async Task Migration_seeds_catalog_once_with_application_read_only_grants()
    {
        await using var db = Catalog.Open(Database.ConnectionString());
        Assert.True(await db.IsReady(default));
        Assert.Equal(["company-a", "ngo-a", "ngo-b"],
            await db.Organizations.OrderBy(o => o.Id).Select(o => o.Id).ToArrayAsync());
        Assert.Equal(5, await db.Accounts.CountAsync());
        var writable = await db.Database.SqlQuery<bool>(
            $"""SELECT has_table_privilege('accounts','UPDATE') OR has_table_privilege('organizations','INSERT') AS "Value" """)
            .SingleAsync();
        Assert.False(writable);
    }

    [Fact]
    public async Task Missing_schema_is_not_ready()
    {
        var config = new Npgsql.NpgsqlConnectionStringBuilder(Database.ConnectionString())
        {
            SearchPath = "missing_schema"
        };
        await using var db = Catalog.Open(config.ConnectionString);
        Assert.False(await db.IsReady(default));
    }
}
