package dev.aurelium.auraskills.bukkit.menus;

import dev.aurelium.slate.info.PlaceholderInfo;
import dev.aurelium.slate.item.provider.ListBuilder;

import java.util.function.Function;

final class SorterLore {

    private SorterLore() {}

    static <T extends Enum<T>> String options(PlaceholderInfo info, T[] options, T current, Function<T, String> label) {
        ListBuilder builder = new ListBuilder(info.data().listData());
        for (T option : options) {
            String format = info.menu().getFormat(option == current ? "sort_selected" : "sort_unselected");
            builder.append(format.replace("{type_name}", label.apply(option)));
        }
        return builder.build();
    }

    static <T extends Enum<T>> T step(T[] options, T current, int direction) {
        return options[Math.floorMod(current.ordinal() + direction, options.length)];
    }
}
