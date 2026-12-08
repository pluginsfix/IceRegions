package pluginsfix.iceregions.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pluginsfix.iceregions.IceRegions;
import pluginsfix.iceregions.domain.RegionPolicy;
import pluginsfix.iceregions.domain.RegionRecord;
import pluginsfix.iceregions.domain.RegionTier;
import pluginsfix.iceregions.text.ColorFormatter;

public final class IceRegionsCommand implements CommandExecutor, TabCompleter {
    private final IceRegions plugin;

    public IceRegionsCommand(IceRegions plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("iceregions.use")) {
            plugin.getMessages().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            plugin.getMessages().send(sender, "usage");
            if (sender.hasPermission("iceregions.admin")) {
                plugin.getMessages().send(sender, "admin-usage");
            }
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "add" -> handleAdd(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "info" -> handleInfo(sender);
            case "list" -> handleList(sender);
            case "give" -> handleGive(sender, args);
            case "reload" -> handleReload(sender);
            default -> plugin.getMessages().send(sender, "usage");
        }
        return true;
    }

    private void handleAdd(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "only-player");
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "usage");
            return;
        }
        Optional<RegionRecord> recordOpt = findStandingRegion(player);
        if (recordOpt.isEmpty()) {
            plugin.getMessages().send(player, "not-in-region");
            return;
        }
        RegionRecord record = recordOpt.get();
        if (!record.ownerUuid().equals(player.getUniqueId().toString()) && !player.hasPermission("iceregions.admin")) {
            plugin.getMessages().send(player, "not-owner");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            plugin.getMessages().send(player, "player-not-found");
            return;
        }
        RegionTier tier = plugin.getRegionConfig().findById(record.tierId()).orElse(null);
        int maxMembers = tier == null ? 3 : tier.maxMembers();
        int currentMembers = plugin.getWorldGuardHook().getMemberCount(record.world(), record.regionId());
        if (!RegionPolicy.canAddMember(currentMembers, maxMembers)) {
            plugin.getMessages().send(player, "member-limit", Map.of("%max%", String.valueOf(maxMembers)));
            return;
        }
        plugin.getWorldGuardHook().addMember(record.world(), record.regionId(), target.getUniqueId());
        plugin.getMessages().send(player, "member-added", Map.of("%player%", target.getName() == null ? args[1] : target.getName()));
    }

    private void handleRemove(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "only-player");
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "usage");
            return;
        }
        Optional<RegionRecord> recordOpt = findStandingRegion(player);
        if (recordOpt.isEmpty()) {
            plugin.getMessages().send(player, "not-in-region");
            return;
        }
        RegionRecord record = recordOpt.get();
        if (!record.ownerUuid().equals(player.getUniqueId().toString()) && !player.hasPermission("iceregions.admin")) {
            plugin.getMessages().send(player, "not-owner");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        plugin.getWorldGuardHook().removeMember(record.world(), record.regionId(), target.getUniqueId());
        plugin.getMessages().send(player, "member-removed", Map.of("%player%", target.getName() == null ? args[1] : target.getName()));
    }

    private void handleInfo(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "only-player");
            return;
        }
        Optional<RegionRecord> recordOpt = findStandingRegion(player);
        if (recordOpt.isEmpty()) {
            plugin.getMessages().send(player, "not-in-region");
            return;
        }
        RegionRecord record = recordOpt.get();
        RegionTier tier = plugin.getRegionConfig().findById(record.tierId()).orElse(null);
        String tierName = tier == null ? record.tierId() : ColorFormatter.format(tier.displayName());
        String size = tier == null ? "?" : String.valueOf(tier.size());
        plugin.getMessages().sendList(player, "info-lines", Map.of(
                "%tier%", tierName,
                "%size%", size,
                "%owner%", record.ownerName(),
                "%x%", String.valueOf(record.coreX()),
                "%y%", String.valueOf(record.coreY()),
                "%z%", String.valueOf(record.coreZ())
        ));
    }

    private void handleList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "only-player");
            return;
        }
        List<RegionRecord> owned = plugin.getStorage().findByOwner(player.getUniqueId().toString());
        if (owned.isEmpty()) {
            plugin.getMessages().send(player, "list-empty");
            return;
        }
        plugin.getMessages().send(player, "list-header", Map.of("%count%", String.valueOf(owned.size())));
        for (RegionRecord record : owned) {
            RegionTier tier = plugin.getRegionConfig().findById(record.tierId()).orElse(null);
            String tierName = tier == null ? record.tierId() : ColorFormatter.format(tier.displayName());
            plugin.getMessages().send(player, "list-entry", Map.of(
                    "%tier%", tierName,
                    "%world%", record.world(),
                    "%x%", String.valueOf(record.coreX()),
                    "%y%", String.valueOf(record.coreY()),
                    "%z%", String.valueOf(record.coreZ())
            ));
        }
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("iceregions.admin")) {
            plugin.getMessages().send(sender, "no-permission");
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "admin-usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.getMessages().send(sender, "player-not-found");
            return;
        }
        Optional<RegionTier> tierOpt = plugin.getRegionConfig().findById(args[2]);
        if (tierOpt.isEmpty()) {
            plugin.getMessages().send(sender, "tier-not-found");
            return;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Integer.parseInt(args[3]));
            } catch (NumberFormatException ignored) {
            }
        }
        RegionTier tier = tierOpt.get();
        ItemStack item = plugin.getItemFactory().createTierItem(tier, amount);
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(item);
        for (ItemStack extra : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), extra);
        }
        plugin.getMessages().send(sender, "given", Map.of(
                "%tier%", ColorFormatter.format(tier.displayName()),
                "%amount%", String.valueOf(amount),
                "%player%", target.getName()
        ));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("iceregions.admin")) {
            plugin.getMessages().send(sender, "no-permission");
            return;
        }
        plugin.reloadPlugin();
        plugin.getMessages().send(sender, "reloaded");
    }

    private Optional<RegionRecord> findStandingRegion(Player player) {
        return plugin.getStorage().findAtLocation(
                player.getWorld().getName(),
                player.getLocation().getBlockX(),
                player.getLocation().getBlockY(),
                player.getLocation().getBlockZ()
        );
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("iceregions.use")) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("add", "remove", "info", "list"));
            if (sender.hasPermission("iceregions.admin")) {
                subs.add("give");
                subs.add("reload");
            }
            String prefix = args[0].toLowerCase();
            return subs.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("add")
                || args[0].equalsIgnoreCase("remove")
                || (args[0].equalsIgnoreCase("give") && sender.hasPermission("iceregions.admin")))) {
            String prefix = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(prefix))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("iceregions.admin")) {
            String prefix = args[2].toLowerCase();
            return plugin.getRegionConfig().allTiers().stream()
                    .map(RegionTier::id)
                    .filter(id -> id.toLowerCase().startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
