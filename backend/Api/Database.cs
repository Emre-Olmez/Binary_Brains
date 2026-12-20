using Npgsql;

public static class Database
{
    public static string ConnectionString() => new NpgsqlConnectionStringBuilder
    {
        Host = "db",
        Database = "binary_brains",
        Username = "bb_app",
        Password = File.ReadAllText("/run/app-secret/password").Trim(),
        Timeout = 3,
        CommandTimeout = 5
    }.ConnectionString;
}
