using Npgsql;

public static class Database
{
    public static string ConnectionString(bool migration = false) => new NpgsqlConnectionStringBuilder
    {
        Host = "db",
        Database = "binary_brains",
        Username = migration ? "postgres" : "bb_app",
        Password = File.ReadAllText(migration ? "/run/admin/admin-password" : "/run/app-secret/password").Trim(),
        Timeout = 3,
        CommandTimeout = 5
    }.ConnectionString;
}
