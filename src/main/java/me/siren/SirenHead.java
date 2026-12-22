package me.siren;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.loot.LootTables;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.util.Transformation;
import org.joml.*;

import java.util.*;

public class SirenHead extends JavaPlugin {
    private final Map<Husk, List<BlockDisplay>> monsters = new HashMap<>();
    private int ticks;

    @Override
    public void onEnable() {
        getServer().getScheduler().runTaskTimer(this, this::update, 1, 1);
    }

    @Override
    public void onDisable() {
        removeAll();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length != 1) return false;
        if (args[0].equalsIgnoreCase("remove")) {
            removeAll();
            sender.sendMessage("Сиреноголовые удалены");
            return true;
        }
        if (args[0].equalsIgnoreCase("spawn") && sender instanceof Player p) {
            Location loc = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(12));
            spawn(loc);
            return true;
        }
        return false;
    }

    private void spawn(Location loc) {
        Husk body = loc.getWorld().spawn(loc, Husk.class, h -> {
            h.setAdult();
            h.setInvisible(true);
            h.setSilent(true);
            h.setPersistent(false);
            h.setRemoveWhenFarAway(false);
            h.getEquipment().clear();
            h.setCanPickupItems(false);
            h.setLootTable(LootTables.EMPTY.getLootTable());
            h.getAttribute(Attribute.SCALE).setBaseValue(4.0);
            h.getAttribute(Attribute.MAX_HEALTH).setBaseValue(300);
            h.setHealth(300);
            h.getAttribute(Attribute.ATTACK_DAMAGE).setBaseValue(8);
            h.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(0.2);
            h.getAttribute(Attribute.FOLLOW_RANGE).setBaseValue(48);
        });

        List<BlockDisplay> parts = new ArrayList<>();
        Material skin = Material.STRIPPED_DARK_OAK_WOOD;
        // x, y, z (центр по x/z, низ по y), ширина, высота, глубина
        part(parts, loc, skin, -0.45f, 0f, 0f, 0.35f, 4f, 0.35f);   // ноги
        part(parts, loc, skin, 0.45f, 0f, 0f, 0.35f, 4f, 0.35f);
        part(parts, loc, skin, 0f, 4f, 0f, 1.3f, 2.6f, 0.6f);       // тело
        part(parts, loc, skin, -0.85f, 1.8f, 0f, 0.25f, 4.6f, 0.25f); // руки
        part(parts, loc, skin, 0.85f, 1.8f, 0f, 0.25f, 4.6f, 0.25f);
        part(parts, loc, skin, 0f, 6.6f, 0f, 0.3f, 1.4f, 0.3f);     // шея
        part(parts, loc, Material.IRON_BLOCK, -0.65f, 7.7f, 0f, 0.9f, 0.9f, 1.1f); // сирены
        part(parts, loc, Material.IRON_BLOCK, 0.65f, 7.7f, 0f, 0.9f, 0.9f, 1.1f);
        part(parts, loc, Material.BLACK_CONCRETE, -0.65f, 7.85f, 0.56f, 0.6f, 0.6f, 0.1f);
        part(parts, loc, Material.BLACK_CONCRETE, 0.65f, 7.85f, -0.56f, 0.6f, 0.6f, 0.1f);
        part(parts, loc, skin, 0f, 8f, 0f, 0.5f, 0.25f, 0.25f);     // перемычка
        monsters.put(body, parts);
    }

    private void part(List<BlockDisplay> parts, Location loc, Material m,
                      float x, float y, float z, float w, float h, float d) {
        Location at = loc.clone();
        at.setPitch(0);
        parts.add(loc.getWorld().spawn(at, BlockDisplay.class, b -> {
            b.setBlock(m.createBlockData());
            b.setPersistent(false);
            b.setTeleportDuration(2);
            b.setTransformation(new Transformation(
                    new Vector3f(x - w / 2, y, z - d / 2), new Quaternionf(),
                    new Vector3f(w, h, d), new Quaternionf()));
        }));
    }

    private void update() {
        ticks++;
        var it = monsters.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Husk body = e.getKey();
            if (!body.isValid()) {
                e.getValue().forEach(Entity::remove);
                it.remove();
                continue;
            }
            Location at = body.getLocation();
            at.setYaw(body.getBodyYaw());
            at.setPitch(0);
            e.getValue().forEach(b -> b.teleport(at));

            if (ticks % 200 == 0) {
                at.getWorld().playSound(at, "event.raid.horn", SoundCategory.HOSTILE, 6f, 0.5f);
            }
            if (ticks % 20 == 0) {
                for (Player p : at.getWorld().getPlayers()) {
                    if (p.getLocation().distanceSquared(at) < 400) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0));
                    }
                }
            }
        }
    }

    private void removeAll() {
        monsters.forEach((body, parts) -> {
            body.remove();
            parts.forEach(Entity::remove);
        });
        monsters.clear();
    }
}
