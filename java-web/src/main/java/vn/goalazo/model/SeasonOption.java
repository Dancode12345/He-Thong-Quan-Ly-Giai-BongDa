package vn.goalazo.model;

public final class SeasonOption {
    private final long id;
    private final String label;
    public SeasonOption(long id, String label) { this.id = id; this.label = label; }
    public long getId() { return id; }
    public String getLabel() { return label; }
}
