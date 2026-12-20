using System.Text.Json.Serialization;

// Jury demo slice: in-memory store, seeded with synthetic actors. Resets on restart.
// Money is kept in kuruş, distance in metres, points as whole numbers.
public static class Demo
{
    public const long KurusPerPoint = 10; // 1 puan → 10 kuruş (örnek sözleşme)

    public static void Map(WebApplication app)
    {
        var store = new DemoStore();
        var api = app.MapGroup("/api");

        api.MapGet("/actors", () => store.Actors());
        api.MapGet("/view", (HttpRequest r) => Run(r, store, a => store.View(a)));
        api.MapPost("/demo/reset", () => { store.Reset(); return Results.Ok(); });

        api.MapPost("/events", (HttpRequest r, NewEvent body) =>
            Run(r, store, a => store.CreateEvent(a, body)));
        api.MapPost("/events/{id}/join", (HttpRequest r, string id) =>
            Run(r, store, a => store.Join(a, id)));
        api.MapPost("/events/{id}/activities", (HttpRequest r, string id, NewActivity body) =>
            Run(r, store, a => store.RecordActivity(a, id, body, Key(r))));
        api.MapPost("/events/{id}/sponsor-requests", (HttpRequest r, string id, NewSponsorRequest body) =>
            Run(r, store, a => store.RequestSponsor(a, id, body)));
        api.MapPost("/events/{id}/sponsorships", (HttpRequest r, string id, NewSponsorship body) =>
            Run(r, store, a => store.Sponsor(a, id, body.AmountTl, null)));
        api.MapPost("/sponsor-requests/{id}/accept", (HttpRequest r, string id, NewSponsorship body) =>
            Run(r, store, a => store.AcceptRequest(a, id, body.AmountTl)));
        api.MapPost("/sponsor-requests/{id}/decline", (HttpRequest r, string id) =>
            Run(r, store, a => store.DeclineRequest(a, id)));
        api.MapPost("/events/{id}/donations", (HttpRequest r, string id, NewDonation body) =>
            Run(r, store, a => store.Donate(a, id, body.Points, Key(r))));
    }

    static string? Key(HttpRequest r) => r.Headers["Idempotency-Key"].FirstOrDefault();

    static IResult Run(HttpRequest r, DemoStore store, Func<Actor, object> action)
    {
        var actor = store.Find(r.Headers["X-Demo-Actor"].FirstOrDefault());
        if (actor is null) return Results.Json(new { error = "Rol seçilmedi." }, statusCode: 401);
        try { return Results.Ok(action(actor)); }
        catch (DemoRuleException e) { return Results.Json(new { error = e.Message }, statusCode: e.Status); }
    }
}

public sealed class DemoRuleException(string message, int status = 400) : Exception(message)
{
    public int Status { get; } = status;
}

public record Actor(string Id, string Role, string Name, string Subtitle);
public record NewEvent(string Title, string Description, string Sport, double GoalKm, DateOnly StartsOn, DateOnly EndsOn, string Location);
public record NewActivity(double Km);
public record NewSponsorRequest(string CompanyId, long AmountTl, string Message);
public record NewSponsorship(long AmountTl);
public record NewDonation(long Points);

public sealed class DemoStore
{
    readonly object gate = new();
    readonly List<Actor> actors =
    [
        new("user-ayse", "user", "Ayşe Yılmaz", "Katılımcı"),
        new("user-mert", "user", "Mert Kaya", "Katılımcı"),
        new("ngo-a", "ngo", "Yeşil Adım Derneği", "STK · çevre"),
        new("ngo-b", "ngo", "Umut Kitaplığı Vakfı", "STK · eğitim"),
        new("company-a", "company", "Anadolu Enerji A.Ş.", "Firma"),
        new("company-b", "company", "Kuzey Gıda A.Ş.", "Firma"),
    ];

    List<Event> events = [];
    List<Participation> participations = [];
    List<Activity> activities = [];
    List<SponsorRequest> requests = [];
    List<Sponsorship> sponsorships = [];
    List<Donation> donations = [];
    Dictionary<string, object> replies = [];
    int seq;
    const string SeedDonor = "seed-community";

    public DemoStore() => Reset();

    public IEnumerable<Actor> Actors() => actors;
    public Actor? Find(string? id) => actors.FirstOrDefault(a => a.Id == id);
    string Next(string prefix) => $"{prefix}-{++seq}";
    string NameOf(string id) => actors.First(a => a.Id == id).Name;

