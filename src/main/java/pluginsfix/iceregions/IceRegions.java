package pluginsfix.iceregions;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.iceregions.command.IceRegionsCommand;
import pluginsfix.iceregions.config.ItemFactory;
import pluginsfix.iceregions.config.RegionConfig;
import pluginsfix.iceregions.hook.WorldGuardRegionHook;
import pluginsfix.iceregions.listener.RegionBlockListener;
import pluginsfix.iceregions.storage.RegionStorage;
import pluginsfix.iceregions.text.Messages;

public final class IceRegions extends JavaPlugin {
    private RegionConfig regionConfig;
    private Messages messages;
    private ItemFactory itemFactory;
    private WorldGuardRegionHook worldGuardHook;
    private RegionStorage storage;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.regionConfig = new RegionConfig(getConfig());
        this.messages = new Messages(this);
        this.itemFactory = new ItemFactory(this);
        this.worldGuardHook = new WorldGuardRegionHook();
        this.storage = new RegionStorage(this);

        PluginCommand command = getCommand("iceregions");
        if (command != null) {
            IceRegionsCommand executor = new IceRegionsCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(new RegionBlockListener(this), this);
    }

    @Override
    public void onDisable() {
        if (storage != null) {
            storage.save();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        this.regionConfig = new RegionConfig(getConfig());
        this.messages.reload();
    }

    public RegionConfig getRegionConfig() {
        return regionConfig;
    }

    public Messages getMessages() {
        return messages;
    }

    public ItemFactory getItemFactory() {
        return itemFactory;
    }

    public WorldGuardRegionHook getWorldGuardHook() {
        return worldGuardHook;
    }

    public RegionStorage getStorage() {
        return storage;
    }
}
