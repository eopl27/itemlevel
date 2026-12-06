package com.example.itemlevel;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = ItemLevelMod.MODID)
public class MonsterLevel {
    // ===== ปรับค่าตรงนี้ได้ =====
    static final int BLOCKS_PER_LEVEL = 100;      // เพิ่ม 1 เลเวลทุกกี่บล็อก
    static final double HEALTH_PER_LEVEL = 0.10;  // เลือดเพิ่มต่อเลเวล (10%)
    static final double DAMAGE_PER_LEVEL = 0.05;  // ดาเมจเพิ่มต่อเลเวล (5%)
    static final boolean ONLY_HOSTILE = true;     // false = ทุกตัวรวมสัตว์

    private static final UUID HP_UUID = UUID.nameUUIDFromBytes("monsterlevel_hp".getBytes());
    private static final UUID DMG_UUID = UUID.nameUUIDFromBytes("monsterlevel_dmg".getBytes());

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        if (!(e.getEntity() instanceof Mob mob)) return;
        if (ONLY_HOSTILE && !(mob instanceof Enemy)) return;
        if (mob.getType().is(Tags.EntityTypes.BOSSES)) return;

        CompoundTag data = mob.getPersistentData();
        if (data.getBoolean("ML_Done")) return;
        data.putBoolean("ML_Done", true);

        BlockPos sp = e.getLevel().getSharedSpawnPos();
        double dx = mob.getX() - sp.getX();
        double dz = mob.getZ() - sp.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (e.getLevel().dimension() == Level.NETHER) dist *= 8;

        int lvl = (int) (dist / BLOCKS_PER_LEVEL);
        if (lvl <= 0) return;
        data.putInt("ML_Level", lvl);

        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.addPermanentModifier(new AttributeModifier(
                    HP_UUID, "monsterlevel health", lvl * HEALTH_PER_LEVEL,
                    AttributeModifier.Operation.MULTIPLY_BASE));
            mob.setHealth(mob.getMaxHealth());
        }

        AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.addPermanentModifier(new AttributeModifier(
                    DMG_UUID, "monsterlevel damage", lvl * DAMAGE_PER_LEVEL,
                    AttributeModifier.Operation.MULTIPLY_BASE));
        }

        if (!mob.hasCustomName()) {
            mob.setCustomName(mob.getType().getDescription().copy()
                    .append(Component.literal(" Lv." + lvl)));
            mob.setCustomNameVisible(true);
        }
    }
  }
