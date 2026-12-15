package dev.aurelium.auraskills.paper.trait;

import dev.aurelium.auraskills.api.AuraSkillsApi;
import dev.aurelium.auraskills.api.bukkit.BukkitTraitHandler;
import dev.aurelium.auraskills.api.item.ItemContext;
import dev.aurelium.auraskills.api.registry.NamespacedId;
import dev.aurelium.auraskills.api.registry.NamespacedRegistry;
import dev.aurelium.auraskills.api.stat.CustomStat;
import dev.aurelium.auraskills.api.trait.CustomTrait;
import dev.aurelium.auraskills.api.trait.Trait;
import dev.aurelium.auraskills.api.user.SkillsUser;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class ChunkLockTraits implements Listener, BukkitTraitHandler {
    private static final String SOUNDS_FILE = "valerinstats/sounds.yml";
    private static final String MESSAGES_FILE = "valerinstats/messages.yml";
    private final Map<UUID, FerocityActivation> extraDamage = new HashMap<>();
    private final NamespacedKey ferocitySoundKey;
    private YamlConfiguration ferocitySounds;
    private YamlConfiguration ferocityMessages;
    private final YamlConfiguration statPresentation;

    private static final class FerocityActivation {
        private final LivingEntity target;
        private boolean cueHandled;

        private FerocityActivation(LivingEntity target) {
            this.target = target;
        }
    }
    private final JavaPlugin plugin;
    private final AuraSkillsApi auraSkills;
    private final CustomTrait ferocity;
    private final CustomTrait attackSpeed;
    private final CustomTrait vitality;
    private final CustomTrait magicFind;
    private final CustomTrait petLuck;
    private final CustomTrait abilityDamage;
    private final CustomTrait mending;
    private final CustomTrait miningSpeed;
    private final CustomTrait fishingSpeed;
    private final NamespacedKey miningSpeedModifierKey;

    public ChunkLockTraits(JavaPlugin plugin, AuraSkillsApi auraSkills) {
        this.plugin = plugin;
        this.auraSkills = auraSkills;
        this.ferocitySoundKey = new NamespacedKey(plugin, "ferocity_sound");
        reloadFerocityAudio();
        File directory = new File(plugin.getDataFolder(), "valerinstats");
        if (!new File(directory, "stats.yml").isFile()) {
            plugin.saveResource("valerinstats/stats.yml", false);
        }
        this.statPresentation = YamlConfiguration.loadConfiguration(new File(directory, "stats.yml"));
        NamespacedRegistry registry = auraSkills.useRegistry("valerinstats", directory);
        attackSpeed = register(registry, "attack_speed", "Velocidad de Ataque",
                "Aumenta la frecuencia de tus ataques hasta un 100%.", "<#FFB000>", "⚔", "golden_axe", "3,1");
        ferocity = register(registry, "ferocity", "Ferocidad",
                "Probabilidad de realizar golpes adicionales.", "<#FF3D5A>", "\uE2C0", "red_dye", "3,2");
        vitality = register(registry, "vitality", "Vitalidad",
                "Reserva utilizada por las habilidades de curación.", "<#FF4D8D>", "♨", "glistering_melon_slice", "3,3");
        magicFind = register(registry, "magic_find", "Hallazgo Mágico",
                "Aumenta la probabilidad de obtener recompensas raras.", "<#00D9FF>", "✯", "stick", "3,4");
        petLuck = register(registry, "pet_luck", "Suerte de Mascota",
                "Mejora la probabilidad de obtener mascotas de mayor rareza.", "<#FF55FF>", "♣", "rabbit_foot", "3,7");
        abilityDamage = register(registry, "ability_damage", "Daño de Habilidad",
                "Aumenta el daño causado por tus habilidades.", "<#C56CFF>", "๑", "end_crystal", "3,5");
        mending = register(registry, "mending", "Curación",
                "Aumenta la curación que aplicas a otros jugadores.", "<#00FB9A>", "☄", "beacon", "3,6");
        miningSpeed = register(registry, "mining_speed", "Velocidad Minera",
                "Reduce el tiempo necesario para extraer bloques.", "<#FFB000>", "⛏", "diamond_pickaxe", "4,1");
        fishingSpeed = register(registry, "fishing_speed", "Velocidad de Pesca",
                "Reduce el tiempo que tarda el pez en picar tras aparecer.", "<#45E6FF>", "\uE2C1", "fishing_rod", "4,2");
        miningSpeedModifierKey = new NamespacedKey("valerinstats", "mining_speed");
    }

    private final CustomTrait register(NamespacedRegistry registry, String id, String name, String description,
                                 String color, String symbol, String material, String pos) {
        NamespacedId namespacedId = NamespacedId.of("valerinstats", id);
        String configuredSymbol = statPresentation.getString("stats.valerinstats/" + id + ".symbol", symbol);
        String displayName = configuredSymbol + " " + name;
        CustomTrait trait = CustomTrait.builder(namespacedId).displayName(displayName).build();
        registry.registerTrait(trait);
        registry.registerStat(CustomStat.builder(namespacedId)
                .displayName(displayName)
                .description(description)
                .color(color)
                .symbol(configuredSymbol)
                .item(ItemContext.builder().material(material).pos(pos).build())
                .trait(trait, 1.0)
                .build());
        return trait;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);
        if (attacker == null || event.getEntity() instanceof Player || !(event.getEntity() instanceof LivingEntity target)
                || event.getFinalDamage() <= 0) {
            return;
        }
        FerocityActivation activation = extraDamage.get(attacker.getUniqueId());
        if (activation != null) {
            if (target.equals(activation.target) && !activation.cueHandled) {
                activation.cueHandled = true;
                if (ferocitySoundEnabled(attacker)) playFerocitySound(attacker);
            }
            return;
        }
        SkillsUser user = auraSkills.getUser(attacker.getUniqueId());
        if (user == null || !user.isLoaded()) return;
        target.setNoDamageTicks(AttackSpeed.invulnerabilityTicks(user.getEffectiveTraitLevel(attackSpeed)));
        int hits = Ferocity.extraHits(user.getEffectiveTraitLevel(ferocity), ThreadLocalRandom.current().nextDouble());
        if (hits == 0) return;
        double damage = event.getDamage();
        FerocityActivation replay = new FerocityActivation(target);
        for (int hit = 1; hit <= hits; hit++) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> damageAgain(attacker, replay, damage), hit * 10L);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCast(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.FISHING) return;
        SkillsUser user = auraSkills.getUser(event.getPlayer().getUniqueId());
        if (user == null || !user.isLoaded()) return;
        double speed = user.getEffectiveTraitLevel(fishingSpeed);
        if (speed <= 0) return;

        var hook = event.getHook();
        hook.setMinLureTime(FishingSpeed.approachTicks(hook.getMinLureTime(), speed));
        hook.setMaxLureTime(FishingSpeed.approachTicks(hook.getMaxLureTime(), speed));
    }

    private Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) return player;
        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) return player;
        return null;
    }

    private void damageAgain(Player attacker, FerocityActivation activation, double damage) {
        LivingEntity target = activation.target;
        if (!attacker.isOnline() || !target.isValid() || target.isDead()) return;
        extraDamage.put(attacker.getUniqueId(), activation);
        try {
            target.setNoDamageTicks(0);
            target.damage(damage, attacker);
        } finally {
            extraDamage.remove(attacker.getUniqueId());
        }
    }

    public void reloadFerocityAudio() {
        ferocitySounds = loadResourceConfig(SOUNDS_FILE);
        ferocityMessages = loadResourceConfig(MESSAGES_FILE);
    }

    private YamlConfiguration loadResourceConfig(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.isFile()) plugin.saveResource(path, false);
        return YamlConfiguration.loadConfiguration(file);
    }

    public boolean ferocitySoundEnabled(Player player) {
        return player.getPersistentDataContainer().getOrDefault(ferocitySoundKey,
                PersistentDataType.BYTE, (byte) 1) != 0;
    }

    public String toggleFerocitySound(Player player) {
        boolean enabled = !ferocitySoundEnabled(player);
        player.getPersistentDataContainer().set(ferocitySoundKey, PersistentDataType.BYTE, (byte) (enabled ? 1 : 0));
        return ferocityMessages.getString(enabled ? "ferocity-sound-enabled" : "ferocity-sound-disabled", "");
    }

    private void playFerocitySound(Player player) {
        player.playSound(player.getLocation(), ferocitySounds.getString("ferocity.sound", "minecraft:entity.player.attack.crit"),
                SoundCategory.PLAYERS, (float) ferocitySounds.getDouble("ferocity.volume", 0.65),
                (float) ferocitySounds.getDouble("ferocity.pitch", 0.85));
    }

    @Override
    public Trait[] getTraits() {
        return new Trait[] {ferocity, attackSpeed, vitality, magicFind, abilityDamage, mending, petLuck, miningSpeed, fishingSpeed};
    }

    @Override
    public double getBaseLevel(Player player, Trait trait) {
        return trait.equals(vitality) || trait.equals(mending) ? 100 : 0;
    }

    @Override
    public void onReload(Player player, SkillsUser user, Trait trait) {
        if (!trait.equals(miningSpeed)) return;
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute == null) return;
        attribute.removeModifier(miningSpeedModifierKey);
        double multiplier = MiningSpeed.nativeMultiplier(user.getEffectiveTraitLevel(miningSpeed));
        if (multiplier > 0) attribute.addTransientModifier(new AttributeModifier(
                miningSpeedModifierKey, multiplier, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

}
