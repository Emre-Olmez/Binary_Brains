using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;
using Npgsql;

public sealed record Organization(string Id, string Kind);
public sealed record DemoAccount(string Id, string Role, string? OrganizationId);

public sealed class Catalog(DbContextOptions<Catalog> options) : DbContext(options)
{
    public DbSet<Organization> Organizations => Set<Organization>();
    public DbSet<DemoAccount> Accounts => Set<DemoAccount>();

    public static Catalog Open(string connectionString) =>
        new(new DbContextOptionsBuilder<Catalog>().UseNpgsql(connectionString).Options);

    protected override void OnModelCreating(ModelBuilder model)
    {
        var organizations = model.Entity<Organization>();
        organizations.ToTable("organizations");
        organizations.HasKey(o => o.Id);
        organizations.HasData(
            new Organization("company-a", "company"),
            new Organization("ngo-a", "ngo"),
            new Organization("ngo-b", "ngo"));

        var accounts = model.Entity<DemoAccount>();
        accounts.ToTable("accounts");
        accounts.HasKey(a => a.Id);
        accounts.HasOne<Organization>().WithMany()
            .HasForeignKey(a => a.OrganizationId).OnDelete(DeleteBehavior.Restrict);
        accounts.HasData(
            new DemoAccount("participant", "participant", null),
            new DemoAccount("organizer", "organizer", null),
            new DemoAccount("company-a", "company", "company-a"),
            new DemoAccount("ngo-a", "ngo", "ngo-a"),
            new DemoAccount("ngo-b", "ngo", "ngo-b"));
    }

    public async Task<bool> IsReady(CancellationToken cancellation)
    {
        try
        {
            // Materialize both shapes to catch missing columns as well as missing tables.
            return await Accounts.AsNoTracking().FirstOrDefaultAsync(a => a.Id == "participant", cancellation) != null
                && await Organizations.AsNoTracking().FirstOrDefaultAsync(o => o.Id == "ngo-a", cancellation) != null;
        }
        catch (NpgsqlException)
        {
            return false;
        }
    }
}

// Design-time metadata needs no cluster access.
public sealed class CatalogDesign : IDesignTimeDbContextFactory<Catalog>
{
    public Catalog CreateDbContext(string[] args) =>
        new(new DbContextOptionsBuilder<Catalog>().UseNpgsql().Options);
}
