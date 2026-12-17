
package br.cs4legendary;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.command.*;

import java.util.*;

public final class CS4LegendaryItems extends org.bukkit.plugin.java.JavaPlugin implements Listener {

    private NamespacedKey itemKey;
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Set<UUID> healthBoostApplied = new HashSet<>();

    private static final Map<String, Material> MATERIALS = Map.ofEntries(
        Map.entry("escudo", Material.SHIELD),
        Map.entry("lampiao", Material.SOUL_LANTERN),
        Map.entry("gemeo1", Material.TURTLE_HELMET),
        Map.entry("gemeo2", Material.TURTLE_HELMET),
        Map.entry("dragao", Material.DRAGON_HEAD),
        Map.entry("espada", Material.GOLDEN_SWORD),
        Map.entry("tridente", Material.TRIDENT),
        Map.entry("pocao", Material.SPLASH_POTION),
        Map.entry("batata", Material.POTATO),
        Map.entry("pena", Material.FEATHER),
        Map.entry("picareta", Material.IRON_PICKAXE),
        Map.entry("bota", Material.DIAMOND_BOOTS)
    );

    private static final Map<String, String> NAMES = Map.ofEntries(
        Map.entry("escudo", "Escudo Lendário"),
        Map.entry("lampiao", "Lampião Lendário"),
        Map.entry("gemeo1", "Capacete Lendário do Gêmeo I"),
        Map.entry("gemeo2", "Capacete Lendário do Gêmeo II"),
        Map.entry("dragao", "Dragão Lendário"),
        Map.entry("espada", "Espada do Caçador"),
        Map.entry("tridente", "Tridente Lendário"),
        Map.entry("pocao", "Poção Lendária"),
        Map.entry("batata", "Batata do Bobo"),
        Map.entry("pena", "Pena Lendária"),
        Map.entry("picareta", "Picareta Lendária"),
        Map.entry("bota", "Bota Lendária")
    );

    @Override
    public void onEnable() {
        itemKey = new NamespacedKey(this, "legendary_item");
        Objects.requireNonNull(getCommand("cs4")).setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
        startHeldEffects();
        getLogger().info("CS4 Legendary Items ativado.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length < 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("§eUse: /cs4 give <escudo|lampiao|gemeo1|gemeo2|dragao|espada|tridente|pocao|batata|pena|picareta|bota> [jogador]");
            return true;
        }

        if (!sender.hasPermission("cs4.admin")) {
            sender.sendMessage("§cVocê não tem permissão.");
            return true;
        }

        String id = args[1].toLowerCase(Locale.ROOT);

        if (!MATERIALS.containsKey(id)) {
            sender.sendMessage("§cItem desconhecido. Use /cs4 give para ver a lista.");
            return true;
        }

        Player target;

        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);

