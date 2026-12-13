package com.auracraft.settings;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AuraCraftSettings extends JavaPlugin implements Listener {

    private static final String TITLE = "SETTINGS";
    private static final String SEP = ChatColor.DARK_GRAY + "" + ChatColor.STRIKETHROUGH + "                                ";

    // slots (6 rows x 9)
    private static final int S_TPA = 11, S_TPA_AUTO = 12, S_HOMES = 13, S_EC = 14, S_RTP = 15;
    private static final int S_PM = 20, S_NV = 21, S_ORDERS = 22, S_SPAWN = 23, S_WARPS = 24;
    private static final int S_HOSTILE = 29, S_KILL = 30, S_CLOSE = 49;
    private static final int S_SHOP = 31, S_SELL = 32, S_AH = 33, S_TEAM = 38, S_SHARDS = 39;

    private File dataFile;
    private YamlConfiguration data;

    private static class Holder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        Bukkit.getPluginManager().registerEvents(this, this);

        // Hostile mobs toggle: remove monsters around players who enabled it
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            double r = getConfig().getDouble("hostile-radius", 32);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!get(p.getUniqueId(), "hostile", false)) continue;
                for (Entity e : p.getNearbyEntities(r, r, r)) {
                    if (e instanceof Monster && !(e instanceof Boss)) e.remove();
                }
            }
        }, 40L, 40L);
    }

    // ---------- storage ----------
    private boolean get(UUID id, String key, boolean def) {
        return data.getBoolean("players." + id + "." + key, def);
    }

    private boolean toggle(UUID id, String key, boolean def) {
        boolean v = !get(id, key, def);
        data.set("players." + id + "." + key, v);
        try { data.save(dataFile); } catch (IOException ex) { getLogger().warning("Could not save data.yml: " + ex.getMessage()); }
        return v;
    }

    private String state(boolean on) {
        return on ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
    }

    // ---------- GUI ----------
    private ItemStack icon(Material m, String title, String desc, String action, String status) {
        ItemStack it = new ItemStack(m);
        ItemMeta mt = it.getItemMeta();
        mt.setDisplayName(title);
        List<String> l = new ArrayList<>();
        l.add(SEP);
        for (String s : desc.split("\n")) l.add(ChatColor.GRAY + s);
        if (status != null) { l.add(""); l.add(ChatColor.GRAY + "Status: " + status); }
        l.add("");
        l.add(ChatColor.YELLOW + "\u25B6 " + action);
        l.add(SEP);
        mt.setLore(l);
        mt.addItemFlags(ItemFlag.values());
        it.setItemMeta(mt);
        return it;
    }

    private void open(Player p) {
        UUID id = p.getUniqueId();
        Inventory inv = Bukkit.createInventory(new Holder(), 54, TITLE);

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();
        fm.setDisplayName(" ");
        filler.setItemMeta(fm);
        for (int i = 0; i < 54; i++) inv.setItem(i, filler);

        inv.setItem(S_TPA, icon(Material.SLIME_BALL, ChatColor.GREEN + "" + ChatColor.BOLD + "TPA REQUESTS",
                "Click to toggle your TPA\nrequests ON/OFF!", "Click to Toggle", null));
        if (!getConfig().getString("commands.tpa-auto", "").isEmpty()) inv.setItem(S_TPA_AUTO, icon(Material.ENDER_EYE, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "TPA AUTO ACCEPT",
                "Click to toggle Auto-Accept\nfor incoming TPA requests.", "Click to Toggle", null));
        inv.setItem(S_HOMES, icon(Material.RED_BED, ChatColor.YELLOW + "" + ChatColor.BOLD + "MY HOMES",
                "Click here to open\nyour saved homes list.", "Click to Open", null));
        inv.setItem(S_EC, icon(Material.ENDER_CHEST, ChatColor.AQUA + "" + ChatColor.BOLD + "ENDER CHEST",
                "Click here to open\nyour portable storage.", "Click to Open", null));
        inv.setItem(S_RTP, icon(Material.ENDER_PEARL, ChatColor.GREEN + "" + ChatColor.BOLD + "RANDOM TELEPORT",
                "Teleport into the wild.", "Click to Teleport", null));

        inv.setItem(S_PM, icon(Material.PAPER, ChatColor.AQUA + "" + ChatColor.BOLD + "PRIVATE MESSAGES",
                "Click to toggle receiving PMs.", "Click to Toggle", state(get(id, "pm", true))));
        inv.setItem(S_NV, icon(Material.POTION, ChatColor.GREEN + "" + ChatColor.BOLD + "NIGHT VISION",
                "No Effects Night Vision.", "Click to Toggle", state(get(id, "nv", false))));
        inv.setItem(S_ORDERS, icon(Material.LECTERN, ChatColor.AQUA + "" + ChatColor.BOLD + "Orders",
                "Click to open the Orders menu\nand trade items with players!", "Click to Open", null));
        inv.setItem(S_SPAWN, icon(Material.SMOOTH_STONE, ChatColor.WHITE + "" + ChatColor.BOLD + "SPAWN",
                "Teleport to the spawn.", "Click to Teleport", null));
        inv.setItem(S_WARPS, icon(Material.GOLD_INGOT, ChatColor.GOLD + "" + ChatColor.BOLD + "WARPS",
                "Open the warps list.", "Click to Open", null));

        inv.setItem(S_HOSTILE, icon(Material.ZOMBIE_HEAD, ChatColor.RED + "" + ChatColor.BOLD + "Hostile Mobs",
                "Click to toggle hostile mobs\nvisibility & deletion in your area.", "Click to Toggle", state(get(id, "hostile", false))));
        inv.setItem(S_KILL, icon(Material.DIAMOND_SWORD, ChatColor.RED + "" + ChatColor.BOLD + "KILL / SUICIDE",
                "Click to instantly\nkill yourself!", "Click to Kill Yourself", null));

        inv.setItem(S_SHOP, icon(Material.EMERALD, ChatColor.GREEN + "" + ChatColor.BOLD + "SHOP",
                "Buy items from the shop.", "Click to Open", null));
        inv.setItem(S_SELL, icon(Material.HOPPER, ChatColor.GOLD + "" + ChatColor.BOLD + "SELL",
                "Sell your items for money.", "Click to Open", null));
        inv.setItem(S_AH, icon(Material.ANVIL, ChatColor.YELLOW + "" + ChatColor.BOLD + "AUCTION HOUSE",
                "Buy and sell items\nwith other players.", "Click to Open", null));
        inv.setItem(S_TEAM, icon(Material.WHITE_BANNER, ChatColor.AQUA + "" + ChatColor.BOLD + "TEAM",
                "Manage your team.", "Click to Open", null));
        inv.setItem(S_SHARDS, icon(Material.AMETHYST_SHARD, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "SHARD SHOP",
                "Spend your shards.", "Click to Open", null));

        inv.setItem(S_CLOSE, icon(Material.BARRIER, ChatColor.RED + "" + ChatColor.BOLD + "CLOSE",
                "Close this menu.", "Click to Close", null));

        p.openInventory(inv);
    }

    private void runCmd(Player p, String key) {
        String c = getConfig().getString("commands." + key, key);
        p.closeInventory();
        p.performCommand(c);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        Player p = (Player) e.getWhoClicked();
        UUID id = p.getUniqueId();

        switch (e.getSlot()) {
            case S_TPA: runCmd(p, "tpa-toggle"); break;
            case S_TPA_AUTO:
                if (!getConfig().getString("commands.tpa-auto", "").isEmpty()) runCmd(p, "tpa-auto");
                break;
            case S_PM: toggle(id, "pm", true); open(p); break;
            case S_HOSTILE: toggle(id, "hostile", false); open(p); break;
            case S_NV:
                if (!p.hasPermission("auracraft.settings.nightvision")) { p.sendMessage(ChatColor.RED + "No permission."); break; }
                boolean on = toggle(id, "nv", false);
                if (on) p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
                else p.removePotionEffect(PotionEffectType.NIGHT_VISION);
                open(p);
                break;
            case S_EC: p.closeInventory(); p.openInventory(p.getEnderChest()); break;
            case S_HOMES: runCmd(p, "homes"); break;
            case S_RTP: runCmd(p, "rtp"); break;
            case S_ORDERS: runCmd(p, "orders"); break;
            case S_SPAWN: runCmd(p, "spawn"); break;
            case S_WARPS: runCmd(p, "warps"); break;
            case S_KILL:
                if (!p.hasPermission("auracraft.settings.kill")) { p.sendMessage(ChatColor.RED + "No permission."); break; }
                p.closeInventory();
                p.setHealth(0);
                break;
            case S_SHOP: runCmd(p, "shop"); break;
            case S_SELL: runCmd(p, "sell"); break;
            case S_AH: runCmd(p, "ah"); break;
            case S_TEAM: runCmd(p, "team"); break;
            case S_SHARDS: runCmd(p, "shardshop"); break;
            case S_CLOSE: p.closeInventory(); break;
            default: break;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (get(p.getUniqueId(), "nv", false) && p.hasPermission("auracraft.settings.nightvision")) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
        }
    }

    // ---------- commands ----------
    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player)) { s.sendMessage("Players only."); return true; }
        Player p = (Player) s;
        switch (cmd.getName().toLowerCase()) {
            case "settings":
                open(p);
                return true;

            case "msg": {
                if (a.length < 2) { p.sendMessage(ChatColor.RED + "Usage: /msg <player> <message>"); return true; }
                Player t = Bukkit.getPlayerExact(a[0]);
                if (t == null) { p.sendMessage(ChatColor.RED + "Player not found."); return true; }
                if (!get(t.getUniqueId(), "pm", true)) { p.sendMessage(ChatColor.RED + t.getName() + " has private messages disabled."); return true; }
                String msg = String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length));
                p.sendMessage(ChatColor.GRAY + "[You -> " + t.getName() + "] " + ChatColor.WHITE + msg);
                t.sendMessage(ChatColor.GRAY + "[" + p.getName() + " -> You] " + ChatColor.WHITE + msg);
                return true;
            }
            default:
                return false;
        }
    }
}
