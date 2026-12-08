package pluginsfix.iceregions.storage;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import pluginsfix.iceregions.IceRegions;
import pluginsfix.iceregions.domain.RegionBounds;
import pluginsfix.iceregions.domain.RegionRecord;

public final class RegionStorage {
    private final IceRegions plugin;
    private final File file;
    private final Map<String, RegionRecord> byCoreKey = new HashMap<>();
    private final Map<String, RegionRecord> byRegionId = new HashMap<>();

    public RegionStorage(IceRegions plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "regions.yml");
        load();
    }

    public void load() {
        byCoreKey.clear();
        byRegionId.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("regions");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection sec = section.getConfigurationSection(id);
            if (sec == null) {
                continue;
            }
            String ownerUuid = sec.getString("owner-uuid", "");
            String ownerName = sec.getString("owner-name", "");
            String tierId = sec.getString("tier-id", "");
            String world = sec.getString("world", "");
            int cx = sec.getInt("core.x");
            int cy = sec.getInt("core.y");
            int cz = sec.getInt("core.z");
            RegionBounds bounds = new RegionBounds(
                    world,
                    sec.getInt("bounds.min-x"),
                    sec.getInt("bounds.min-y"),
                    sec.getInt("bounds.min-z"),
                    sec.getInt("bounds.max-x"),
                    sec.getInt("bounds.max-y"),
                    sec.getInt("bounds.max-z")
            );
            RegionRecord record = new RegionRecord(id, ownerUuid, ownerName, tierId, world, cx, cy, cz, bounds);
            byCoreKey.put(record.coreKey(), record);
            byRegionId.put(id, record);
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (RegionRecord record : byRegionId.values()) {
            String base = "regions." + record.regionId() + ".";
            yaml.set(base + "owner-uuid", record.ownerUuid());
            yaml.set(base + "owner-name", record.ownerName());
            yaml.set(base + "tier-id", record.tierId());
            yaml.set(base + "world", record.world());
            yaml.set(base + "core.x", record.coreX());
            yaml.set(base + "core.y", record.coreY());
            yaml.set(base + "core.z", record.coreZ());
            yaml.set(base + "bounds.min-x", record.bounds().minX());
            yaml.set(base + "bounds.min-y", record.bounds().minY());
            yaml.set(base + "bounds.min-z", record.bounds().minZ());
            yaml.set(base + "bounds.max-x", record.bounds().maxX());
            yaml.set(base + "bounds.max-y", record.bounds().maxY());
            yaml.set(base + "bounds.max-z", record.bounds().maxZ());
        }
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save regions.yml: " + e.getMessage());
        }
    }

    public void add(RegionRecord record) {
        byCoreKey.put(record.coreKey(), record);
        byRegionId.put(record.regionId(), record);
        save();
    }

    public void remove(RegionRecord record) {
        byCoreKey.remove(record.coreKey());
        byRegionId.remove(record.regionId());
        save();
    }

    public Optional<RegionRecord> findByCore(String world, int x, int y, int z) {
        return Optional.ofNullable(byCoreKey.get(world + ":" + x + ":" + y + ":" + z));
    }

    public Optional<RegionRecord> findAtLocation(String world, int x, int y, int z) {
        for (RegionRecord record : byRegionId.values()) {
            if (record.bounds().contains(world, x, y, z)) {
                return Optional.of(record);
            }
        }
        return Optional.empty();
    }

    public List<RegionRecord> findByOwner(String ownerUuid) {
        return byRegionId.values().stream()
                .filter(record -> record.ownerUuid().equals(ownerUuid))
                .toList();
    }

    public Collection<RegionRecord> all() {
        return byRegionId.values();
    }
}