            if (target == null) {
                sender.sendMessage("§cJogador não encontrado/online.");
                return true;
            }

        } else if (sender instanceof Player p) {
            target = p;

        } else {
            sender.sendMessage("§cInforme um jogador: /cs4 give " + id + " <jogador>");
            return true;
        }

        target.getInventory().addItem(createItem(id));
        sender.sendMessage("§aEntregue: " + NAMES.get(id) + " para " + target.getName() + ".");

        return true;
    }

    private ItemStack createItem(String id) {

        ItemStack stack = new ItemStack(MATERIALS.get(id));
        ItemMeta meta = stack.getItemMeta();

        meta.setDisplayName("§d✦ §6" + NAMES.get(id) + " §d✦");

        meta.setLore(switch (id) {
            case "escudo" -> List.of(
                "§7Use para disparar uma rajada sônica.",
                "§7Recarga: 5 segundos.",
                "§8Item Lendário CS4"
            );

            case "lampiao" -> List.of(
                "§7Na mão, deixa você e sua armadura invisíveis.",
                "§7Élitros, cabeças e sons continuam.",
                "§8Item Lendário CS4"
            );

            case "gemeo1", "gemeo2" -> List.of(
                "§7+5 corações de vida.",
                "§7Respiração subaquática infinita.",
                "§8Item Lendário CS4"
            );

            case "dragao" -> List.of(
                "§7Arremesse uma bola de dragão.",
                "§7Deixa uma nuvem de bafo no chão.",
                "§7Recarga: 10 segundos.",
                "§8Item Lendário CS4"
            );

            case "espada" -> List.of(
                "§7Na mão, concede Mau Presságio.",
                "§7Repulsão X.",
                "§8Item Lendário CS4"
            );

            case "tridente" -> List.of(
                "§7Aplica Cansaço de Mineração em quem acertar.",
                "§7Lealdade III. Não perde durabilidade.",
                "§8Item Lendário CS4"
            );

            case "pocao" -> List.of(
                "§7Arremesse: deixa uma nuvem que cega.",
                "§7Nunca acaba. Recarga: 3 segundos.",
                "§8Item Lendário CS4"
            );

            case "batata" -> List.of(
                "§7Carregar esta batata causa Lentidão IV.",
                "§8Item Lendário CS4"
            );

            case "pena" -> List.of(
                "§7Na mão, concede Levitação X.",
                "§8Item Lendário CS4"
            );

            case "picareta" -> List.of(
                "§7Eficiência XX e Fortuna X.",
                "§7Não perde durabilidade.",
                "§8Item Lendário CS4"
            );

            case "bota" -> List.of(
                "§7Calçada, concede Velocidade V.",
                "§8Item Lendário CS4"
            );

            default -> List.of("§8Item Lendário CS4");
        });

        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        meta.setUnbreakable(true);

        if (id.equals("picareta")) {
            meta.addEnchant(Enchantment.EFFICIENCY, 20, true);
            meta.addEnchant(Enchantment.FORTUNE, 10, true);
        }

        if (id.equals("espada")) {
            meta.addEnchant(Enchantment.KNOCKBACK, 10, true);
        }

        if (id.equals("tridente")) {
            meta.addEnchant(Enchantment.LOYALTY, 3, true);
        }

        stack.setItemMeta(meta);

        return stack;
    }

    private String getId(ItemStack item) {

        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        return item.getItemMeta()
            .getPersistentDataContainer()
            .get(itemKey, PersistentDataType.STRING);
    }

    private boolean ready(Player player, String ability, long seconds) {

        long now = System.currentTimeMillis();

        long next = cooldowns
            .getOrDefault(player.getUniqueId(), Map.of())
            .getOrDefault(ability, 0L);

        if (now < next) {
            long left = Math.max(1, (next - now + 999) / 1000);
            player.sendActionBar("§cRecarga: " + left + "s");
            return false;
        }

        cooldowns
            .computeIfAbsent(player.getUniqueId(), k -> new HashMap<>())
            .put(ability, now + seconds * 1000);

        return true;
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) return;

        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
            event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        String id = getId(event.getItem());

        if (id == null) return;

        switch (id) {

            case "escudo" -> {
                if (ready(player, "escudo", 5)) {
                    sonicBlast(player);
                }
            }

            case "dragao" -> {
                event.setCancelled(true);

                if (ready(player, "dragao", 10)) {
                    launchOrb(player, "dragon");
                }
            }

            case "pocao" -> {
                event.setCancelled(true);

                if (ready(player, "pocao", 3)) {
                    launchOrb(player, "blind");
                }
            }
        }
    }

    private void sonicBlast(Player player) {

        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();

        player.getWorld().playSound(
            eye,
            Sound.ENTITY_WARDEN_SONIC_BOOM,
            1.6f,
            1.0f
        );

        player.getWorld().spawnParticle(
            Particle.SONIC_BOOM,
            eye.clone().add(direction.clone().multiply(2)),
            1
        );

        Set<UUID> hit = new HashSet<>();

        for (double distance = 1; distance <= 12; distance += 0.5) {

            Location point = eye.clone().add(direction.clone().multiply(distance));

            player.getWorld().spawnParticle(
                Particle.SONIC_BOOM,
                point,
                1
            );

            for (Entity entity : player.getWorld().getNearbyEntities(
                point, 1.15, 1.15, 1.15
            )) {

                if (!(entity instanceof LivingEntity living) ||
                    entity.equals(player) ||
                    !hit.add(entity.getUniqueId())) {
                    continue;
                }

                living.damage(8.0, player);

                Vector push = direction.clone()
                    .multiply(1.25)
                    .setY(0.35);

                living.setVelocity(push);
            }
        }
    }

    private void launchOrb(Player player, String type) {

        Snowball orb = player.launchProjectile(Snowball.class);

        orb.setVelocity(
            player.getEyeLocation().getDirection().multiply(1.35)
        );

        orb.getPersistentDataContainer().set(
            itemKey,
            PersistentDataType.STRING,
            type
        );

        orb.setCustomName(
            type.equals("dragon") ? "Bola do Dragão" : "Poção Lendária"
        );

        player.getWorld().playSound(
            player.getLocation(),
            Sound.ENTITY_ENDER_DRAGON_SHOOT,
            1f,
            1.1f
        );
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {

        if (!(event.getEntity() instanceof Snowball orb)) return;

        String type = orb.getPersistentDataContainer()
            .get(itemKey, PersistentDataType.STRING);

        if (type == null) return;

        Location hit = event.getHitBlock() != null
            ? event.getHitBlock().getLocation().add(0.5, 1.0, 0.5)
            : orb.getLocation();

        if (type.equals("dragon")) {

            createCloud(
                hit,
                PotionEffectType.INSTANT_DAMAGE,
                100,
                4.0f,
                Color.PURPLE
            );

            hit.getWorld().playSound(
                hit,
                Sound.ENTITY_ENDER_DRAGON_GROWL,
                1f,
                1.2f
            );

            hit.getWorld().spawnParticle(
                Particle.DRAGON_BREATH,
                hit,
                45,
                1.2,
                0.25,
                1.2,
                0.04
            );

        } else {

            createCloud(
                hit,
                PotionEffectType.BLINDNESS,
                100,
                3.0f,
                Color.BLACK
            );

            hit.getWorld().spawnParticle(
                Particle.SMOKE,
                hit,
                35,
                1,
                0.3,
                1,
                0.03
            );
        }
    }

    private void createCloud(
        Location location,
        PotionEffectType effect,
        int duration,
        float radius,
        Color color
    ) {

        AreaEffectCloud cloud = location.getWorld()
            .spawn(location, AreaEffectCloud.class);

        cloud.setRadius(radius);
        cloud.setRadiusOnUse(-0.25f);
        cloud.setRadiusPerTick(-0.005f);
        cloud.setDuration(duration);
        cloud.setWaitTime(0);
        cloud.setReapplicationDelay(10);
        cloud.setColor(color);

        cloud.addCustomEffect(
            new PotionEffect(effect, 30, 0, true, true, true),
            true
        );
    }

    @EventHandler
    public void onTridentHit(EntityDamageByEntityEvent event) {

        if (!(event.getDamager() instanceof Trident trident)) return;

        String id = getId(trident.getItem());

        if (!"tridente".equals(id) ||
            !(event.getEntity() instanceof LivingEntity target)) {
            return;
        }

        target.addPotionEffect(
            new PotionEffect(
                PotionEffectType.MINING_FATIGUE,
                20 * 8,
                2,
                true,
                true,
                true
            )
        );
    }

    private void startHeldEffects() {

        new BukkitRunnable() {

            @Override
            public void run() {

                for (Player player : Bukkit.getOnlinePlayers()) {

                    ItemStack main = player.getInventory().getItemInMainHand();
                    String held = getId(main);

                    if ("lampiao".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.INVISIBILITY,
                                30,
                                0,
                                true,
                                false,
                                false
                            )
                        );
                    }

                    if ("espada".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.BAD_OMEN,
                                30,
                                0,
                                true,
                                false,
                                false
                            )
                        );
                    }

                    if ("batata".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.SLOWNESS,
                                30,
                                3,
                                true,
                                false,
                                false
                            )
                        );
                    }

                    if ("pena".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.LEVITATION,
                                30,
                                9,
                                true,
                                false,
                                false
                            )
                        );
                    }

                    ItemStack helmet = player.getInventory().getHelmet();
                    String head = getId(helmet);

                    if ("gemeo1".equals(head) || "gemeo2".equals(head)) {

                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.WATER_BREATHING,
                                30,
                                0,
                                true,
                                false,
                                false
                            )
                        );

                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.HEALTH_BOOST,
                                30,
                                1,
                                true,
                                false,
                                false
                            )
                        );

                        healthBoostApplied.add(player.getUniqueId());

                    } else if (healthBoostApplied.remove(player.getUniqueId())) {

                        player.removePotionEffect(PotionEffectType.HEALTH_BOOST);
                    }

                    if ("bota".equals(
                        getId(player.getInventory().getBoots())
                    )) {

                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.SPEED,
                                30,
                                4,
                                true,
                                false,
                                false
                            )
                        );
                    }
                }
            }

        }.runTaskTimer(this, 1L, 10L);
    }
}
