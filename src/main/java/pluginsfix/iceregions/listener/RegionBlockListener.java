package pluginsfix.iceregions.listener;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import pluginsfix.iceregions.IceRegions;
import pluginsfix.iceregions.domain.RegionBounds;
import pluginsfix.iceregions.domain.RegionPolicy;
import pluginsfix.iceregions.domain.RegionRecord;
import pluginsfix.iceregions.domain.RegionTier;
import pluginsfix.iceregions.text.ColorFormatter;

public final class RegionBlockListener implements Listener {
    private final IceRegions plugin;

    public RegionBlockListener(IceRegions plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = event.getItemInHand();
        Optional<RegionTier> tierOpt = resolveTier(hand);
        if (tierOpt.isEmpty()) {
            return;
        }
        RegionTier tier = tierOpt.get();
        Block block = event.getBlockPlaced();
        String worldName = block.getWorld().getName();

        if (!RegionPolicy.canCreateInWorld(worldName, plugin.getRegionConfig().blockedWorlds())) {
            event.setCancelled(true);
            plugin.getMessages().send(player, "world-blocked");
            return;
        }

        if (!player.hasPermission("iceregions.bypass.limit")) {
            int owned = plugin.getStorage().findByOwner(player.getUniqueId().toString()).size();
            int max = plugin.getRegionConfig().maxRegionsPerPlayer();
            if (RegionPolicy.hasReachedLimit(owned, max)) {
                event.setCancelled(true);
                plugin.getMessages().send(player, "limit-reached", Map.of("%max%", String.valueOf(max)));
                return;
            }
        }

        RegionBounds bounds = RegionBounds.centered(
                worldName,
                block.getX(),
                block.getZ(),
                tier.radius(),
                block.getWorld().getMinHeight(),
                block.getWorld().getMaxHeight()
        );

        if (RegionPolicy.overlapsAny(bounds, plugin.getStorage().all())
                || plugin.getWorldGuardHook().hasOverlap(block.getWorld(), bounds)) {
            event.setCancelled(true);
            plugin.getMessages().send(player, "overlap");
            return;
        }

        String regionId = "icerg_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        RegionRecord record = new RegionRecord(
                regionId,
                player.getUniqueId().toString(),
                player.getName(),
                tier.id(),
                worldName,
                block.getX(),
                block.getY(),
                block.getZ(),
                bounds
        );

        if (!plugin.getWorldGuardHook().createRegion(record)) {
            event.setCancelled(true);
            return;
        }

        plugin.getStorage().add(record);
        plugin.getHologramHook().spawn(record, tier);
        plugin.getMessages().send(player, "created", Map.of(
                "%tier%", ColorFormatter.format(tier.displayName()),
                "%size%", String.valueOf(tier.size())
        ));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Optional<RegionRecord> recordOpt = plugin.getStorage().findByCore(
                block.getWorld().getName(),
                block.getX(),
                block.getY(),
                block.getZ()
        );
        if (recordOpt.isEmpty()) {
            return;
        }

        RegionRecord record = recordOpt.get();
        Player player = event.getPlayer();
        if (!record.ownerUuid().equals(player.getUniqueId().toString()) && !player.hasPermission("iceregions.admin")) {
            event.setCancelled(true);
            plugin.getMessages().send(player, "not-owner");
            return;
        }

        event.setDropItems(false);
        event.setExpToDrop(0);
        plugin.getStorage().remove(record);
        plugin.getHologramHook().remove(record.regionId());
        plugin.getWorldGuardHook().deleteRegion(record.world(), record.regionId());

        Optional<RegionTier> tierOpt = plugin.getRegionConfig().findById(record.tierId());
        if (tierOpt.isPresent()) {
            RegionTier tier = tierOpt.get();
            ItemStack item = plugin.getItemFactory().createTierItem(tier, 1);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), item);
            plugin.getMessages().send(player, "removed", Map.of(
                    "%tier%", ColorFormatter.format(tier.displayName())
            ));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block block : event.getBlocks()) {
            if (isCoreBlock(block)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block block : event.getBlocks()) {
            if (isCoreBlock(block)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isCoreBlock);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isCoreBlock);
    }

    private boolean isCoreBlock(Block block) {
        return plugin.getStorage().findByCore(
                block.getWorld().getName(),
                block.getX(),
                block.getY(),
                block.getZ()
        ).isPresent();
    }

    private Optional<RegionTier> resolveTier(ItemStack item) {
        Optional<String> pdcId = plugin.getItemFactory().readTierId(item);
        if (pdcId.isPresent()) {
            return plugin.getRegionConfig().findById(pdcId.get());
        }
        if (plugin.getRegionConfig().requirePdc()) {
            return Optional.empty();
        }
        return plugin.getRegionConfig().findByMaterial(item.getType());
    }
}
