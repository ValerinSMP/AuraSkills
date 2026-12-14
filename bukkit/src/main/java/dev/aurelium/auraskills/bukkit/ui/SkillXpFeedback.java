package dev.aurelium.auraskills.bukkit.ui;

import dev.aurelium.auraskills.bukkit.AuraSkills;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SkillXpFeedback implements Listener {
    private static final String SOUND_FILE = "skill-xp/sounds.yml";
    private static final String MESSAGES_FILE = "skill-xp/messages.yml";
    private final AuraSkills plugin;
    private final NamespacedKey bossBar;
    private final NamespacedKey soundEnabled;
    private final Map<UUID, Long> lastCue = new HashMap<>();
    private String sound;
    private float volume;
    private float pitch;
    private long intervalNanos;
    private YamlConfiguration messages;

    public SkillXpFeedback(AuraSkills plugin) {
        this.plugin = plugin;
        bossBar = new NamespacedKey(plugin, "skill_xp_boss_bar");
        soundEnabled = new NamespacedKey(plugin, "skill_xp_sound");
        reload();
    }

    public void reload() {
        var config = load(SOUND_FILE);
        sound = config.getString("xp.sound", "minecraft:entity.experience_orb.pickup");
        volume = (float) config.getDouble("xp.volume", 0.35);
        pitch = (float) config.getDouble("xp.pitch", 1.35);
        intervalNanos = Math.max(0, config.getLong("xp.minimum-interval-ms", 200)) * 1_000_000L;
        messages = load(MESSAGES_FILE);
    }

    private YamlConfiguration load(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.isFile()) plugin.saveResource(path, false);
        return YamlConfiguration.loadConfiguration(file);
    }

    public boolean usesBossBar(Player player) {
        return player.getPersistentDataContainer().getOrDefault(bossBar, PersistentDataType.BYTE, (byte) 0) != 0;
    }

    public boolean soundEnabled(Player player) {
        return player.getPersistentDataContainer().getOrDefault(soundEnabled, PersistentDataType.BYTE, (byte) 1) != 0;
    }

    public void toggleDisplay(Player player) {
        boolean upper = !usesBossBar(player);
        player.getPersistentDataContainer().set(bossBar, PersistentDataType.BYTE, (byte) (upper ? 1 : 0));
        if (upper) {
            var user = plugin.getUser(player);
            if (user != null) plugin.getUiProvider().getActionBarManager().stopXpActionBar(user);
        } else {
            plugin.getUiProvider().getBossBarManager().hideXpBars(player);
        }
        send(player, upper ? "xp-boss-bar" : "xp-action-bar");
    }

    public void toggleSound(Player player) {
        boolean enabled = !soundEnabled(player);
        player.getPersistentDataContainer().set(soundEnabled, PersistentDataType.BYTE, (byte) (enabled ? 1 : 0));
        send(player, enabled ? "xp-sound-enabled" : "xp-sound-disabled");
    }

    public void play(Player player) {
        if (!soundEnabled(player)) return;
        UUID id = player.getUniqueId();
        long now = System.nanoTime();
        Long previous = lastCue.get(id);
        if (previous != null && now - previous < intervalNanos) return;
        lastCue.put(id, now);
        player.playSound(player.getLocation(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    private void send(Player player, String key) {
        String text = messages.getString(key, "");
        if (!text.isBlank()) plugin.getAudiences().player(player).sendMessage(MiniMessage.miniMessage().deserialize(text));
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        lastCue.remove(event.getPlayer().getUniqueId());
    }
}
