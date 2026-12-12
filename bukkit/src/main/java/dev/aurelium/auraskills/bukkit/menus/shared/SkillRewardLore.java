package dev.aurelium.auraskills.bukkit.menus.shared;

import dev.aurelium.auraskills.api.skill.Skill;
import dev.aurelium.auraskills.api.util.NumberUtil;
import dev.aurelium.auraskills.bukkit.AuraSkills;
import dev.aurelium.auraskills.common.reward.type.MoneyReward;
import dev.aurelium.auraskills.common.user.User;
import dev.aurelium.auraskills.common.util.text.TextUtil;

import java.util.Locale;

public final class SkillRewardLore {
    private SkillRewardLore() {}

    public static String entries(AuraSkills plugin, User user, Locale locale, Skill skill, int level, String moneyFormat) {
        StringBuilder message = new StringBuilder();
        double totalMoney = 0;
        for (var reward : plugin.getRewardManager().getRewardTable(skill).getRewards(level)) {
            String line = reward.getMenuMessage(user, locale, skill, level);
            if (line != null) {
                message.append(line);
            }
            if (reward instanceof MoneyReward money) {
                totalMoney += money.getAmount(level);
            }
        }
        if (totalMoney > 0) {
            message.append(TextUtil.replace(moneyFormat, "{amount}", NumberUtil.format2(totalMoney)));
        }
        return message.toString();
    }
}
