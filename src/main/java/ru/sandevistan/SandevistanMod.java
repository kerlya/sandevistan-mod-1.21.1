package ru.sandevistan;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.joml.Vector3f;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SandevistanMod implements ModInitializer {
    public static final Block DROP_POINT = Registry.register(
        Registries.BLOCK, Identifier.of("sandevistan", "drop_point"),
        new DropPointBlock(AbstractBlock.Settings.create().strength(3.0f, 6.0f).sounds(BlockSoundGroup.METAL).nonOpaque().luminance(s -> 7))
    );
    public static final Item DROP_POINT_ITEM = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "drop_point"),
        new BlockItem(DROP_POINT, new Item.Settings())
    );
    public static final Item SANDEVISTAN = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "sandevistan"),
        new Item(new Item.Settings().maxCount(1))
    );
    public static final Item KIROSHI_MK1 = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "kiroshi_mk1"),
        new Item(new Item.Settings().maxCount(1))
    );
    public static final Item METAL_ARMS = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "metal_arms"),
        new Item(new Item.Settings().maxCount(1))
    );
    public static final Item SARATOGA_M221 = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "saratoga_m221"),
        new SaratogaItem(new Item.Settings().maxCount(1))
    );
    public static final Item SMG_AMMO = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "smg_ammo"),
        new Item(new Item.Settings().maxCount(64))
    );
    public static final Item LEAD_PIPE = Registry.register(
        Registries.ITEM, Identifier.of("sandevistan", "lead_pipe"),
        new Item(new Item.Settings().maxCount(1).maxDamage(120).attributeModifiers(
            AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(Item.BASE_ATTACK_DAMAGE_MODIFIER_ID, 3.0, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                    new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID, -2.2, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.MAINHAND)
                .build()
        ))
    );
    public static final ScreenHandlerType<CyberwareScreenHandler> CYBERWARE_HANDLER = Registry.register(
        Registries.SCREEN_HANDLER, Identifier.of("sandevistan", "cyberware"),
        new ScreenHandlerType<>(CyberwareScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );
    public static final EntityType<RipperdocEntity> RIPPERDOC_ENTITY = Registry.register(
        Registries.ENTITY_TYPE, Identifier.of("sandevistan", "ripperdoc"),
        EntityType.Builder.create(RipperdocEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );
    public static final EntityType<ScavengerEntity> SCAVENGER_ENTITY = Registry.register(
        Registries.ENTITY_TYPE, Identifier.of("sandevistan", "scavenger"),
        EntityType.Builder.create(ScavengerEntity::new, SpawnGroup.MONSTER)
            .dimensions(0.6f, 1.8f)
            .build()
    );
    public static final EntityType<MaxTacEntity> MAXTAC_ENTITY = Registry.register(
        Registries.ENTITY_TYPE, Identifier.of("sandevistan", "maxtac"),
        EntityType.Builder.create(MaxTacEntity::new, SpawnGroup.MONSTER)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    private static final Identifier ARMOR_MOD_ID = Identifier.of("sandevistan", "cyberware_armor");
    private static final Identifier ARMS_ARMOR_MOD_ID = Identifier.of("sandevistan", "metal_arms_armor");
    private static final Identifier ARMS_TOUGHNESS_MOD_ID = Identifier.of("sandevistan", "metal_arms_toughness");
    private static final Identifier ARMS_DAMAGE_MOD_ID = Identifier.of("sandevistan", "metal_arms_damage");
    private static final Identifier ARMS_SPEED_MOD_ID = Identifier.of("sandevistan", "metal_arms_speed");
    private static final Identifier TRAIT_ARMOR_ID = Identifier.of("sandevistan", "trait_thick_skinned");
    private static final Identifier TRAIT_HEALTH_ID = Identifier.of("sandevistan", "trait_health");
    private static final Identifier TRAIT_SPEED_ID = Identifier.of("sandevistan", "trait_speed");
    private static final Identifier TRAIT_MELEE_ID = Identifier.of("sandevistan", "trait_melee");

    private static final SoundEvent ACTIVATE = sound("activate");
    public static final SoundEvent RINGTONE = sound("ringtone");
    public static final SoundEvent RIPPERDOC_AMBIENT = sound("ripperdoc_ambient");
    public static final SoundEvent RIPPERDOC_INTERACT = sound("ripperdoc_interact");
    public static final SoundEvent SARATOGA_SHOT = sound("saratoga_shot");
    public static final SoundEvent SARATOGA_RELOAD = sound("saratoga_reload");
    public static final SoundEvent SCAVENGER_HURT = sound("scavenger_hurt");
    public static final SoundEvent SCAVENGER_DEATH = sound("scavenger_death");
    public static final SoundEvent UI_CLICK = sound("ui_click");
    public static final SoundEvent GOOD_MORNING_NC = sound("good_morning_nc");
    public static final SoundEvent MAXTAC_LAND = sound("maxtac_land");
    public static final SoundEvent MAXTAC_SIREN = sound("maxtac_siren");

    public static final SoundEvent RADIO_TRACK_1 = sound("radio_track_1");
    public static final SoundEvent RADIO_TRACK_2 = sound("radio_track_2");
    public static final SoundEvent RADIO_TRACK_3 = sound("radio_track_3");
    public static final SoundEvent RADIO_TRACK_4 = sound("radio_track_4");
    public static final SoundEvent RADIO_TRACK_5 = sound("radio_track_5");
    public static final SoundEvent RADIO_TRACK_6 = sound("radio_track_6");
    public static final SoundEvent RADIO_TRACK_7 = sound("radio_track_7");
    public static final SoundEvent RADIO_TRACK_8 = sound("radio_track_8");
    public static final SoundEvent RADIO_TRACK_9 = sound("radio_track_9");
    public static final SoundEvent RADIO_TRACK_10 = sound("radio_track_10");
    public static final SoundEvent RADIO_TRACK_11 = sound("radio_track_11");
    public static final SoundEvent RADIO_TRACK_12 = sound("radio_track_12");
    public static final SoundEvent RADIO_TRACK_13 = sound("radio_track_13");
    public static final SoundEvent RADIO_TRACK_14 = sound("radio_track_14");
    public static final SoundEvent RADIO_TRACK_15 = sound("radio_track_15");
    public static final SoundEvent RADIO_TRACK_16 = sound("radio_track_16");
    public static final SoundEvent RADIO_TRACK_17 = sound("radio_track_17");
    public static final SoundEvent RADIO_TRACK_18 = sound("radio_track_18");
    public static final SoundEvent RADIO_TRACK_19 = sound("radio_track_19");
    public static final SoundEvent RADIO_TRACK_20 = sound("radio_track_20");
    public static final SoundEvent RADIO_AD_1 = sound("radio_ad_1");
    public static final SoundEvent RADIO_AD_2 = sound("radio_ad_2");
    public static final SoundEvent RADIO_AD_3 = sound("radio_ad_3");
    public static final SoundEvent RADIO_AD_4 = sound("radio_ad_4");
    public static final SoundEvent RADIO_AD_5 = sound("radio_ad_5");
    public static final SoundEvent RADIO_AD_6 = sound("radio_ad_6");
    public static final SoundEvent RADIO_AD_7 = sound("radio_ad_7");
    public static final SoundEvent RADIO_AD_8 = sound("radio_ad_8");

    private static final Map<UUID, Long> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> OVERUSE_COUNT = new HashMap<>();
    private static final Map<UUID, Long> LAST_USE_TIME = new HashMap<>();
    private static final Map<UUID, Long> PSYCHOSIS_END = new HashMap<>();
    private static final Map<UUID, String> LAST_SYNCED_SIG = new HashMap<>();

    private static final long ACTIVE_MS = 8000L;
    private static final long COOLDOWN_MS = 30000L;
    private static final long SAFE_INTERVAL_MS = 120000L;
    private static final long PSYCHOSIS_MS = 15000L;

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.of("sandevistan", name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static boolean isSandevistanActive(ServerPlayerEntity p) {
        return ACTIVE.getOrDefault(p.getUuid(), 0L) > System.currentTimeMillis();
    }

    public static boolean isCyberpsychosisActive(ServerPlayerEntity p) {
        return PSYCHOSIS_END.getOrDefault(p.getUuid(), 0L) > System.currentTimeMillis();
    }
    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(RIPPERDOC_ENTITY, RipperdocEntity.createRipperdocAttributes());
        FabricDefaultAttributeRegistry.register(SCAVENGER_ENTITY, ScavengerEntity.createScavengerAttributes());
        FabricDefaultAttributeRegistry.register(MAXTAC_ENTITY, MaxTacEntity.createMaxTacAttributes());
        DropPointManager.init();

        PayloadTypeRegistry.playC2S().register(ActivatePayload.ID, ActivatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenCyberwarePayload.ID, OpenCyberwarePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PhoneActionPayload.ID, PhoneActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BuyImplantPayload.ID, BuyImplantPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CraftImplantPayload.ID, CraftImplantPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReloadWeaponPayload.ID, ReloadWeaponPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ShootWeaponPayload.ID, ShootWeaponPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SellItemPayload.ID, SellItemPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectCharacterPayload.ID, SelectCharacterPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncCyberwarePayload.ID, SyncCyberwarePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncBackVisualPayload.ID, SyncBackVisualPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPhonePayload.ID, SyncPhonePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenShopPayload.ID, OpenShopPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenDropPointPayload.ID, OpenDropPointPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MaxTacLandingPayload.ID, MaxTacLandingPayload.CODEC);

        FixerContractManager.register();
        RipperdocManager.register();
        ClinicGenerator.register();
        ScavengerCampGenerator.register();
        MaxTacManager.register();

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (player.getMainHandStack().isOf(SARATOGA_M221)) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player.getMainHandStack().isOf(SARATOGA_M221)) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            UUID id = p.getUuid();
            ACTIVE.remove(id);
            COOLDOWN.remove(id);
            OVERUSE_COUNT.remove(id);
            LAST_USE_TIME.remove(id);
            PSYCHOSIS_END.remove(id);

            String lp = CyberwareStorage.get(server).getLifepath(id);
            LifepathManager.applyNamePrefix(p, lp);

            forceSyncCyberware(p);
            boolean hasSandy = hasSandevistanEquipped(p);
            for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(p, new SyncBackVisualPayload(other.getId(), hasSandevistanEquipped(other)));
                ServerPlayNetworking.send(other, new SyncBackVisualPayload(p.getId(), hasSandy));
            }
            FixerContractManager.onPlayerJoin(p);
        });

        ServerPlayNetworking.registerGlobalReceiver(ActivatePayload.ID,
            (payload, context) -> context.server().execute(() -> activate(context.player())));

        ServerPlayNetworking.registerGlobalReceiver(SelectCharacterPayload.ID,
            (payload, context) -> context.server().execute(() ->
                LifepathManager.handleSelect(context.player(), payload.lifepath(), payload.traitsJoined())));

        ServerPlayNetworking.registerGlobalReceiver(ShootWeaponPayload.ID,
            (payload, context) -> context.server().execute(() ->
                SaratogaItem.handleShootRequest(context.player(), payload.aiming())));

        ServerPlayNetworking.registerGlobalReceiver(SellItemPayload.ID,
            (payload, context) -> context.server().execute(() ->
                DropPointManager.handleSell(context.player(), payload.itemId(), payload.sellAll())));

        ServerPlayNetworking.registerGlobalReceiver(ReloadWeaponPayload.ID,
            (payload, context) -> context.server().execute(() -> {
                ServerPlayerEntity p = context.player();
                ItemStack main = p.getMainHandStack();
                if (main.isOf(SARATOGA_M221)) {
                    SaratogaItem.startReload(p, main);
                }
            }));

        ServerPlayNetworking.registerGlobalReceiver(PhoneActionPayload.ID,
            (payload, context) -> context.server().execute(() ->
                FixerContractManager.handlePhoneAction(context.player(), payload.action(), payload.targetPlayer(), payload.textData(), payload.amount())));

        ServerPlayNetworking.registerGlobalReceiver(BuyImplantPayload.ID,
            (payload, context) -> context.server().execute(() ->
                RipperdocManager.handleBuy(context.player(), payload.implantId())));

        ServerPlayNetworking.registerGlobalReceiver(CraftImplantPayload.ID,
            (payload, context) -> context.server().execute(() ->
                CyberCraftManager.handleCraft(context.player(), payload.recipeId())));

        ServerPlayNetworking.registerGlobalReceiver(OpenCyberwarePayload.ID,
            (payload, context) -> context.server().execute(() -> {
                ServerPlayerEntity p = context.player();
                CyberwareStorage storage = CyberwareStorage.get(context.server());
                p.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inv, player) -> new CyberwareScreenHandler(syncId, inv, storage.getInventory(player)),
                    Text.translatable("gui.sandevistan.title")
                ));
            }));

        ServerTickEvents.END_SERVER_TICK.register(SandevistanMod::tick);
    }
    public static boolean hasSandevistanEquipped(ServerPlayerEntity p) {
        if (p.getServer() == null) return false;
        return CyberwareStorage.get(p.getServer()).getSlots(p.getUuid()).get(0).isOf(SANDEVISTAN);
    }

    public static boolean hasKiroshiEquipped(ServerPlayerEntity p) {
        if (p.getServer() == null) return false;
        return CyberwareStorage.get(p.getServer()).getSlots(p.getUuid()).get(1).isOf(KIROSHI_MK1);
    }

    public static boolean hasMetalArmsEquipped(ServerPlayerEntity p) {
        if (p.getServer() == null) return false;
        return CyberwareStorage.get(p.getServer()).getSlots(p.getUuid()).get(2).isOf(METAL_ARMS);
    }

    public static void forceSyncCyberware(ServerPlayerEntity p) {
        if (p.getServer() == null) return;
        CyberwareStorage st = CyberwareStorage.get(p.getServer());
        UUID id = p.getUuid();
        boolean hasSandy = hasSandevistanEquipped(p);
        boolean hasKiroshi = hasKiroshiEquipped(p);
        boolean hasArms = hasMetalArmsEquipped(p);
        int lvl = st.getLevel(id);
        int xp = st.getXp(id);
        int next = st.getXpForNextLevel(lvl);
        int usedCap = LifepathManager.getUsedCyberwareCapacity(p);
        int maxCap = LifepathManager.getMaxCyberwareCapacity(p);
        boolean psycho = isCyberpsychosisActive(p);
        String sig = hasSandy + ":" + hasKiroshi + ":" + hasArms + ":" + lvl + ":" + xp + ":" + usedCap + ":" + maxCap + ":" + psycho;
        LAST_SYNCED_SIG.put(id, sig);
        ServerPlayNetworking.send(p, new SyncCyberwarePayload(hasSandy, hasKiroshi, hasArms, lvl, xp, next, usedCap, maxCap, psycho));
    }

    public static void triggerPsychosis(ServerPlayerEntity p, long now) {
        UUID id = p.getUuid();
        if (PSYCHOSIS_END.getOrDefault(id, 0L) > now) return;
        PSYCHOSIS_END.put(id, now + PSYCHOSIS_MS);
        OVERUSE_COUNT.put(id, 0);
        p.sendMessage(Text.translatable("msg.sandevistan.psychosis"), false);
        p.damage(p.getDamageSources().magic(), 3.0f);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 220, 0, true, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 300, 2, true, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 300, 1, true, false, true));
        p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 1.5f, 0.75f);
        forceSyncCyberware(p);
    }

    private static void activate(ServerPlayerEntity p) {
        long now = System.currentTimeMillis();
        UUID id = p.getUuid();
        if (!hasSandevistanEquipped(p) || ACTIVE.getOrDefault(id, 0L) > now || COOLDOWN.getOrDefault(id, 0L) > now) return;

        long lastUse = LAST_USE_TIME.getOrDefault(id, 0L);
        int count = (now - lastUse > SAFE_INTERVAL_MS) ? 1 : OVERUSE_COUNT.getOrDefault(id, 0) + 1;
        OVERUSE_COUNT.put(id, count);
        LAST_USE_TIME.put(id, now);

        ACTIVE.put(id, now + ACTIVE_MS);
        COOLDOWN.put(id, now + COOLDOWN_MS);
        p.getServerWorld().playSound(null, p.getBlockPos(), ACTIVATE, SoundCategory.PLAYERS, 1f, 1f);

        int psychoThreshold = LifepathManager.getPsychosisThreshold(p);
        if (count == psychoThreshold - 1) {
            p.sendMessage(Text.translatable("msg.sandevistan.overload"), true);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0, true, false, true));
            p.damage(p.getDamageSources().magic(), 2.0f);
        } else if (count >= psychoThreshold) {
            triggerPsychosis(p, now);
        }
    }
    private static void tick(MinecraftServer server) {
        FixerContractManager.tick(server);
        long now = System.currentTimeMillis();
        CyberwareStorage st = CyberwareStorage.get(server);

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            long worldTicks = p.getWorld().getTime();
            UUID id = p.getUuid();
            World w = p.getWorld();

            boolean hasSandy = hasSandevistanEquipped(p);
            boolean hasKiroshi = hasKiroshiEquipped(p);
            boolean hasArms = hasMetalArmsEquipped(p);
            int lvl = st.getLevel(id);
            int xp = st.getXp(id);
            int next = st.getXpForNextLevel(lvl);
            int usedCap = LifepathManager.getUsedCyberwareCapacity(p);
            int maxCap = LifepathManager.getMaxCyberwareCapacity(p);
            boolean psychoNow = isCyberpsychosisActive(p);
            String sig = hasSandy + ":" + hasKiroshi + ":" + hasArms + ":" + lvl + ":" + xp + ":" + usedCap + ":" + maxCap + ":" + psychoNow;
            if (!sig.equals(LAST_SYNCED_SIG.get(id))) {
                LAST_SYNCED_SIG.put(id, sig);
                ServerPlayNetworking.send(p, new SyncCyberwarePayload(hasSandy, hasKiroshi, hasArms, lvl, xp, next, usedCap, maxCap, psychoNow));
                for (ServerPlayerEntity otherPlayer : server.getPlayerManager().getPlayerList()) {
                    ServerPlayNetworking.send(otherPlayer, new SyncBackVisualPayload(p.getId(), hasSandy));
                }
            }

            int overload = usedCap - maxCap;
            if (overload > 0 && !psychoNow) {
                if (worldTicks % 100 == 0) {
                    w.addParticle(new DustParticleEffect(new Vector3f(1.0f, 0.1f, 0.25f), 1.0f),
                        p.getX() + (w.random.nextDouble() - 0.5) * 0.8,
                        p.getY() + 1.1 + (w.random.nextDouble() - 0.5) * 0.6,
                        p.getZ() + (w.random.nextDouble() - 0.5) * 0.8, 0, 0, 0);
                }
                if (worldTicks % 240 == 0) {
                    float chance = Math.min(0.45f, 0.08f * overload);
                    if (w.random.nextFloat() < chance) {
                        p.sendMessage(Text.translatable("msg.sandevistan.chrome_overload"), true);
                        triggerPsychosis(p, now);
                        psychoNow = true;
                    }
                }
            }

            boolean thickSkinned = st.hasTrait(id, "thick_skinned");
            boolean fragile = st.hasTrait(id, "fragile");
            boolean tough = st.hasTrait(id, "tough");
            boolean athlete = st.hasTrait(id, "athlete");
            boolean heavyFooted = st.hasTrait(id, "heavy_footed");
            boolean nightOwl = st.hasTrait(id, "night_owl");
            boolean brittleBones = st.hasTrait(id, "brittle_bones");
            boolean fastMetab = st.hasTrait(id, "fast_metabolism");
            boolean slowMetab = st.hasTrait(id, "slow_metabolism");
            boolean brawler = st.hasTrait(id, "street_brawler");
            boolean softTouch = st.hasTrait(id, "soft_touch");
            boolean photophobia = st.hasTrait(id, "photophobia");
            boolean isNomad = "nomad".equals(st.getLifepath(id));

            if (brittleBones && p.fallDistance > 2.5f) {
                p.fallDistance *= 1.20f;
            }

            EntityAttributeInstance armorAttr = p.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
            if (armorAttr != null) {
                boolean hasMod = armorAttr.hasModifier(ARMOR_MOD_ID);
                if (hasSandy && !hasMod) armorAttr.addTemporaryModifier(new EntityAttributeModifier(ARMOR_MOD_ID, 5.0, EntityAttributeModifier.Operation.ADD_VALUE));
                else if (!hasSandy && hasMod) armorAttr.removeModifier(ARMOR_MOD_ID);

                boolean hasArmsMod = armorAttr.hasModifier(ARMS_ARMOR_MOD_ID);
                if (hasArms && !hasArmsMod) armorAttr.addTemporaryModifier(new EntityAttributeModifier(ARMS_ARMOR_MOD_ID, 1.0, EntityAttributeModifier.Operation.ADD_VALUE));
                else if (!hasArms && hasArmsMod) armorAttr.removeModifier(ARMS_ARMOR_MOD_ID);

                boolean hasTraitArmor = armorAttr.hasModifier(TRAIT_ARMOR_ID);
                if (thickSkinned && !hasTraitArmor) armorAttr.addTemporaryModifier(new EntityAttributeModifier(TRAIT_ARMOR_ID, 2.0, EntityAttributeModifier.Operation.ADD_VALUE));
                else if (!thickSkinned && hasTraitArmor) armorAttr.removeModifier(TRAIT_ARMOR_ID);
            }

            EntityAttributeInstance hpAttr = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (hpAttr != null) {
                hpAttr.removeModifier(TRAIT_HEALTH_ID);
                double hpBonus = (tough ? 4.0 : 0.0) + (fragile ? -4.0 : 0.0);
                if (hpBonus != 0.0) {
                    hpAttr.addTemporaryModifier(new EntityAttributeModifier(TRAIT_HEALTH_ID, hpBonus, EntityAttributeModifier.Operation.ADD_VALUE));
                }
                if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
            }
            EntityAttributeInstance moveAttr = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (moveAttr != null) {
                moveAttr.removeModifier(TRAIT_SPEED_ID);
                double spdBonus = (athlete ? 0.15 : 0.0) + (heavyFooted ? -0.10 : 0.0);
                if (spdBonus != 0.0) {
                    moveAttr.addTemporaryModifier(new EntityAttributeModifier(TRAIT_SPEED_ID, spdBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            }

            EntityAttributeInstance dmgAttr = p.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (dmgAttr != null) {
                boolean hasDmg = dmgAttr.hasModifier(ARMS_DAMAGE_MOD_ID);
                if (hasArms && !hasDmg) dmgAttr.addTemporaryModifier(new EntityAttributeModifier(ARMS_DAMAGE_MOD_ID, 2.0, EntityAttributeModifier.Operation.ADD_VALUE));
                else if (!hasArms && hasDmg) dmgAttr.removeModifier(ARMS_DAMAGE_MOD_ID);

                dmgAttr.removeModifier(TRAIT_MELEE_ID);
                double meleeBonus = (brawler ? 2.0 : 0.0) + (softTouch ? -1.5 : 0.0);
                if (meleeBonus != 0.0) {
                    dmgAttr.addTemporaryModifier(new EntityAttributeModifier(TRAIT_MELEE_ID, meleeBonus, EntityAttributeModifier.Operation.ADD_VALUE));
                }
            }

            if (nightOwl && worldTicks % 40 == 0) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 240, 0, true, false, false));
            }

            if (photophobia && worldTicks % 60 == 0 && w.isDay() && !w.isRaining() && w.isSkyVisible(p.getBlockPos()) && p.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 0, true, false, true));
                p.addExhaustion(0.4f);
            }

            if (worldTicks % 80 == 0) {
                if ((isNomad || fastMetab) && p.getHungerManager().getFoodLevel() < 20) {
                    p.getHungerManager().add(1, 0.2f);
                }
                if (fastMetab && p.getHealth() < p.getMaxHealth() && p.getHungerManager().getFoodLevel() >= 18) {
                    p.heal(1.0f);
                }
                if (slowMetab && p.isSprinting()) {
                    p.addExhaustion(1.2f);
                }
            }

            EntityAttributeInstance toughAttr = p.getAttributeInstance(EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
            if (toughAttr != null) {
                boolean hasTough = toughAttr.hasModifier(ARMS_TOUGHNESS_MOD_ID);
                if (hasArms && !hasTough) toughAttr.addTemporaryModifier(new EntityAttributeModifier(ARMS_TOUGHNESS_MOD_ID, 1.0, EntityAttributeModifier.Operation.ADD_VALUE));
                else if (!hasArms && hasTough) toughAttr.removeModifier(ARMS_TOUGHNESS_MOD_ID);
            }

            EntityAttributeInstance spdAttr = p.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_SPEED);
            if (spdAttr != null) {
                boolean hasSpd = spdAttr.hasModifier(ARMS_SPEED_MOD_ID);
                if (hasArms && !hasSpd) spdAttr.addTemporaryModifier(new EntityAttributeModifier(ARMS_SPEED_MOD_ID, -0.08, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                else if (!hasArms && hasSpd) spdAttr.removeModifier(ARMS_SPEED_MOD_ID);
            }

            long psychosisEnd = PSYCHOSIS_END.getOrDefault(id, 0L);
            if (psychosisEnd > now) {
                if (worldTicks % 30 == 0) {
                    SoundEvent hallucination = switch (w.random.nextInt(4)) {
                        case 0 -> SoundEvents.ENTITY_ENDERMAN_STARE;
                        case 1 -> SoundEvents.ENTITY_GHAST_SCREAM;
                        case 2 -> SoundEvents.AMBIENT_CAVE.value();
                        default -> SoundEvents.ENTITY_WARDEN_HEARTBEAT;
                    };
                    p.playSoundToPlayer(hallucination, SoundCategory.HOSTILE, 0.9f, 0.6f + w.random.nextFloat() * 0.5f);
                }
                if (worldTicks % 50 == 0) {
                    Text glitchText = switch (w.random.nextInt(3)) {
                        case 0 -> Text.translatable("msg.sandevistan.glitch.0");
                        case 1 -> Text.translatable("msg.sandevistan.glitch.1");
                        default -> Text.translatable("msg.sandevistan.glitch.2");
                    };
                    p.sendMessage(glitchText, true);
                }
                if (worldTicks % 40 == 0 && p.getHealth() > 2.0f) {
                    p.damage(p.getDamageSources().magic(), 1.0f);
                }
                w.addParticle(new DustParticleEffect(new Vector3f(0.95f, 0.05f, 0.1f), 1.3f),
                    p.getX() + (w.random.nextDouble() - 0.5),
                    p.getY() + 1.0 + (w.random.nextDouble() - 0.5),
                    p.getZ() + (w.random.nextDouble() - 0.5), 0, 0, 0);
            } else {
                PSYCHOSIS_END.remove(id);
            }

            long end = ACTIVE.getOrDefault(id, 0L);
            if (end <= now) { ACTIVE.remove(id); continue; }

            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 3, 4, true, false, true));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 3, 3, true, false, true));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 3, 1, true, false, true));
            p.fallDistance = 0;

            for (Entity e : w.getOtherEntities(p, new Box(p.getX() - 30, p.getY() - 30, p.getZ() - 30, p.getX() + 30, p.getY() + 30, p.getZ() + 30))) {
                if (e.squaredDistanceTo(p) > 900) continue;
                if (e instanceof ServerPlayerEntity sp && ACTIVE.getOrDefault(sp.getUuid(), 0L) > now) continue;
                if (e instanceof LivingEntity living) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 3, 4, true, false, true));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 3, 3, true, false, true));
                }
                if (e instanceof ProjectileEntity projectile) projectile.setVelocity(projectile.getVelocity().multiply(0.65));
            }
            w.addParticle(new DustParticleEffect(new Vector3f(0.78f, 0.9f, 0.12f), 1.0f), p.getX(), p.getY() + 0.8, p.getZ(), 0, 0, 0);
        }
    }
}
