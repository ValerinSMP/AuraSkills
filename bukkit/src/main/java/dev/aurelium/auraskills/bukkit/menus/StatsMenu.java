package dev.aurelium.auraskills.bukkit.menus;

import dev.aurelium.auraskills.bukkit.menus.shared.StatMenuText;
import dev.aurelium.auraskills.api.bukkit.BukkitTraitHandler;
import dev.aurelium.auraskills.api.skill.Skill;
import dev.aurelium.auraskills.api.stat.CustomStat;
import dev.aurelium.auraskills.api.stat.Stat;
import dev.aurelium.auraskills.api.trait.Trait;
import dev.aurelium.auraskills.api.util.NumberUtil;
import dev.aurelium.auraskills.bukkit.AuraSkills;
import dev.aurelium.auraskills.bukkit.menus.shared.GlobalItems;
import dev.aurelium.auraskills.bukkit.util.ConfigurateItemParser;
import dev.aurelium.auraskills.common.config.Option;
import dev.aurelium.auraskills.common.user.User;
import dev.aurelium.auraskills.common.util.text.TextUtil;
import dev.aurelium.slate.action.trigger.ClickTrigger;
import dev.aurelium.slate.builder.MenuBuilder;
import dev.aurelium.slate.menu.ActiveMenu;
import dev.aurelium.slate.inv.content.SlotPos;
import dev.aurelium.slate.info.TemplatePlaceholderInfo;
import dev.aurelium.slate.item.provider.ListBuilder;
import dev.aurelium.slate.position.PositionProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatsMenu {

    private static final int PAGE_SIZE = 28;
    private enum Sort { TYPE, HIGHEST, LOWEST }

    private final AuraSkills plugin;

    public StatsMenu(AuraSkills plugin) {
        this.plugin = plugin;
    }

    public void build(MenuBuilder menu) {
        var globalItems = new GlobalItems(plugin);
        menu.item("back", item -> {
            item.modify(i -> i.menu().getOption(String.class, "back_command", "").isBlank() ? null : i.item());
            item.onClick(c -> {
                String command = c.menu().getOption(String.class, "back_command", "");
                Bukkit.getScheduler().runTask(plugin, () -> c.player().performCommand(command));
            });
        });
        menu.item("close", globalItems::close);
        menu.item("previous_page", globalItems::previousPage);
        menu.item("next_page", globalItems::nextPage);
        menu.fillItem(globalItems::fill);
        menu.properties(m -> Map.of("sort", m.menu().getProperty("sort", Sort.TYPE)));
        menu.pages(m -> Math.max(1, (plugin.getStatManager().getEnabledStats().size() + PAGE_SIZE - 1) / PAGE_SIZE));
        menu.item("sorter", item -> {
            item.replace("sort_types", p -> SorterLore.options(p, Sort.values(), currentSort(p.menu()),
                    mode -> p.menu().getFormat("sort_" + mode.name().toLowerCase(Locale.ROOT))));
            item.onClick(ClickTrigger.LEFT, c -> changeSort(c.player(), c.menu(), 1));
            item.onClick(ClickTrigger.RIGHT, c -> changeSort(c.player(), c.menu(), -1));
        });

        menu.item("skull", item -> {
            item.replace("player", p -> p.player().getName());
            item.replace("entries", p -> {
                User user = plugin.getUser(p.player());
                Locale locale = user.getLocale();
                // Handle each stat entry
                ListBuilder builder = new ListBuilder(p.data().listData());

                for (Stat stat : plugin.getStatManager().getEnabledStats()) {
                    String entry = p.menu().getFormat("player_stat_entry");
                    entry = TextUtil.replace(entry,
                            "{color}", stat.getColor(locale),
                            "{symbol}", stat.getSymbol(locale),
                            "{stat}", StatMenuText.untintedGlyph(stat.getDisplayName(locale, false)),
                            "{level}", getDisplayLevel(stat, user));
                    builder.append(entry);
                }
                return builder.build();
            });

            item.modify(i -> {
                if (i.item().getItemMeta() instanceof SkullMeta meta) {
                    meta.setOwningPlayer(Bukkit.getOfflinePlayer(i.player().getUniqueId()));
                    i.item().setItemMeta(meta);
                }
                return i.item();
            });
        });

        menu.template("stat", Stat.class, template -> {
            template.replace("color", p -> p.value().getColor(p.locale()));
            template.replace("symbol", p -> p.value().getSymbol(p.locale()));
            template.replace("stat", p -> StatMenuText.untintedGlyph(p.value().getDisplayName(p.locale(), false)));
            template.replace("stat_desc", p -> p.value().getDescription(p.locale(), false));
            template.replace("level", p -> getDisplayLevel(p.value(), plugin.getUser(p.player())));
            template.replace("traits", this::getTraitEntries);

            template.definedContexts(m -> {
                if (!dynamic(m.menu())) for (Stat context : plugin.getStatManager().getEnabledStats()) {
                    if (!(context instanceof CustomStat stat)) continue;
                    // Handle custom stat and set position provider
                    try {
                        ConfigurateItemParser parser = new ConfigurateItemParser(plugin);
                        ConfigurationNode config = parser.parseItemContext(stat.getDefined().getItem());

                        PositionProvider provider = parser.parsePositionProvider(config, m.menu(), "stat");
                        if (provider != null) {
                            m.menu().setPositionProvider("stat", context, provider);
                        }
                    } catch (SerializationException e) {
                        plugin.logger().warn("Error parsing ItemContext of CustomStat " + stat.getId());
                        e.printStackTrace();
                    }
                }
                if (!dynamic(m.menu())) return new HashSet<>(plugin.getStatManager().getEnabledStats());
                var stats = sortedStats(m.menu(), plugin.getUser(m.player()));
                int start = Math.min(stats.size(), m.menu().getCurrentPage() * PAGE_SIZE);
                var page = stats.subList(start, Math.min(stats.size(), start + PAGE_SIZE));
                m.menu().setProperty("visible_stats", page);
                return new HashSet<>(page);
            });

            template.slotPos(t -> {
                if (!dynamic(t.menu())) return null;
                int index = ((List<?>) t.menu().getProperty("visible_stats")).indexOf(t.value());
                return index < 0 ? null : SlotPos.of(1 + index / 7, 1 + index % 7);
            });

            template.modify(t -> {
                if (t.item() == null && t.value() instanceof CustomStat stat) {
                    try {
                        ConfigurateItemParser parser = new ConfigurateItemParser(plugin);
                        // Get item of API-defined custom stat
                        return parser.parseBaseItem(parser.parseItemContext(stat.getDefined().getItem()));
                    } catch (SerializationException | IllegalArgumentException e) {
                        plugin.logger().warn("Error parsing ItemContext of CustomStat " + stat.getId());
                        e.printStackTrace();
                    }
                }
                if (t.item() == null && dynamic(t.menu())) return new org.bukkit.inventory.ItemStack(org.bukkit.Material.PAPER);
                return t.item();
            });

            template.onClick(c -> {
                if (plugin.configBoolean(Option.MENUS_STAT_INFO_ENABLED)) {
                    Map<String, Object> properties = Map.of("stat", c.value(), "previous_menu", "stats");
                    plugin.getSlate().openMenu(c.player(), "stat_info", properties);
                }
            });
        });

        menu.component("leveled_by", Stat.class, component -> {
            component.replace("color", p -> p.value().getColor(p.locale()));

            component.replace("skills", p -> {
                Locale locale = p.locale();
                ListBuilder builder = new ListBuilder(p.data().listData());

                List<Skill> skillsLeveledBy = plugin.getRewardManager().getSkillsLeveledBy(p.value());
                skillsLeveledBy.forEach(s -> builder.append(s.getDisplayName(locale, false)));

                return builder.build();
            });
            component.shouldShow(t -> !plugin.getRewardManager().getSkillsLeveledBy(t.value()).isEmpty());
        });
    }

    private boolean dynamic(ActiveMenu menu) {
        return menu.getOption(Boolean.class, "dynamic_layout", false);
    }

    private void changeSort(Player player, ActiveMenu menu, int direction) {
        menu.setProperty("sort", SorterLore.step(Sort.values(), currentSort(menu), direction));
        if (menu.getCurrentPage() == 0) {
            menu.reload();
        } else {
            plugin.getSlate().openMenu(player, "stats", menu.getProperties(), 0);
        }
    }

    private Sort currentSort(ActiveMenu menu) {
        return (Sort) menu.getProperty("sort", Sort.TYPE);
    }

    private List<Stat> sortedStats(ActiveMenu menu, User user) {
        var order = Arrays.asList(menu.getOption(String.class, "type_order", "").split(","));
        Comparator<Stat> type = Comparator.comparingInt(stat -> {
            int index = order.indexOf(stat.getId().getKey());
            return index < 0 ? Integer.MAX_VALUE : index;
        });
        Comparator<Stat> level = Comparator.comparingDouble(stat -> {
            if (stat.hasDirectTrait() && plugin.configBoolean(Option.MENUS_STATS_SHOW_TRAIT_VALUES_DIRECTLY)) {
                return user.getEffectiveTraitLevel(stat.getTraits().get(0));
            }
            return user.getStatLevel(stat);
        });
        Comparator<Stat> selected = switch (currentSort(menu)) {
            case TYPE -> type;
            case HIGHEST -> level.reversed().thenComparing(type);
            case LOWEST -> level.thenComparing(type);
        };
        return plugin.getStatManager().getEnabledStats().stream()
                .sorted(selected.thenComparing(stat -> stat.getId().toString())).toList();
    }

    private String getTraitEntries(TemplatePlaceholderInfo<Stat> info) {
        Stat stat = info.value();
        User user = plugin.getUser(info.player());
        Locale locale = user.getLocale();
        ListBuilder builder = new ListBuilder(info.data().listData());

        for (Trait trait : stat.getTraits()) {
            if (!trait.isEnabled()) continue;
            BukkitTraitHandler impl = plugin.getTraitManager().getTraitImpl(trait);
            if (impl == null) continue;
            builder.append(info.menu().getFormat("trait_entry"),
                    "{trait}", StatMenuText.untintedGlyph(trait.getDisplayName(locale)),
                    "{color}", stat.getColor(locale),
                    "{level}", impl.getMenuDisplay(user.getEffectiveTraitLevel(trait), trait, locale));
        }
        return builder.build();
    }

    private String getDisplayLevel(Stat stat, User user) {
        if (stat.hasDirectTrait() && plugin.configBoolean(Option.MENUS_STATS_SHOW_TRAIT_VALUES_DIRECTLY)) {
            // Displays the trait value directly instead of the stat level if the stat has exactly one trait and its modifier is 1
            Trait trait = stat.getTraits().get(0);
            double value = user.getEffectiveTraitLevel(trait);

            BukkitTraitHandler impl = plugin.getTraitManager().getTraitImpl(trait);
            if (impl != null) {
                return impl.getMenuDisplay(value, trait, user.getLocale());
            } else {
                return NumberUtil.format1(value);
            }
        } else {
            return NumberUtil.format1(user.getStatLevel(stat));
        }
    }

}
