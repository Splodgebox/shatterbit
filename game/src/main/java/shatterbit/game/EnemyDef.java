package shatterbit.game;

import java.util.List;

public record EnemyDef(String name, int maxHp, int armour, List<Intent> pattern, PhaseTwo phaseTwo, List<Part> parts) {
    public record PhaseTwo(int armour, List<Intent> pattern, String announcement) {
        public PhaseTwo {
            if (armour < 0) throw new IllegalArgumentException("armour must be >= 0");
            if (pattern == null || pattern.isEmpty()) throw new IllegalArgumentException("pattern must not be empty");
            pattern = List.copyOf(pattern);
        }
    }

    public EnemyDef {
        if (maxHp <= 0) throw new IllegalArgumentException("maxHp must be > 0");
        if (armour < 0) throw new IllegalArgumentException("armour must be >= 0");
        if (pattern == null || pattern.isEmpty()) throw new IllegalArgumentException("pattern must not be empty");
        parts = parts == null ? List.of() : List.copyOf(parts);
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Part p : parts) {
            if (!ids.add(p.id())) throw new IllegalArgumentException("two parts share the id " + p.id());
        }
        List<Intent> all = new java.util.ArrayList<>(pattern);
        if (phaseTwo != null) all.addAll(phaseTwo.pattern());
        for (Intent i : all) {
            if (i.part() != null && !ids.contains(i.part())) {
                throw new IllegalArgumentException(name + ": a move uses unknown part " + i.part());
            }
        }
    }

    public EnemyDef(String name, int maxHp, int armour, List<Intent> pattern, PhaseTwo phaseTwo) {
        this(name, maxHp, armour, pattern, phaseTwo, List.of());
    }

    public EnemyDef(String name, int maxHp, int armour, List<Intent> pattern) {
        this(name, maxHp, armour, pattern, null, List.of());
    }

    public Part part(String id) {
        for (Part p : parts) if (p.id().equals(id)) return p;
        return null;
    }

    public static final EnemyDef SENTINEL = new EnemyDef("Sentinel", 72, 1, List.of(
            Intent.attack(10).by("left"),
            Intent.guard(6),
            Intent.attack(12).by("right"),
            Intent.charge().by("right"),
            Intent.attack(20).by("right")),
            null,
            List.of(new Part("left", "Left arm", 10), new Part("right", "Right arm", 15)));

    public static final EnemyDef WISP = new EnemyDef("Wisp", 40, 0, List.of(
            Intent.attack(5, 2).by("left"),
            Intent.attack(9),
            Intent.attack(3, 5).by("right")),
            null,
            List.of(new Part("left", "Left tendril", 10, 2), new Part("right", "Right tendril", 10, 2)));

    public static final EnemyDef SCUTTLER = new EnemyDef("Scuttler", 54, 1, List.of(
            Intent.attack(4, 3).by("pincer"),
            Intent.guard(8).by("carapace"),
            Intent.attack(13).by("pincer"),
            Intent.attack(3, 2)),
            null,
            List.of(new Part("pincer", "Pincer", 14), new Part("carapace", "Carapace", 14)));

    public static final EnemyDef WARDEN = new EnemyDef("Warden", 80, 3, List.of(
            Intent.guard(12).by("shield"),
            Intent.attack(13).by("hammer"),
            Intent.guard(8).by("shield"),
            Intent.charge().by("hammer"),
            Intent.attack(28).by("hammer")),
            null,
            List.of(new Part("shield", "Tower shield", 18), new Part("hammer", "Hammer arm", 24)));

    public static final EnemyDef KNIGHT = new EnemyDef("Corrupted Knight", 140, 2, List.of(
            Intent.attack(9).by("sword"),
            Intent.attack(5, 2).by("sword"),
            Intent.guard(10).by("pauldrons"),
            Intent.charge().by("horns"),
            Intent.attack(22).by("horns")),
            new PhaseTwo(0, List.of(
                    Intent.attack(4, 3).by("sword"),
                    Intent.attack(14).by("sword"),
                    Intent.guard(8).by("pauldrons"),
                    Intent.attack(3, 5),
                    Intent.charge().by("horns"),
                    Intent.attack(28).by("horns")),
                    "The corruption breaks through"),
            List.of(new Part("sword", "Sword arm", 30), new Part("horns", "Horns", 16),
                    new Part("pauldrons", "Pauldrons", 20)));
}
