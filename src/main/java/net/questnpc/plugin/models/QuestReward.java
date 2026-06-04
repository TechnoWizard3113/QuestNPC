package net.questnpc.plugin.models;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

public class QuestReward {

    private int exp;
    private double money;
    private List<RewardItem> items;
    private List<String> commands;

    public QuestReward(int exp, double money, List<RewardItem> items, List<String> commands) {
        this.exp = exp;
        this.money = money;
        this.items = items;
        this.commands = commands;
    }

    public int getExp() { return exp; }
    public double getMoney() { return money; }
    public List<RewardItem> getItems() { return items; }
    public List<String> getCommands() { return commands; }

    public static class RewardItem {
        private final Material material;
        private final int amount;
        private final String name;
        private final List<String> lore;
        private final Map<Enchantment, Integer> enchantments;

        public RewardItem(Material material, int amount, String name, List<String> lore,
                          Map<Enchantment, Integer> enchantments) {
            this.material = material;
            this.amount = amount;
            this.name = name;
            this.lore = lore;
            this.enchantments = enchantments;
        }

        public ItemStack toItemStack() {
            ItemStack item = new ItemStack(material, amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (name != null && !name.isEmpty()) {
                    meta.setDisplayName(net.questnpc.plugin.QuestNPCPlugin.colorize(name));
                }
                if (lore != null && !lore.isEmpty()) {
                    List<String> coloredLore = lore.stream()
                            .map(net.questnpc.plugin.QuestNPCPlugin::colorize)
                            .toList();
                    meta.setLore(coloredLore);
                }
                item.setItemMeta(meta);
            }
            if (enchantments != null) {
                enchantments.forEach((ench, level) -> item.addUnsafeEnchantment(ench, level));
            }
            return item;
        }
    }
}
