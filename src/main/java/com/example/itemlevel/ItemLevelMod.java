package com.example.itemlevel;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod(ItemLevelMod.MODID)
public class ItemLevelMod {
    public static final String MODID = "itemlevel";

    static final double WEAPON_DAMAGE_PER_LEVEL = 0.2;
    static final double MINING_SPEED_PER_LEVEL = 0.02;
    static final double ARMOR_PER_LEVEL = 0.1;
    static final double ARMOR_BONUS_CAP = 8.0;
    static final double TOUGHNESS_PER_LEVEL = 0.05;
    static final double TOUGHNESS_BONUS_CAP = 4.0;

    static final String TAG_LEVEL = "IL_Level";
    static final String TAG_EXP = "IL_Exp";

    private static final UUID[] ARMOR_UUIDS = new UUID[4];
    private static final UUID[] TOUGH_UUIDS = new UUID[4];
    private static final UUID WEAPON_UUID = UUID.nameUUIDFromBytes("itemlevel_weapon".getBytes());

    static {
        for (int i = 0; i < 4; i++) {
            ARMOR_UUIDS[i] = UUID.nameUUIDFromBytes(("itemlevel_armor_" + i).getBytes());
            TOUGH_UUIDS[i] = UUID.nameUUIDFromBytes(("itemlevel_tough_" + i).getBytes());
        }
    }

    public ItemLevelMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    static boolean isArmor(ItemStack s) {
        return s.getItem() instanceof ArmorItem;
    }

    static boolean isTool(ItemStack s) {
        return s.getItem() instanceof DiggerItem;
    }

    static boolean isWeapon(ItemStack s) {
        Item i = s.getItem();
        return i instanceof SwordItem || i instanceof DiggerItem || i instanceof TridentItem;
    }

    static boolean levelable(ItemStack s) {
        return isArmor(s) || isWeapon(s);
    }

    static int getLevel(ItemStack s) {
        CompoundTag t = s.getTag();
        return t == null ? 0 : t.getInt(TAG_LEVEL);
    }

    static long getExp(ItemStack s) {
        CompoundTag t = s.getTag();
        return t == null ? 0L : t.getLong(TAG_EXP);
    }

    static long need(int level) {
        return 50L + 25L * level + (long) level * level;
    }

    static void addExp(ServerPlayer p, ItemStack s, long amount) {
        if (amount <= 0 || !levelable(s)) return;
        CompoundTag t = s.getOrCreateTag();
        int lv = t.getInt(TAG_LEVEL);
        long exp = t.getLong(TAG_EXP) + amount;
        boolean up = false;
        while (lv < Integer.MAX_VALUE && exp >= need(lv)) {
            exp -= need(lv);
            lv++;
            up = true;
        }
        t.putInt(TAG_LEVEL, lv);
        t.putLong(TAG_EXP, exp);
        if (up) {
            p.displayClientMessage(
                    Component.literal(s.getHoverName().getString() + " เลเวลอัป! Lv." + lv)
                            .withStyle(ChatFormatting.GOLD), true);
        }
    }

    @SubscribeEvent
    public void onDamage(LivingDamageEvent e) {
        float amt = e.getAmount();
        if (amt <= 0) return;
        long exp = Math.max(1, Math.round(amt));

        if (e.getEntity() instanceof ServerPlayer victim) {
            for (ItemStack s : victim.getArmorSlots()) {
                if (isArmor(s)) addExp(victim, s, exp);
            }
        }

        if (e.getSource().getEntity() instanceof ServerPlayer attacker
                && e.getSource().getDirectEntity() == attacker) {
            ItemStack s = attacker.getMainHandItem();
            if (isWeapon(s)) addExp(attacker, s, exp);
        }
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p)) return;
        ItemStack s = p.getMainHandItem();
        if (!isTool(s)) return;
        BlockState state = e.getState();
        float hardness = state.getDestroySpeed(e.getLevel(), e.getPos());
        if (hardness <= 0) return;
        addExp(p, s, Math.max(1, Math.round(hardness)));
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack s = e.getEntity().getMainHandItem();
        if (!isTool(s)) return;
        int lv = getLevel(s);
        if (lv > 0) e.setNewSpeed((float) (e.getNewSpeed() * (1.0 + lv * MINING_SPEED_PER_LEVEL)));
    }

    @SubscribeEvent
    public void onAttributes(ItemAttributeModifierEvent e) {
        ItemStack s = e.getItemStack();
        int lv = getLevel(s);
        if (lv <= 0) return;

        if (s.getItem() instanceof ArmorItem armor) {
            EquipmentSlot slot = armor.getEquipmentSlot();
            if (e.getSlotType() != slot) return;
            int i = slot.getIndex();
            double ar = Math.min(lv * ARMOR_PER_LEVEL, ARMOR_BONUS_CAP);
            double tg = Math.min(lv * TOUGHNESS_PER_LEVEL, TOUGHNESS_BONUS_CAP);
            e.addModifier(Attributes.ARMOR, new AttributeModifier(
                    ARMOR_UUIDS[i], "itemlevel armor", ar, AttributeModifier.Operation.ADDITION));
            e.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(
                    TOUGH_UUIDS[i], "itemlevel toughness", tg, AttributeModifier.Operation.ADDITION));
        } else if (isWeapon(s) && e.getSlotType() == EquipmentSlot.MAINHAND) {
            e.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                    WEAPON_UUID, "itemlevel damage", lv * WEAPON_DAMAGE_PER_LEVEL,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (!levelable(s)) return;
        int lv = getLevel(s);
        e.getToolTip().add(Component.literal("เลเวล: " + lv).withStyle(ChatFormatting.GOLD));
        e.getToolTip().add(Component.literal("EXP: " + getExp(s) + " / " + need(lv))
                .withStyle(ChatFormatting.GREEN));
    }
}