    public void Reset()
    {
        lock (gate)
        {
            seq = 100;
            events = [];
            participations = [];
            activities = [];
            requests = [];
            sponsorships = [];
            donations = [];
            replies = [];
            var today = DateOnly.FromDateTime(DateTime.UtcNow.AddHours(3));
            events.Add(new Event("event-a", "ngo-a", "Burdur Gölü için 5 km",
                "Her kilometre göl kıyısı temizliği ve fidan dikimi için.", "running", 5_000,
                today.AddDays(-1), today.AddDays(29), "Burdur Gölü sahili"));
            events.Add(new Event("event-b", "ngo-b", "Kitap için pedal",
                "Köy okullarına kitap götürmek için 30 km bisiklet.", "cycling", 30_000,
                today, today.AddDays(14), "Uzaktan katılım"));
            sponsorships.Add(new Sponsorship("sp-1", "event-a", "company-a", 50_000, DateTime.UtcNow.AddDays(-1)));
            // Labelled synthetic history so the jury flow closes at 1.000 puan → 100 TL.
            donations.Add(new Donation("don-seed", SeedDonor, "event-a", "ngo-a", 970, 970 * Demo.KurusPerPoint, DateTime.UtcNow.AddHours(-20)));
            requests.Add(new SponsorRequest("rq-1", "event-b", "ngo-b", "company-a", 30_000,
                "Kitap kampanyamıza sponsor olur musunuz?", "pending", DateTime.UtcNow));
        }
    }

    static long Rate(string sport) => sport switch
    {
        "walking" or "running" => 10, // 1 km → 10 puan
        "cycling" => 5,               // 1 km → 5 puan
        _ => throw new DemoRuleException("Desteklenmeyen spor.")
    };

    static void Require(Actor a, string role)
    {
        if (a.Role != role) throw new DemoRuleException("Bu işlem bu rol için değil.", 403);
    }

    Event Get(string id) => events.FirstOrDefault(e => e.Id == id)
        ?? throw new DemoRuleException("Etkinlik bulunamadı.", 404);

    long Pledged(string eventId) => sponsorships.Where(s => s.EventId == eventId).Sum(s => s.AmountKurus);
    long Transferred(string eventId) => donations.Where(d => d.EventId == eventId).Sum(d => d.AmountKurus);
    long Earned(string userId, string eventId) => activities.Where(x => x.UserId == userId && x.EventId == eventId).Sum(x => x.Points);
    long Given(string userId, string eventId) => donations.Where(d => d.UserId == userId && d.EventId == eventId).Sum(d => d.Points);
    long Progress(string userId, string eventId) => activities.Where(x => x.UserId == userId && x.EventId == eventId).Sum(x => x.CountedMetres);

    public object CreateEvent(Actor a, NewEvent b)
    {
        Require(a, "ngo");
        if (string.IsNullOrWhiteSpace(b.Title)) throw new DemoRuleException("Başlık gerekli.");
        if (b.GoalKm is <= 0 or > 1000) throw new DemoRuleException("Kişi başı hedef 0–1000 km olmalı.");
        if (b.EndsOn < b.StartsOn) throw new DemoRuleException("Bitiş başlangıçtan önce olamaz.");
        Rate(b.Sport);
        lock (gate)
        {
            var e = new Event(Next("event"), a.Id, b.Title.Trim(), (b.Description ?? "").Trim(), b.Sport,
                (long)Math.Round(b.GoalKm * 1000), b.StartsOn, b.EndsOn, (b.Location ?? "").Trim());
            events.Add(e);
            return new { e.Id };
        }
    }

    public object Join(Actor a, string eventId)
    {
        Require(a, "user");
        lock (gate)
        {
            var e = Get(eventId);
            if (participations.Any(p => p.UserId == a.Id && p.EventId == eventId))
                return new { joined = true };
            participations.Add(new Participation(a.Id, eventId, DateTime.UtcNow));
            return new { joined = true };
        }
    }

    public object RecordActivity(Actor a, string eventId, NewActivity b, string? key)
    {
        Require(a, "user");
        if (b.Km is <= 0 or > 200) throw new DemoRuleException("Mesafe 0–200 km olmalı.");
        lock (gate)
        {
            if (key != null && replies.TryGetValue($"act:{a.Id}:{key}", out var prior)) return prior;
            var e = Get(eventId);
            if (!participations.Any(p => p.UserId == a.Id && p.EventId == eventId))
                throw new DemoRuleException("Önce etkinliğe katıl. Katılım tek başına puan getirmez.", 409);
            var metres = (long)Math.Round(b.Km * 1000);
            var counted = Math.Min(metres, Math.Max(0, e.GoalMetres - Progress(a.Id, eventId)));
            var points = counted * Rate(e.Sport) / 1000;
            activities.Add(new Activity(Next("act"), a.Id, eventId, metres, counted, points, DateTime.UtcNow));
            object reply = new { metres, counted, points };
            if (key != null) replies[$"act:{a.Id}:{key}"] = reply;
            return reply;
        }
    }

