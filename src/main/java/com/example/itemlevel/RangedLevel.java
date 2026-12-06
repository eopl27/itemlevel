package com.example.itemlevel;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ItemLevelMod.MODID)
public class RangedLevel {
    // ดาเมจลูกธนูเพิ่มต่อเลเวล (3%)
    static final double DAMAGE_PER_LEVEL = 0.03;

    static boolean isRanged(ItemStack s) {
        return s.getItem() instanceof BowItem || s.getItem() instanceof CrossbowItem;
    }

    static ItemStack findBow(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (isRanged(s)) return s;
        s = p.getOffhandItem();
        return isRanged(s) ? s : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (!(e.getSource().getDirectEntity() instanceof AbstractArrow)) return;
        ItemStack s = findBow(p);
        if (s.isEmpty()) return;
        int lv = ItemLevelMod.getLevel(s);
        if (lv > 0) {
            e.setAmount((float) (e.getAmount() * (1.0 + lv * DAMAGE_PER_LEVEL)));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        if (e.getAmount() <= 0) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (!(e.getSource().getDirectEntity() instanceof AbstractArrow)) return;
        ItemStack s = findBow(p);
        if (s.isEmpty()) return;
        addExp(p, s, Math.max(1, Math.round(e.getAmount())));
    }

    static void addExp(ServerPlayer p, ItemStack s, long amount) {
        CompoundTag t = s.getOrCreateTag();
        int lv = t.getInt(ItemLevelMod.TAG_LEVEL);
        long exp = t.getLong(ItemLevelMod.TAG_EXP) + amount;
        boolean up = false;
        while (lv < Integer.MAX_VALUE && exp >= ItemLevelMod.need(lv)) {
            exp -= ItemLevelMod.need(lv);
            lv++;
            up = true;
        }
        t.putInt(ItemLevelMod.TAG_LEVEL, lv);
        t.putLong(ItemLevelMod.TAG_EXP, exp);
        if (up) {
            p.displayClientMessage(
                    Component.literal(s.getHoverName().getString() + " เลเวลอัป! Lv." + lv)
                            .withStyle(ChatFormatting.GOLD), true);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (!isRanged(s)) return;
        int lv = ItemLevelMod.getLevel(s);
        e.getToolTip().add(Component.literal("เลเวล: " + lv).withStyle(ChatFormatting.GOLD));
        e.getToolTip().add(Component.literal("EXP: " + ItemLevelMod.getExp(s) + " / " + ItemLevelMod.need(lv))
                .withStyle(ChatFormatting.GREEN));
    }
          }
