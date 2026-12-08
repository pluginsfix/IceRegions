package pluginsfix.iceregions.hook;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import pluginsfix.iceregions.IceRegions;
import pluginsfix.iceregions.config.RegionConfig;
import pluginsfix.iceregions.domain.RegionRecord;
import pluginsfix.iceregions.domain.RegionTier;

public final class FancyHologramHook {
    private final IceRegions plugin;

    public FancyHologramHook(IceRegions plugin) {
        this.plugin = plugin;
    }

    public boolean isAvailable() {
        return plugin.getConfig().getBoolean("hologram.enabled", true)
                && Bukkit.getPluginManager().isPluginEnabled("FancyHolograms");
    }

    public void spawn(RegionRecord record, RegionTier tier) {
        if (!isAvailable() || record == null || tier == null) {
            return;
        }
        World world = Bukkit.getWorld(record.world());
        if (world == null) {
            return;
        }
        double offsetY = plugin.getConfig().getDouble("hologram.offset-y", 2.0);
        Location loc = new Location(world, record.coreX() + 0.5, record.coreY() + offsetY, record.coreZ() + 0.5);
        List<String> lines = plugin.getConfig().getStringList("hologram.lines").stream()
                .map(line -> line
                        .replace("%owner%", record.ownerName())
                        .replace("%tier%", stripLegacy(tier.displayName()))
                        .replace("%size%", String.valueOf(tier.size())))
                .toList();

        try {
            Class<?> pluginCls = Class.forName("de.oliver.fancyholograms.api.FancyHologramsPlugin");
            Object fhPlugin = pluginCls.getMethod("get").invoke(null);
            Object manager = pluginCls.getMethod("getHologramManager").invoke(fhPlugin);

            String holoName = "iceregions_" + record.regionId();
            removeInternal(manager, holoName);

            Class<?> textDataCls = Class.forName("de.oliver.fancyholograms.api.data.TextHologramData");
            Object data = textDataCls.getConstructor(String.class, Location.class).newInstance(holoName, loc);
            textDataCls.getMethod("setText", List.class).invoke(data, lines);
            textDataCls.getMethod("setBillboard", Display.Billboard.class).invoke(data, Display.Billboard.CENTER);
            textDataCls.getMethod("setPersistent", boolean.class).invoke(data, false);

            Class<?> holoDataCls = Class.forName("de.oliver.fancyholograms.api.data.HologramData");
            Object hologram = manager.getClass().getMethod("create", holoDataCls).invoke(manager, data);
            Class<?> holoCls = Class.forName("de.oliver.fancyholograms.api.hologram.Hologram");
            manager.getClass().getMethod("addHologram", holoCls).invoke(manager, hologram);
        } catch (Throwable t) {
            plugin.getLogger().warning("Failed to spawn FancyHolograms hologram: " + t.getMessage());
        }
    }

    public void remove(String regionId) {
        if (!Bukkit.getPluginManager().isPluginEnabled("FancyHolograms") || regionId == null) {
            return;
        }
        try {
            Class<?> pluginCls = Class.forName("de.oliver.fancyholograms.api.FancyHologramsPlugin");
            Object fhPlugin = pluginCls.getMethod("get").invoke(null);
            Object manager = pluginCls.getMethod("getHologramManager").invoke(fhPlugin);
            removeInternal(manager, "iceregions_" + regionId);
        } catch (Throwable ignored) {
        }
    }

    public void restoreAll(Collection<RegionRecord> records, RegionConfig config) {
        if (!isAvailable()) {
            return;
        }
        for (RegionRecord record : records) {
            config.findById(record.tierId()).ifPresent(tier -> spawn(record, tier));
        }
    }

    public void removeAll(Collection<RegionRecord> records) {
        for (RegionRecord record : records) {
            remove(record.regionId());
        }
    }

    private void removeInternal(Object manager, String holoName) throws Exception {
        Method getMethod = manager.getClass().getMethod("getHologram", String.class);
        Optional<?> existing = (Optional<?>) getMethod.invoke(manager, holoName);
        if (existing.isPresent()) {
            Class<?> holoCls = Class.forName("de.oliver.fancyholograms.api.hologram.Hologram");
            manager.getClass().getMethod("removeHologram", holoCls).invoke(manager, existing.get());
        }
    }

    private static String stripLegacy(String input) {
        if (input == null) {
            return "";
        }
        return input.replaceAll("&#[A-Fa-f0-9]{6}", "").replaceAll("&[0-9a-fA-Fk-oK-OrR]", "");
    }
}
