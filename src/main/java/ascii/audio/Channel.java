package ascii.audio;

public enum Channel {
    MASTER("MASTER"),
    MUSIC("MUSIC"),
    EFFECTS("EFFECTS");

    public final String label;

    Channel(String label) {
        this.label = label;
    }
}
