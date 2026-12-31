package dev.gtnh.aecategories.core.group;

/** Stable installation address of one physical terminal part. */
public final class TerminalKey {

    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private final String side;
    private final String partType;

    public TerminalKey(int dimension, int x, int y, int z, String side, String partType) {
        if (side == null || side.isEmpty()) throw new IllegalArgumentException("side must not be empty");
        if (partType == null || partType.isEmpty()) throw new IllegalArgumentException("partType must not be empty");
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.side = side;
        this.partType = partType;
    }

    public int getDimension() { return dimension; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public String getSide() { return side; }
    public String getPartType() { return partType; }

    public String canonical() {
        return dimension + ":" + x + ":" + y + ":" + z + ":" + side + ":" + partType;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TerminalKey)) return false;
        TerminalKey key = (TerminalKey) other;
        return dimension == key.dimension && x == key.x && y == key.y && z == key.z
                && side.equals(key.side) && partType.equals(key.partType);
    }

    @Override
    public int hashCode() {
        int result = dimension;
        result = 31 * result + x;
        result = 31 * result + y;
        result = 31 * result + z;
        result = 31 * result + side.hashCode();
        result = 31 * result + partType.hashCode();
        return result;
    }

    @Override
    public String toString() { return canonical(); }
}
