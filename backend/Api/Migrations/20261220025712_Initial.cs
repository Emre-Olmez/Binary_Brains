using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

#pragma warning disable CA1814 // Prefer jagged arrays over multidimensional

namespace Api.Migrations
{
    /// <inheritdoc />
    public partial class Initial : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.CreateTable(
                name: "organizations",
                columns: table => new
                {
                    Id = table.Column<string>(type: "text", nullable: false),
                    Kind = table.Column<string>(type: "text", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_organizations", x => x.Id);
                });

            migrationBuilder.CreateTable(
                name: "accounts",
                columns: table => new
                {
                    Id = table.Column<string>(type: "text", nullable: false),
                    Role = table.Column<string>(type: "text", nullable: false),
                    OrganizationId = table.Column<string>(type: "text", nullable: true)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_accounts", x => x.Id);
                    table.ForeignKey(
                        name: "FK_accounts_organizations_OrganizationId",
                        column: x => x.OrganizationId,
                        principalTable: "organizations",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.InsertData(
                table: "accounts",
                columns: new[] { "Id", "OrganizationId", "Role" },
                values: new object[,]
                {
                    { "organizer", null, "organizer" },
                    { "participant", null, "participant" }
                });

            migrationBuilder.InsertData(
                table: "organizations",
                columns: new[] { "Id", "Kind" },
                values: new object[,]
                {
                    { "company-a", "company" },
                    { "ngo-a", "ngo" },
                    { "ngo-b", "ngo" }
                });

            migrationBuilder.InsertData(
                table: "accounts",
                columns: new[] { "Id", "OrganizationId", "Role" },
                values: new object[,]
                {
                    { "company-a", "company-a", "company" },
                    { "ngo-a", "ngo-a", "ngo" },
                    { "ngo-b", "ngo-b", "ngo" }
                });

            migrationBuilder.Sql("GRANT SELECT ON accounts, organizations TO bb_app");
            migrationBuilder.CreateIndex(
                name: "IX_accounts_OrganizationId",
                table: "accounts",
                column: "OrganizationId");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "accounts");

            migrationBuilder.DropTable(
                name: "organizations");
        }
    }
}
