package br.cs4legendary;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.enchantments.Enchantment;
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
    private final List<Cloud> clouds = new ArrayList<>();
    private final Set<UUID> twinDeathsInProgress = new HashSet<>();

    private static final ItemStack AIR = new ItemStack(Material.AIR);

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
        startClouds();

        getLogger().info("CS4 Legendary Items ativado.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cs4.admin")) {
            sender.sendMessage("§cVocê não tem permissão.");
            return true;
        }

        if (args.length >= 1 && args[0].toLowerCase(Locale.ROOT).startsWith("atributs")) {
            applyAttributes(sender, args);
            return true;
        }

        if (args.length < 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("§eUse: /cs4 give <item|all> [jogador]");
            sender.sendMessage("§eUse: /cs4 atributs:<nome> (ex.: Escudo_Lendario)");
            return true;
        }

        String id = args[1].toLowerCase(Locale.ROOT);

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
            sender.sendMessage("§cInforme um jogador.");
            return true;
        }

        if (id.equals("all")) {

            for (String legendaryId : MATERIALS.keySet()) {
                Map<Integer, ItemStack> leftovers =
                    target.getInventory().addItem(createItem(legendaryId));

                leftovers.values().forEach(item ->
                    target.getWorld().dropItemNaturally(target.getLocation(), item)
                );
            }

            sender.sendMessage("§aOs 12 Itens Lendários foram entregues para " + target.getName() + "!");
            return true;
        }

        if (!MATERIALS.containsKey(id)) {
            sender.sendMessage("§cItem desconhecido. Use /cs4 give all ou informe um item.");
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

        stack.setItemMeta(meta);
        applyPower(stack, id);

        return stack;
    }

    private List<String> loreFor(String id) {
        return switch (id) {
            case "escudo" -> List.of(
                "§7Rajada sônica poderosa.",
                "§7Dano: 10 corações.",
                "§7Recarga: 5 segundos.",
                "§8Item Lendário CS4"
            );

            case "lampiao" -> List.of(
                "§7Fica invisível para os outros jogadores.",
                "§7Esconde corpo, armadura e itens das mãos.",
                "§7A hotbar continua normal para você.",
                "§7Funciona na mão principal ou secundária.",
                "§8Item Lendário CS4"
            );

            case "gemeo1", "gemeo2" -> List.of(
                "§7+5 corações de vida.",
                "§7Respiração subaquática infinita.",
                "§7Ligação mortal entre os gêmeos.",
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
        };
    }

    // Marca, encantamentos, atributos e componentes. Nome e aparência não mudam.
    private void applyPower(ItemStack stack, String id) {

        Material type = stack.getType();
        ItemMeta meta = stack.getItemMeta();

        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        meta.setLore(loreFor(id));
        meta.setUnbreakable(true);
        meta.setMaxStackSize(1);
        meta.setRarity(ItemRarity.EPIC);
        addEnchants(meta, id);

        switch (id) {
            case "espada" -> {
                meta.setAttributeModifiers(null);
                attribute(meta, Attribute.ATTACK_DAMAGE, "espada_dano", 7, EquipmentSlotGroup.MAINHAND);
                attribute(meta, Attribute.ATTACK_SPEED, "espada_velocidade", -2.4, EquipmentSlotGroup.MAINHAND);
            }
            case "picareta" -> {
                meta.setAttributeModifiers(null);
                attribute(meta, Attribute.ATTACK_DAMAGE, "picareta_dano", 5, EquipmentSlotGroup.MAINHAND);
                attribute(meta, Attribute.ATTACK_SPEED, "picareta_velocidade", -2.8, EquipmentSlotGroup.MAINHAND);
            }
            case "tridente" -> {
                if (type != Material.TRIDENT) {
                    meta.setAttributeModifiers(null);
                    Material.TRIDENT.getDefaultAttributeModifiers(EquipmentSlot.HAND)
                        .forEach(meta::addAttributeModifier);
                }
            }
            case "gemeo1", "gemeo2" -> {
                boolean alreadyArmor = keepDefaults(meta, type, EquipmentSlot.HEAD);
                attribute(meta, Attribute.MAX_HEALTH, id + "_vida", 10, EquipmentSlotGroup.HEAD);
                if (!alreadyArmor) {
                    attribute(meta, Attribute.ARMOR, id + "_armadura", 3, EquipmentSlotGroup.HEAD);
                    attribute(meta, Attribute.ARMOR_TOUGHNESS, id + "_resistencia", 3, EquipmentSlotGroup.HEAD);
                } else if (type == Material.TURTLE_HELMET) {
                    // No lendário a proteção é 3/3, como no mod.
                    meta.removeAttributeModifier(Attribute.ARMOR);
                    meta.removeAttributeModifier(Attribute.ARMOR_TOUGHNESS);
                    attribute(meta, Attribute.ARMOR, id + "_armadura", 3, EquipmentSlotGroup.HEAD);
                    attribute(meta, Attribute.ARMOR_TOUGHNESS, id + "_resistencia", 3, EquipmentSlotGroup.HEAD);
                }
            }
            case "bota" -> {
                boolean alreadyArmor = keepDefaults(meta, type, EquipmentSlot.FEET);
                // Bota de diamante já tem 3 de armadura; só ganha a tenacidade que falta.
                if (!alreadyArmor) {
                    attribute(meta, Attribute.ARMOR, "bota_armadura", 3, EquipmentSlotGroup.FEET);
                    attribute(meta, Attribute.ARMOR_TOUGHNESS, "bota_resistencia", 3, EquipmentSlotGroup.FEET);
                } else if (type == Material.DIAMOND_BOOTS) {
                    meta.removeAttributeModifier(Attribute.ARMOR_TOUGHNESS);
                    attribute(meta, Attribute.ARMOR_TOUGHNESS, "bota_resistencia", 3, EquipmentSlotGroup.FEET);
                }
            }
            default -> { }
        }

        stack.setItemMeta(meta);

        // Itens que não são do espaço certo passam a poder ser vestidos.
        if (id.startsWith("gemeo") && type.getEquipmentSlot() != EquipmentSlot.HEAD) {
            stack.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD).build());
        }
        if (id.equals("bota") && type.getEquipmentSlot() != EquipmentSlot.FEET) {
            stack.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.FEET).build());
        }
        // Picareta minera como a de netherita.
        if (id.equals("picareta")) {
            stack.setData(DataComponentTypes.TOOL,
                new ItemStack(Material.NETHERITE_PICKAXE).getData(DataComponentTypes.TOOL));
        }
        // No mod a batata lendária não é comida.
        if (id.equals("batata") && type == Material.POTATO) {
            stack.unsetData(DataComponentTypes.CONSUMABLE);
            stack.unsetData(DataComponentTypes.FOOD);
        }
        // O escudo lendário não bloqueia: só dispara a rajada.
        if (id.equals("escudo")) {
            stack.unsetData(DataComponentTypes.BLOCKS_ATTACKS);
        }
    }

    private boolean keepDefaults(ItemMeta meta, Material type, EquipmentSlot slot) {
        if (type.getEquipmentSlot() != slot) return false;

        if (!meta.hasAttributeModifiers()) {
            type.getDefaultAttributeModifiers(slot).forEach(meta::addAttributeModifier);
        }
        return true;
    }

    private void attribute(ItemMeta meta, Attribute attribute, String name, double value, EquipmentSlotGroup slot) {
        meta.addAttributeModifier(attribute, new AttributeModifier(
            new NamespacedKey(this, name), value, AttributeModifier.Operation.ADD_NUMBER, slot));
    }

    private void addEnchants(ItemMeta meta, String id) {

        Map<Enchantment, Integer> enchants = switch (id) {
            case "espada" -> Map.of(
                Enchantment.KNOCKBACK, 10, Enchantment.SHARPNESS, 5, Enchantment.SMITE, 5);
            case "picareta" -> Map.of(Enchantment.EFFICIENCY, 20, Enchantment.FORTUNE, 10);
            case "tridente" -> Map.of(
                Enchantment.LOYALTY, 3, Enchantment.IMPALING, 5, Enchantment.CHANNELING, 1,
                Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1);
            case "gemeo1", "gemeo2" -> Map.of(
                Enchantment.PROTECTION, 4, Enchantment.RESPIRATION, 3, Enchantment.AQUA_AFFINITY, 1,
                Enchantment.THORNS, 3, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1);
            case "bota" -> Map.of(
                Enchantment.PROTECTION, 4, Enchantment.FEATHER_FALLING, 4, Enchantment.DEPTH_STRIDER, 3,
                Enchantment.SOUL_SPEED, 3, Enchantment.THORNS, 3, Enchantment.UNBREAKING, 3,
                Enchantment.MENDING, 1);
            default -> Map.of();
        };

        enchants.forEach((enchant, level) -> meta.addEnchant(enchant, level, true));
    }

    // Aceita "Escudo_Lendario", "escudo lendário" ou o id curto "escudo".
    private String normalize(String text) {
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replace(' ', '_');
    }

    private static final Map<String, String> COMMAND_NAMES = Map.ofEntries(
        Map.entry("escudo", "Escudo_Lendario"),
        Map.entry("lampiao", "Lampiao_Lendario"),
        Map.entry("gemeo1", "Capacete_Gemeo_1"),
        Map.entry("gemeo2", "Capacete_Gemeo_2"),
        Map.entry("dragao", "Dragao_Lendario"),
        Map.entry("espada", "Espada_Do_Cacador"),
        Map.entry("tridente", "Tridente_Lendario"),
        Map.entry("pocao", "Pocao_Lendaria"),
        Map.entry("batata", "Batata_Do_Bobo"),
        Map.entry("pena", "Pena_Lendaria"),
        Map.entry("picareta", "Picareta_Lendaria"),
        Map.entry("bota", "Bota_Lendaria")
    );

    private String findId(String input) {
        String wanted = normalize(input);

        for (String id : MATERIALS.keySet()) {
            if (id.equals(wanted) || normalize(COMMAND_NAMES.get(id)).equals(wanted)) {
                return id;
            }
        }

        return null;
    }

    private void applyAttributes(CommandSender sender, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cSomente um jogador pode usar este comando.");
            return;
        }

        // /cs4 atributs:Nome  ou  /cs4 atributs Nome
        int colon = args[0].indexOf(':');
        String name = colon >= 0
            ? args[0].substring(colon + 1)
            : String.join("_", Arrays.copyOfRange(args, 1, args.length));

        String id = findId(name);

        if (id == null) {
            List<String> options = COMMAND_NAMES.values().stream().sorted().toList();
            sender.sendMessage("§cAtributo desconhecido. Opções: §f" + String.join(", ", options));
            return;
        }

        ItemStack held = player.getInventory().getItemInMainHand();

        if (held.getType().isAir()) {
            sender.sendMessage("§cSegure um item na mão principal.");
            return;
        }

        if (getId(held) != null) {
            sender.sendMessage("§cEsse item já tem um poder lendário. Use outro item.");
            return;
        }

        if (held.getAmount() != 1) {
            sender.sendMessage("§cSegure só 1 item (não uma pilha).");
            return;
        }

        applyPower(held, id);
        player.getInventory().setItemInMainHand(held);

        sender.sendMessage("§aPoder de " + NAMES.get(id) + " aplicado ao item na mão.");
    }

    private String getId(ItemStack item) {

        if (item == null || !item.hasItemMeta()) return null;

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

        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
            event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();

        // Baús, portas etc. continuam abrindo (a menos que esteja agachado).
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && !player.isSneaking()
            && event.getClickedBlock().getType().isInteractable()) return;

        if (player.getGameMode() == GameMode.SPECTATOR) return;

        String id = getId(event.getItem());

        if (!isClickPower(id)) return;

        // Mão secundária só vale se a principal não tiver um poder de clique.
        if (event.getHand() == EquipmentSlot.OFF_HAND
            && isClickPower(getId(player.getInventory().getItemInMainHand()))) return;

        event.setUseItemInHand(Event.Result.DENY);

        switch (id) {
            case "escudo" -> {
                if (ready(player, "escudo", 5)) {
                    player.setCooldown(event.getItem(), 100);
                    sonicBlast(player);
                }
            }
            case "dragao" -> breathe(player, event.getItem());
            case "pocao" -> {
                if (ready(player, "pocao", 3)) {
                    player.setCooldown(event.getItem(), 60);
                    launchOrb(player, "blind", event.getItem());
                }
            }
        }
    }

    private boolean isClickPower(String id) {
        return "escudo".equals(id) || "dragao".equals(id) || "pocao".equals(id);
    }

    private void breathe(Player player, ItemStack item) {
        if (ready(player, "dragao", 10)) {
            player.setCooldown(item, 200);
            launchOrb(player, "dragon", item);
        }
    }

    // Soltar o Dragão (tecla Q) também dispara.
    @EventHandler(ignoreCancelled = true)
    public void onDragonDrop(PlayerDropItemEvent event) {

        ItemStack item = event.getItemDrop().getItemStack();

        if (!"dragao".equals(getId(item))) return;

        Player player = event.getPlayer();

        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline() && !player.isDead()) breathe(player, item);
        });
    }

    // Lendários caídos não somem e só são destruídos por cacto ou pelo void.
    @EventHandler(ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (getId(event.getEntity().getItemStack()) != null) {
            event.getEntity().setUnlimitedLifetime(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(EntityDamageEvent event) {

        if (!(event.getEntity() instanceof Item item) || getId(item.getItemStack()) == null) return;

        if (event.getCause() != EntityDamageEvent.DamageCause.CONTACT
            && event.getCause() != EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {

        String id = getId(event.getItemInHand());

        if ("lampiao".equals(id) || "dragao".equals(id) || "batata".equals(id)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cEste item lendário não pode ser colocado no chão.");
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

            player.getWorld().spawnParticle(Particle.SONIC_BOOM, point, 1);

            for (Entity entity : player.getWorld().getNearbyEntities(
                point, 1.15, 1.15, 1.15
            )) {

                if (!(entity instanceof LivingEntity living) ||
                    entity.equals(player) ||
                    !hit.add(entity.getUniqueId())) {
                    continue;
                }

                if (living instanceof Player other && (other.getGameMode() == GameMode.SPECTATOR
                    || other.getGameMode() == GameMode.CREATIVE)) {
                    continue;
                }

                double before = living.getHealth() + living.getAbsorptionAmount();

                living.damage(20.0, DamageSource.builder(DamageType.INDIRECT_MAGIC)
                    .withCausingEntity(player)
                    .withDirectEntity(player)
                    .build());

                // Sem dano (PvP desligado, equipe), sem empurrão.
                if (living.getHealth() + living.getAbsorptionAmount() < before) {
                    living.setVelocity(direction.clone().multiply(1.25).setY(0.35));
                }
            }
        }
    }

    private void launchOrb(Player player, String type, ItemStack item) {

        boolean dragon = type.equals("dragon");

        Snowball orb = player.launchProjectile(Snowball.class);

        Vector direction = player.getEyeLocation().getDirection();

        if (!dragon) {
            direction.setY(direction.getY() + 0.3);
            direction.normalize();
        }

        orb.setVelocity(direction.multiply(dragon ? 1.35 : 0.7));
        orb.setItem(item.asOne());

        orb.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, type);

        player.getWorld().playSound(
            player.getLocation(),
            dragon ? Sound.ENTITY_ENDER_DRAGON_SHOOT : Sound.ENTITY_SPLASH_POTION_THROW,
            1f,
            dragon ? 1.1f : 0.8f
        );
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {

        if (!(event.getEntity() instanceof Snowball orb)) return;

        String type = orb.getPersistentDataContainer()
            .get(itemKey, PersistentDataType.STRING);

        if (type == null || !(orb.getShooter() instanceof Player owner)) return;

        boolean dragon = type.equals("dragon");
        Location hit = orb.getLocation();

        event.setCancelled(true);
        orb.remove();

        hit.getWorld().spawnParticle(Particle.SMOKE, hit.clone().add(0, 0.3, 0), 35, 1, 0.3, 1, 0.03);
        hit.getWorld().playSound(
            hit,
            dragon ? Sound.ENTITY_ENDER_DRAGON_GROWL : Sound.ENTITY_SPLASH_POTION_BREAK,
            1f,
            1.2f
        );

        clouds.add(new Cloud(hit, owner.getUniqueId(), dragon));
    }

    private static final class Cloud {
        private final Location center;
        private final UUID owner;
        private final boolean dragon;
        private final Map<UUID, Integer> lastHit = new HashMap<>();
        private double radius;
        private int age;

        private Cloud(Location center, UUID owner, boolean dragon) {
            this.center = center;
            this.owner = owner;
            this.dragon = dragon;
            this.radius = dragon ? 4.0 : 3.0;
        }
    }

    // Nuvens de 5 s que encolhem e nunca afetam quem lançou.
    private void startClouds() {
        Bukkit.getScheduler().runTaskTimer(this, () -> clouds.removeIf(cloud -> {
            if (cloud.age % 5 == 0) pulse(cloud);
            cloud.age++;
            cloud.radius -= 0.005;
            return cloud.age >= 100 || cloud.radius < 0.5;
        }), 1L, 1L);
    }

    private void pulse(Cloud cloud) {

        Location c = cloud.center;
        double r = cloud.radius;

        c.getWorld().spawnParticle(Particle.ENTITY_EFFECT, c.clone().add(0, 0.2, 0), 40,
            r * 0.5, 0.1, r * 0.5, 0.0, cloud.dragon ? Color.fromRGB(0xA020F0) : Color.BLACK);

        Player owner = Bukkit.getPlayer(cloud.owner);

        if (owner == null) return;

        for (Entity entity : c.getWorld().getNearbyEntities(c, r, 1.5, r)) {

            if (!(entity instanceof LivingEntity target) || target.equals(owner) || target.isDead()) continue;

            if (target instanceof Player other && other.getGameMode() == GameMode.SPECTATOR) continue;

            double dx = target.getLocation().getX() - c.getX();
            double dz = target.getLocation().getZ() - c.getZ();
            Integer last = cloud.lastHit.get(target.getUniqueId());

            if (dx * dx + dz * dz > r * r || (last != null && cloud.age - last < 10)) continue;

            cloud.lastHit.put(target.getUniqueId(), cloud.age);

            if (cloud.dragon) {
                target.damage(3.0, DamageSource.builder(DamageType.INDIRECT_MAGIC)
                    .withCausingEntity(owner)
                    .withDirectEntity(owner)
                    .build());
            } else {
                target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0));
            }

            cloud.radius -= 0.25;
        }
    }

    // Item comum com o atributo do tridente: vale no golpe corpo a corpo.
    @EventHandler(ignoreCancelled = true)
    public void onAttributeMelee(EntityDamageByEntityEvent event) {

        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK ||
            !(event.getDamager() instanceof Player player) ||
            !(event.getEntity() instanceof LivingEntity target)) {
            return;
        }

        ItemStack held = player.getInventory().getItemInMainHand();

        if (held.getType() == Material.TRIDENT || !"tridente".equals(getId(held))) return;

        target.addPotionEffect(
            new PotionEffect(PotionEffectType.MINING_FATIGUE, 20 * 8, 2, true, true, true)
        );
    }

    @EventHandler(ignoreCancelled = true)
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

    @EventHandler
    public void onTwinDeath(PlayerDeathEvent event) {

        Player deadPlayer = event.getEntity();

        if (!isWearingTwinHelmet(deadPlayer)) return;

        if (!twinDeathsInProgress.add(deadPlayer.getUniqueId())) return;

        for (Player target : Bukkit.getOnlinePlayers()) {

            if (target.equals(deadPlayer)) continue;

            if (!isWearingTwinHelmet(target)) continue;

            if (!twinDeathsInProgress.add(target.getUniqueId())) continue;

            Bukkit.getScheduler().runTask(this, () -> {

                if (target.isOnline() && !target.isDead()) {
                    target.setHealth(0.0);
                }
            });
        }
    }

    private boolean isWearingTwinHelmet(Player player) {

        String id = getId(player.getInventory().getHelmet());

        return "gemeo1".equals(id) || "gemeo2".equals(id);
    }

    @EventHandler
    public void onTwinRespawn(PlayerRespawnEvent event) {

        UUID id = event.getPlayer().getUniqueId();

        Bukkit.getScheduler().runTask(this, () -> {
            twinDeathsInProgress.remove(id);
        });
    }

    private void startHeldEffects() {

        new BukkitRunnable() {

            @Override
            public void run() {

                for (Player player : Bukkit.getOnlinePlayers()) {

                    if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;

                    String held = getId(player.getInventory().getItemInMainHand());

                    if (isHoldingLampion(player)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.INVISIBILITY,
                                30, 0, true, false, false
                            )
                        );
                    }

                    if ("espada".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.BAD_OMEN,
                                40, 0, false, false, true
                            )
                        );
                    }

                    if ("batata".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.SLOWNESS,
                                30, 3, true, false, false
                            )
                        );
                    }

                    if ("pena".equals(held)) {
                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.LEVITATION,
                                30, 9, true, false, false
                            )
                        );
                    }

                    String head = getId(player.getInventory().getHelmet());

                    if ("gemeo1".equals(head) || "gemeo2".equals(head)) {

                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.WATER_BREATHING,
                                30, 0, true, false, false
                            )
                        );
                    }

                    if ("bota".equals(
                        getId(player.getInventory().getBoots())
                    )) {

                        player.addPotionEffect(
                            new PotionEffect(
                                PotionEffectType.SPEED,
                                30, 4, true, false, false
                            )
                        );
                    }
                }

                updateLampionEquipment();
            }

        }.runTaskTimer(this, 1L, 10L);
    }

    private void updateLampionEquipment() {

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {

                // O próprio jogador continua vendo seus itens normalmente.
                if (viewer.equals(target)) continue;

                if (isHoldingLampion(target)) {
                    hideEquipment(viewer, target);
                } else {
                    restoreEquipment(viewer, target);
                }
            }
        }
    }

    private boolean isHoldingLampion(Player player) {

        String mainHand = getId(player.getInventory().getItemInMainHand());
        String offHand = getId(player.getInventory().getItemInOffHand());

        return "lampiao".equals(mainHand) || "lampiao".equals(offHand);
    }

    private void hideEquipment(Player viewer, Player target) {

        // Esconde os itens das duas mãos para os outros jogadores.
        viewer.sendEquipmentChange(target, EquipmentSlot.HAND, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND, AIR);

        // Esconde armadura, capacete e élitros.
        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.FEET, AIR);
    }

    private void restoreEquipment(Player viewer, Player target) {

        var equipment = target.getInventory();

        ItemStack mainHand = equipment.getItemInMainHand();
        ItemStack offHand = equipment.getItemInOffHand();
        ItemStack helmet = equipment.getHelmet();
        ItemStack chestplate = equipment.getChestplate();
        ItemStack leggings = equipment.getLeggings();
        ItemStack boots = equipment.getBoots();

        viewer.sendEquipmentChange(target, EquipmentSlot.HAND,
            mainHand == null ? AIR : mainHand);
        viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND,
            offHand == null ? AIR : offHand);
        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD,
            helmet == null ? AIR : helmet);
        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST,
            chestplate == null ? AIR : chestplate);
        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS,
            leggings == null ? AIR : leggings);
        viewer.sendEquipmentChange(target, EquipmentSlot.FEET,
            boots == null ? AIR : boots);
    }
}
