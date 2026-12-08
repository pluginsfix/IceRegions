package pluginsfix.iceregions.domain;

import java.util.Collection;
import java.util.Set;

public final class RegionPolicy {
    private RegionPolicy() {
    }

    public static boolean canCreateInWorld(String worldName, Set<String> blockedWorlds) {
        return worldName != null && !blockedWorlds.contains(worldName);
    }

    public static boolean hasReachedLimit(int currentCount, int maxRegions) {
        return maxRegions >= 0 && currentCount >= maxRegions;
    }

    public static boolean canAddMember(int currentMembers, int maxMembers) {
        return maxMembers < 0 || currentMembers < maxMembers;
    }

    public static boolean overlapsAny(RegionBounds candidate, Collection<RegionRecord> existing) {
        for (RegionRecord record : existing) {
            if (candidate.overlaps(record.bounds())) {
                return true;
            }
        }
        return false;
    }
}
