package pluginsfix.iceregions.config;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import pluginsfix.iceregions.domain.RegionTier;

public final class RegionConfig {
    private final int maxRegionsPerPlayer;
    private final boolean requirePdc;
    private final Set<String> blockedWorlds;
    private final Map<String, RegionTier> tiersById;
    private final Map<Material, RegionTier> tiersByMaterial;

    public RegionConfig(FileConfiguration config) {
        this.maxRegionsPerPlayer = config.getInt("settings.max-regions-per-player", 3);
        this.requirePdc = config.getBoolean("settings.require-pdc", true);
        this.blockedWorlds = new HashSet<>(config.getStringList("settings.blocked-worlds"));
        this.tiersById = new LinkedHashMap<>();
        this.tiersByMaterial = new HashMap<>();

        ConfigurationSection tiersSection = config.getConfigurationSection("tiers");
        if (tiersSection != null) {
            for (String id : tiersSection.getKeys(false)) {
                ConfigurationSection sec = tiersSection.getConfigurationSection(id);
                if (sec == null) {
                    continue;
                }
                String matName = sec.getString("material", "");
                Material material = Material.matchMaterial(matName);
                if (material == null) {
                    continue;
                }
                int radius = Math.max(1, sec.getInt("radius", 3));
                int maxMembers = sec.getInt("max-members", 3);
                String displayName = sec.getString("display-name", id);
                List<String> lore = sec.getStringList("lore");
                RegionTier tier = new RegionTier(id, material.name(), displayName, lore, radius, maxMembers);
                tiersById.put(id.toLowerCase(), tier);
                tiersByMaterial.put(material, tier);
            }
        }
    }

    public int maxRegionsPerPlayer() {
        return maxRegionsPerPlayer;
    }

    public boolean requirePdc() {
        return requirePdc;
    }

    public Set<String> blockedWorlds() {
        return blockedWorlds;
    }

    public Optional<RegionTier> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tiersById.get(id.toLowerCase()));
    }

    public Optional<RegionTier> findByMaterial(Material material) {
        if (material == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tiersByMaterial.get(material));
    }

    public Collection<RegionTier> allTiers() {
        return tiersById.values();
    }
}
