package org.hytalehq.economy.migration;

public record SchemaVersion(int major, int minor, int patch) implements Comparable<SchemaVersion> {

    public static final SchemaVersion INITIAL = new SchemaVersion(1, 0, 0);
    public static final SchemaVersion UNVERSIONED = new SchemaVersion(0, 0, 0);

    public static SchemaVersion parse(String version) {
        if (version == null || version.isEmpty()) {
            return UNVERSIONED;
        }
        String[] parts = version.split("\\.");
        return new SchemaVersion(
            Integer.parseInt(parts[0]),
            parts.length > 1 ? Integer.parseInt(parts[1]) : 0,
            parts.length > 2 ? Integer.parseInt(parts[2]) : 0
        );
    }

    @Override
    public int compareTo(SchemaVersion other) {
        int cmp = Integer.compare(this.major, other.major);
        if (cmp != 0) return cmp;
        cmp = Integer.compare(this.minor, other.minor);
        if (cmp != 0) return cmp;
        return Integer.compare(this.patch, other.patch);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
