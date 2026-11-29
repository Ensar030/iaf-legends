package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.dread.entity.GlacialOrb;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Taming Black Frost: the crown, and fully charged shots of the Staff of the Dreaded Queen. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class BlackFrostTameGameTests {
    private BlackFrostTameGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, boolean crown) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "frost_tamer"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        if (crown) {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(LegendsItems.DREAD_QUEEN_CROWN.get()));
        }
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(10, 2, 20))));
        p.setYRot(-90.0F); // looking east, towards the dragon
        p.setXRot(0.0F);
        return p;
    }

    private static BlackFrost frost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlackFrost frost = LegendsEntities.BLACK_FROST.get().create(level);
        frost.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(16, 2, 20))));
        frost.finalizeSpawn(level, level.getCurrentDifficultyAt(frost.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        frost.setNoAi(true);
        level.addFreshEntity(frost);
        return frost;
    }

    /** Fires a staff orb and lets it burst on the dragon, as if it had flown the whole way. */
    private static void hit(ServerLevel level, ServerPlayer player, BlackFrost frost, float power) {
        GlacialOrb orb = GlacialOrb.shoot(level, player, power);
        orb.moveTo(frost.position().add(0.0, 1.0, 0.0));
        orb.burst(level);
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aCrownedPlayerTamesBlackFrostWithFullShots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, true);
        BlackFrost frost = frost(helper);
        float health = frost.getHealth();
        hit(level, player, frost, 1.0F);
        helper.assertTrue(!frost.isTame() && frost.tameProgress() == 1, "one shot is not enough");
        helper.assertTrue(frost.getHealth() == health, "the shots do not hurt her");
        hit(level, player, frost, 1.0F);
        helper.assertTrue(!frost.isTame() && frost.tameProgress() == 2, "nor two");
        hit(level, player, frost, 1.0F);
        helper.assertTrue(frost.isTame(), "the third bows her head");
        helper.assertTrue(player.getUUID().equals(frost.getOwnerUUID()), "and the shooter is her owner");
        helper.assertTrue(frost.getQueenId() == null, "she is bound to the queen no more");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void withoutTheCrownOrFullChargeNothingIsTamed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlackFrost frost = frost(helper);
        ServerPlayer bare = player(helper, false);
        for (int i = 0; i < 4; i++) {
            hit(level, bare, frost, 1.0F);
        }
        helper.assertTrue(!frost.isTame() && frost.tameProgress() == 0, "no crown, no taming");
        ServerPlayer crowned = player(helper, true);
        for (int i = 0; i < 4; i++) {
            hit(level, crowned, frost, 0.5F);
        }
        helper.assertTrue(!frost.isTame() && frost.tameProgress() == 0, "half charges do not count");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aTamedBlackFrostIsNoLongerTheQueens(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = LegendsEntities.DREAD_QUEEN.get().create(level);
        queen.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(30, 2, 20))));
        level.addFreshEntity(queen);
        BlackFrost frost = frost(helper);
        frost.bindToQueen(queen);
        queen.summonBlackFrost(level); // the queen has a dragon of her own; ours is a stranger to her
        ServerPlayer player = player(helper, true);
        frost.tameBy(player);
        helper.assertTrue(frost.isTame() && frost.getCommander() == null, "a tamed dragon takes no orders from the queen");
        helper.assertTrue(player.getUUID().equals(frost.getOwnerUUID()), "and obeys her owner");
        helper.succeed();
    }
}
