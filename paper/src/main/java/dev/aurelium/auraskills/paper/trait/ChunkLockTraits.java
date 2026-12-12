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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.NamespacedKey;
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
import org.bukkit.plugin.java.JavaPlugin;

public final class ChunkLockTraits implements Listener, BukkitTraitHandler {
    private final Set<UUID> extraDamage = new HashSet<>();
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
        File directory = new File(plugin.getDataFolder(), "valerinstats");
        if (!new File(directory, "stats.yml").isFile()) {
            plugin.saveResource("valerinstats/stats.yml", false);
        }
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
        String displayName = symbol + " " + name;
        CustomTrait trait = CustomTrait.builder(namespacedId).displayName(displayName).build();
        registry.registerTrait(trait);
        registry.registerStat(CustomStat.builder(namespacedId)
                .displayName(displayName)
                .description(description)
                .color(color)
                .symbol(symbol)
                .item(ItemContext.builder().material(material).pos(pos).build())
                .trait(trait, 1.0)
                .build());
        return trait;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);
        if (attacker == null || event.getEntity() instanceof Player || !(event.getEntity() instanceof LivingEntity target)
                || extraDamage.contains(attacker.getUniqueId()) || event.getFinalDamage() <= 0) {
            return;
        }
        SkillsUser user = auraSkills.getUser(attacker.getUniqueId());
        if (user == null || !user.isLoaded()) return;
        target.setNoDamageTicks(AttackSpeed.invulnerabilityTicks(user.getEffectiveTraitLevel(attackSpeed)));
        int hits = Ferocity.extraHits(user.getEffectiveTraitLevel(ferocity), ThreadLocalRandom.current().nextDouble());
        double damage = event.getDamage();
        for (int hit = 1; hit <= hits; hit++) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> damageAgain(attacker, target, damage), hit * 10L);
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

    private void damageAgain(Player attacker, LivingEntity target, double damage) {
        if (!attacker.isOnline() || !target.isValid() || target.isDead()) return;
        extraDamage.add(attacker.getUniqueId());
        try {
            target.setNoDamageTicks(0);
            target.damage(damage, attacker);
        } finally {
            extraDamage.remove(attacker.getUniqueId());
        }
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
