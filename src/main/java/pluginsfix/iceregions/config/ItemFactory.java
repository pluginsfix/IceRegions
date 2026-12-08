package pluginsfix.iceregions.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import pluginsfix.iceregions.IceRegions;
import pluginsfix.iceregions.domain.RegionTier;
import pluginsfix.iceregions.text.ColorFormatter;

public final class ItemFactory {
    private final NamespacedKey tierKey;

    public ItemFactory(IceRegions plugin) {
        this.tierKey = new NamespacedKey(plugin, "iceregions_tier");
    }

    public ItemStack createTierItem(RegionTier tier, int amount) {
        Material material = Material.matchMaterial(tier.materialName());
        if (material == null) {
            material = Material.DIAMOND_ORE;
        }
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorFormatter.format(tier.displayName()));
            List<String> lore = new ArrayList<>();
            for (String line : tier.lore()) {
                lore.add(ColorFormatter.format(line));
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(tierKey, PersistentDataType.STRING, tier.id());
            item.setItemMeta(meta);
        }
        return item;
    }

    public Optional<String> readTierId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return Optional.empty();
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (!pdc.has(tierKey, PersistentDataType.STRING)) {
            return Optional.empty();
        }
        return Optional.ofNullable(pdc.get(tierKey, PersistentDataType.STRING));
    }
}
