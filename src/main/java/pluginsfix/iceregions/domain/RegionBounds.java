package pluginsfix.iceregions.domain;

public record RegionBounds(
        String world,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ
) {
    public static RegionBounds centered(String world, int cx, int cz, int radius, int worldMinY, int worldMaxY) {
        return new RegionBounds(
                world,
                cx - radius,
                worldMinY,
                cz - radius,
                cx + radius,
                worldMaxY - 1,
                cz + radius
        );
    }

    public boolean overlaps(RegionBounds other) {
        if (!world.equals(other.world)) {
            return false;
        }
        return minX <= other.maxX && maxX >= other.minX
                && minY <= other.maxY && maxY >= other.minY
                && minZ <= other.maxZ && maxZ >= other.minZ;
    }

    public boolean contains(String worldName, int x, int y, int z) {
        return world.equals(worldName)
                && x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }
}
