package com.example.campfirebuffs;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Campfire;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class CampfireBuffs extends JavaPlugin {

    private boolean enabled = true;
    private final int RADIUS = 3;

    private PotionEffectType RESISTANCE;
    private PotionEffectType REGEN;

    private final Set<UUID> nearNormal = new HashSet<>();
    private final Set<UUID> nearSoul = new HashSet<>();

    @Override
    public void onEnable() {
        // ВАЖЛИВО: беремо ефекти по minecraft:key, не по назві константи
        RESISTANCE = PotionEffectType.getByKey(NamespacedKey.minecraft("resistance"));
        REGEN = PotionEffectType.getByKey(NamespacedKey.minecraft("regeneration"));

        if (RESISTANCE == null || REGEN == null) {
            getLogger().severe("Не можу знайти potion effect types (resistance/regeneration). Плагін вимкнено.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        Bukkit.getScheduler().runTaskTimer(this, this::tick, 0L, 20L);
        getLogger().info("CampfireBuffs ENABLED");
    }

    private void tick() {
        if (!enabled) return;

        for (Player p : Bukkit.getOnlinePlayers()) {

            boolean normal = false;
            boolean soul = false;

            Location l = p.getLocation();

            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int y = -RADIUS; y <= RADIUS; y++) {
                    for (int z = -RADIUS; z <= RADIUS; z++) {

                        Block b = l.getBlock().getRelative(x, y, z);

                        if (b.getType() == Material.CAMPFIRE && isLit(b)) normal = true;
                        if (b.getType() == Material.SOUL_CAMPFIRE && isLit(b)) soul = true;
                    }
                }
            }

            UUID id = p.getUniqueId();

            // ===== NORMAL CAMPFIRE => RESISTANCE I =====
            if (normal) {
                giveEffect(p, RESISTANCE);

                if (!nearNormal.contains(id)) {
                    fx(p, Particle.TOTEM_OF_UNDYING);
                    nearNormal.add(id);
                }
            } else {
                nearNormal.remove(id);
            }

            // ===== SOUL CAMPFIRE => REGEN I =====
            if (soul) {
                giveEffect(p, REGEN);

                if (!nearSoul.contains(id)) {
                    fx(p, Particle.SOUL);
                    nearSoul.add(id);
                }
            } else {
                nearSoul.remove(id);
            }
        }
    }

    private void giveEffect(Player p, PotionEffectType type) {
        PotionEffect effect = new PotionEffect(
                type,
                60,     // duration ticks (3 сек)
                0,      // amplifier 0 = level 1
                false,
                true,   // show particles (ванільні)
                true    // show icon
        );

        // FORCE, щоб точно оновлювало кожен тик
        p.addPotionEffect(effect, true);
    }

    private void fx(Player p, Particle particle) {
        World w = p.getWorld();
        Location l = p.getLocation().add(0, 1, 0);

        w.spawnParticle(particle, l, 20, 0.4, 0.4, 0.4, 0);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
    }

    private boolean isLit(Block b) {
        BlockData data = b.getBlockData();
        if (data instanceof Campfire c) return c.isLit();
        return true;
    }

    // ===== COMMAND =====
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!sender.isOp()) {
            sender.sendMessage("§cNo permission");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§e/campfirebuffs on | off");
            return true;
        }

        if (args[0].equalsIgnoreCase("on")) {
            enabled = true;
            sender.sendMessage("§aCampfireBuffs ON");
        } else if (args[0].equalsIgnoreCase("off")) {
            enabled = false;
            nearNormal.clear();
            nearSoul.clear();
            sender.sendMessage("§cCampfireBuffs OFF");
        } else {
            sender.sendMessage("§e/campfirebuffs on | off");
        }

        return true;
    }
}
