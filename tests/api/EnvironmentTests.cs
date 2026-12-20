using Npgsql;
using Xunit;

public sealed class EnvironmentTests
{
    [Fact]
    public async Task Docker_database_is_reachable_as_application_role()
    {
        await using var connection = new NpgsqlConnection(Database.ConnectionString());
        await connection.OpenAsync();
        Assert.Equal(new Version(18, 7), connection.PostgreSqlVersion);
        await using var command = new NpgsqlCommand(
            "SELECT current_user = 'bb_app' AND NOT has_schema_privilege('public','CREATE')", connection);
        Assert.Equal(true, await command.ExecuteScalarAsync());
    }
}