    public object RequestSponsor(Actor a, string eventId, NewSponsorRequest b)
    {
        Require(a, "ngo");
        if (b.AmountTl is <= 0 or > 10_000_000) throw new DemoRuleException("Tutar geçersiz.");
        lock (gate)
        {
            var e = Get(eventId);
            if (e.NgoId != a.Id) throw new DemoRuleException("Yalnız kendi etkinliğin için teklif gönderebilirsin.", 403);
            if (Find(b.CompanyId)?.Role != "company") throw new DemoRuleException("Firma bulunamadı.", 404);
            var r = new SponsorRequest(Next("rq"), eventId, a.Id, b.CompanyId, b.AmountTl * 100,
                (b.Message ?? "").Trim(), "pending", DateTime.UtcNow);
            requests.Add(r);
            return new { r.Id };
        }
    }

    public object Sponsor(Actor a, string eventId, long amountTl, string? requestId)
    {
        Require(a, "company");
        if (amountTl is <= 0 or > 10_000_000) throw new DemoRuleException("Tutar geçersiz.");
        lock (gate)
        {
            Get(eventId);
            var s = new Sponsorship(Next("sp"), eventId, a.Id, amountTl * 100, DateTime.UtcNow);
            sponsorships.Add(s);
            return new { s.Id };
        }
    }

    public object AcceptRequest(Actor a, string requestId, long amountTl)
    {
        Require(a, "company");
        lock (gate)
        {
            var i = requests.FindIndex(r => r.Id == requestId && r.CompanyId == a.Id);
            if (i < 0) throw new DemoRuleException("Teklif bulunamadı.", 404);
            if (requests[i].Status != "pending") throw new DemoRuleException("Teklif zaten yanıtlandı.", 409);
            var amount = amountTl > 0 ? amountTl : requests[i].AmountKurus / 100;
            var result = Sponsor(a, requests[i].EventId, amount, requestId);
            requests[i] = requests[i] with { Status = "accepted" };
            return result;
        }
    }

    public object DeclineRequest(Actor a, string requestId)
    {
        Require(a, "company");
        lock (gate)
        {
            var i = requests.FindIndex(r => r.Id == requestId && r.CompanyId == a.Id);
            if (i < 0) throw new DemoRuleException("Teklif bulunamadı.", 404);
            if (requests[i].Status != "pending") throw new DemoRuleException("Teklif zaten yanıtlandı.", 409);
            requests[i] = requests[i] with { Status = "declined" };
            return new { declined = true };
        }
    }

    public object Donate(Actor a, string eventId, long points, string? key)
    {
        Require(a, "user");
        if (points <= 0) throw new DemoRuleException("Bağışlanacak puanı gir.");
        lock (gate)
        {
            if (key != null && replies.TryGetValue($"don:{a.Id}:{key}", out var prior)) return prior;
            var e = Get(eventId);
            var available = Earned(a.Id, eventId) - Given(a.Id, eventId);
            if (points > available)
                throw new DemoRuleException($"Bu etkinlikte bağışlanabilir {available} puanın var.", 409);
            var amount = points * Demo.KurusPerPoint;
            if (amount > Pledged(eventId) - Transferred(eventId))
                throw new DemoRuleException("Sponsor bütçesi bu bağışı karşılamıyor. STK yeni sponsor bulmalı.", 409);
            var d = new Donation(Next("don"), a.Id, eventId, e.NgoId, points, amount, DateTime.UtcNow);
            donations.Add(d);
            object reply = new { d.Id, points, amountKurus = amount, ngo = NameOf(e.NgoId) };
            if (key != null) replies[$"don:{a.Id}:{key}"] = reply;
            return reply;
        }
    }

