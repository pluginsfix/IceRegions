package pluginsfix.iceregions.domain;

public record RegionRecord(
        String regionId,
        String ownerUuid,
        String ownerName,
        String tierId,
        String world,
        int coreX,
        int coreY,
        int coreZ,
        RegionBounds bounds
) {
    public String coreKey() {
        return world + ":" + coreX + ":" + coreY + ":" + coreZ;
    }
}
