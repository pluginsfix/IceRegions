package pluginsfix.iceregions.text;

import java.io.File;
import java.util.List;
import java.util.Map;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import pluginsfix.iceregions.IceRegions;

public final class Messages {
    private final IceRegions plugin;
    private YamlConfiguration yaml;

    public Messages(IceRegions plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public String get(String key, Map<String, String> placeholders) {
        String raw = yaml.getString(key, "");
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace(entry.getKey(), entry.getValue());
        }
        return ColorFormatter.format(raw);
    }

    public List<String> getList(String key, Map<String, String> placeholders) {
        return yaml.getStringList(key).stream().map(line -> {
            String value = line;
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace(entry.getKey(), entry.getValue());
            }
            return ColorFormatter.format(value);
        }).toList();
    }

    public void send(CommandSender sender, String key) {
        send(sender, key, Map.of());
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        String text = get(key, placeholders);
        if (!text.isEmpty()) {
            sender.sendMessage(text);
        }
    }

    public void sendList(CommandSender sender, String key, Map<String, String> placeholders) {
        for (String line : getList(key, placeholders)) {
            if (!line.isEmpty()) {
                sender.sendMessage(line);
            }
        }
    }
}
