package pluginsfix.iceregions.domain;

import java.util.List;

public record RegionTier(
        String id,
        String materialName,
        String displayName,
        List<String> lore,
        int radius,
        int maxMembers
) {
    public int size() {
        return radius * 2 + 1;
    }
}