    public object View(Actor a)
    {
        lock (gate)
        {
            object EventCard(Event e) => new
            {
                e.Id, e.Title, e.Description, e.Sport, e.Location, e.StartsOn, e.EndsOn,
                e.GoalMetres, PointsPerKm = Rate(e.Sport),
                Ngo = new { Id = e.NgoId, Name = NameOf(e.NgoId) },
                Participants = participations.Count(p => p.EventId == e.Id),
                Sponsors = sponsorships.Where(s => s.EventId == e.Id).GroupBy(s => s.CompanyId)
                    .Select(g => new { Id = g.Key, Name = NameOf(g.Key), AmountKurus = g.Sum(s => s.AmountKurus) }),
                PledgedKurus = Pledged(e.Id),
                TransferredKurus = Transferred(e.Id),
                DonatedPoints = donations.Where(d => d.EventId == e.Id).Sum(d => d.Points),
                EarnedPoints = activities.Where(x => x.EventId == e.Id).Sum(x => x.Points),
                TotalMetres = activities.Where(x => x.EventId == e.Id).Sum(x => x.CountedMetres),
            };

            var companies = actors.Where(x => x.Role == "company").Select(x => new { x.Id, x.Name });
            switch (a.Role)
            {
                case "user":
                    return new
                    {
                        actor = a,
                        events = events.Select(e => new
                        {
                            card = EventCard(e),
                            joined = participations.Any(p => p.UserId == a.Id && p.EventId == e.Id),
                            progressMetres = Progress(a.Id, e.Id),
                            earned = Earned(a.Id, e.Id),
                            given = Given(a.Id, e.Id),
                        }),
                        activities = activities.Where(x => x.UserId == a.Id).OrderByDescending(x => x.At)
                            .Select(x => new { x.EventId, Event = Get(x.EventId).Title, x.Metres, x.CountedMetres, x.Points, x.At }),
                        donations = donations.Where(d => d.UserId == a.Id).OrderByDescending(d => d.At)
                            .Select(d => new { Event = Get(d.EventId).Title, Ngo = NameOf(d.NgoId), d.Points, d.AmountKurus, d.At }),
                    };
                case "ngo":
                    var mine = events.Where(e => e.NgoId == a.Id).ToList();
                    return new
                    {
                        actor = a,
                        companies,
                        events = mine.Select(e => new
                        {
                            card = EventCard(e),
                            participants = participations.Where(p => p.EventId == e.Id).Select(p => new
                            {
                                Name = NameOf(p.UserId), Metres = Progress(p.UserId, e.Id),
                                Earned = Earned(p.UserId, e.Id), Given = Given(p.UserId, e.Id)
                            }),
                        }),
                        requests = requests.Where(r => r.NgoId == a.Id).OrderByDescending(r => r.At)
                            .Select(r => new { r.Id, Event = Get(r.EventId).Title, Company = NameOf(r.CompanyId), r.AmountKurus, r.Status }),
                        donations = donations.Where(d => d.NgoId == a.Id).OrderByDescending(d => d.At)
                            .Select(d => new { Event = Get(d.EventId).Title, d.Points, d.AmountKurus, d.At,
                                Label = d.UserId == SeedDonor ? "önceki katılımcılar · kurgusal" : null }),
                        totals = new
                        {
                            PledgedKurus = mine.Sum(e => Pledged(e.Id)),
                            TransferredKurus = mine.Sum(e => Transferred(e.Id)),
                            Participants = participations.Count(p => mine.Any(e => e.Id == p.EventId)),
                        },
                    };
                default:
                    return new
                    {
                        actor = a,
                        events = events.Select(EventCard),
                        requests = requests.Where(r => r.CompanyId == a.Id).OrderByDescending(r => r.At)
                            .Select(r => new { r.Id, r.EventId, Event = Get(r.EventId).Title, Ngo = NameOf(r.NgoId), r.AmountKurus, r.Message, r.Status }),
                        sponsorships = sponsorships.Where(s => s.CompanyId == a.Id).OrderByDescending(s => s.At)
                            .Select(s => new
                            {
                                Event = Get(s.EventId).Title, Ngo = NameOf(Get(s.EventId).NgoId), s.AmountKurus,
                                // Share of points-funded transfers attributable to this company's pledge.
                                EventTransferredKurus = Transferred(s.EventId), EventPledgedKurus = Pledged(s.EventId),
                            }),
                        totals = new { PledgedKurus = sponsorships.Where(s => s.CompanyId == a.Id).Sum(s => s.AmountKurus) },
                    };
            }
        }
    }

    record Event(string Id, string NgoId, string Title, string Description, string Sport, long GoalMetres,
        DateOnly StartsOn, DateOnly EndsOn, string Location);
    record Participation(string UserId, string EventId, DateTime At);
    record Activity(string Id, string UserId, string EventId, long Metres, long CountedMetres, long Points, DateTime At);
    record SponsorRequest(string Id, string EventId, string NgoId, string CompanyId, long AmountKurus,
        string Message, string Status, DateTime At);
    record Sponsorship(string Id, string EventId, string CompanyId, long AmountKurus, DateTime At);
    record Donation(string Id, string UserId, string EventId, string NgoId, long Points, long AmountKurus, DateTime At);
}
