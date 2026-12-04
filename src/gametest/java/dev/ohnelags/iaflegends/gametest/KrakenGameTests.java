package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.kraken.TentacleGeometry;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import dev.ohnelags.iaflegends.kraken.entity.KrakenPart;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The Kraken. FakePlayers cannot be hurt, so the victims here are zombies; every behaviour is driven through the
 * entity's own methods rather than through its pathfinding.
 */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class KrakenGameTests {
    private static final BlockPos CENTRE = new BlockPos(20, 10, 20);

    private KrakenGameTests() {
    }

    /** A block of water around the Kraken's spot. */
    private static void flood(GameTestHelper helper) {
        for (int x = 6; x <= 34; x++) {
            for (int y = 2; y <= 21; y++) {
                for (int z = 6; z <= 34; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    private static Kraken kraken(GameTestHelper helper, boolean sleeping) {
        Kraken kraken = LegendsEntities.KRAKEN.get().create(helper.getLevel());
        kraken.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(CENTRE)));
        kraken.setNoAi(true);
        kraken.setSleeping(sleeping);
        helper.getLevel().addFreshEntity(kraken);
        kraken.updateParts();
        return kraken;
    }

    private static Zombie zombie(GameTestHelper helper, BlockPos rel) {
        Zombie zombie = new Zombie(helper.getLevel());
        zombie.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        zombie.baseTick();
        return zombie;
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "kraken_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void tentacleGeometryIsPureAndBounded(GameTestHelper helper) {
        Vec3 centre = new Vec3(10, 20, 10);
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            for (long t = 0; t < 400; t += 37) {
                Vec3 a = TentacleGeometry.tip(i, centre, 33.0F, t, false, false, 0.0F, null);
                Vec3 b = TentacleGeometry.tip(i, centre, 33.0F, t, false, false, 0.0F, null);
                helper.assertTrue(a.equals(b), "the same inputs give the same tip");
                helper.assertTrue(a.distanceTo(centre) < TentacleGeometry.MAX_REACH, "an idle tentacle stays near the body");
            }
            Vec3 target = centre.add(9, -1, 3);
            helper.assertTrue(TentacleGeometry.tip(i, centre, 0, 5, false, false, 1.0F, target).distanceTo(target) < 1.0E-6,
                    "a fully reached tentacle ends on its target");
            helper.assertTrue(TentacleGeometry.tip(i, centre, 0, 5, false, true, 1.0F, target)
                    .equals(TentacleGeometry.stump(i, centre, 0)), "a severed tentacle is only a stump");
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void partsHaveReservedIdsAndCanBePicked(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = kraken(helper, false);
        helper.runAfterDelay(3, () -> {
            ServerLevel level = helper.getLevel();
            Set<Integer> ids = new HashSet<>();
            ids.add(kraken.getId());
            for (var part : kraken.getParts()) {
                helper.assertTrue(ids.add(part.getId()), "every part has an id of its own");
                helper.assertTrue(level.getEntityOrPart(part.getId()) == part, "the level finds part " + part.getId());
            }
            helper.assertTrue(kraken.getParts().length == 17, "a beak, eight tentacle tips and eight middles");
            KrakenPart tentacle = kraken.tentaclePart(3);
            boolean found = level.getEntities((Entity) null, tentacle.getBoundingBox().inflate(0.1)).contains(tentacle);
            helper.assertTrue(found, "a ray or an explosion near a tentacle tip finds the part");
            helper.assertTrue(kraken.getBoundingBoxForCulling().contains(tentacle.centre()), "parts lie inside the culling box");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aTentacleIsSeveredAndGrowsBack(GameTestHelper helper) {
        helper.runAfterDelay(12, () -> {
            flood(helper);
            Kraken kraken = kraken(helper, false);
            ServerPlayer attacker = player(helper, new BlockPos(5, 3, 5));
            KrakenPart tip = kraken.tentaclePart(2);
            float health = kraken.getHealth();
            helper.assertTrue(tip.hurt(helper.getLevel().damageSources().playerAttack(attacker), 15.0F), "a tentacle can be hit");
            helper.assertTrue(!kraken.isSevered(2), "15 damage does not sever it");
            kraken.invulnerableTime = 0;
            tip.hurt(helper.getLevel().damageSources().playerAttack(attacker), 30.0F);
            helper.assertTrue(kraken.isSevered(2), "45 damage severs a 40 health tentacle");
            helper.assertTrue(kraken.getHealth() < health, "tentacle hits also hurt the body");
            helper.assertTrue(!tip.hurt(helper.getLevel().damageSources().playerAttack(attacker), 5.0F), "a stump cannot be hit");
            boolean dropped = !helper.getLevel().getEntitiesOfClass(ItemEntity.class, kraken.getBoundingBoxForCulling(),
                    e -> e.getItem().is(LegendsItems.KRAKEN_TENTACLE.get())).isEmpty();
            helper.assertTrue(dropped, "a severed tentacle drops a Kraken Tentacle; kraken=" + kraken.position() + " part=" + kraken.tentaclePart(2).centre() + " items=" + helper.getLevel().getEntitiesOfClass(ItemEntity.class, kraken.getBoundingBoxForCulling().inflate(50)).size() + " box=" + kraken.getBoundingBoxForCulling());
            kraken.regrow(helper.getLevel().getGameTime() + Kraken.REGROW_TICKS);
            helper.assertTrue(!kraken.isSevered(2) && kraken.tentacleHealth(2) == Kraken.TENTACLE_HEALTH, "it grows back with full health");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void aSleepingKrakenWakesWhenHitOrLured(GameTestHelper helper) {
        flood(helper);
        Kraken hit = kraken(helper, true);
        helper.assertTrue(hit.isSleeping(), "it sleeps");
        hit.tentaclePart(0).hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertTrue(!hit.isSleeping(), "a hit on a tentacle wakes it");
        Kraken lured = kraken(helper, true);
        int woke = Kraken.wakeNear(helper.getLevel(), lured.position(), 10.0, null);
        helper.assertTrue(woke >= 1 && !lured.isSleeping(), "a lure wakes sleepers in range");
        Kraken far = kraken(helper, true);
        far.moveTo(far.getX() + 100, far.getY(), far.getZ());
        helper.assertTrue(Kraken.wakeNear(helper.getLevel(), lured.position(), 10.0, null) == 0 && far.isSleeping(), "but not those out of range");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aBoatWithAPlayerWakesTheKraken(GameTestHelper helper) {
        helper.runAfterDelay(12, () -> {
            flood(helper);
            Kraken kraken = kraken(helper, true);
            Boat empty = new Boat(helper.getLevel(), 0, 0, 0);
            empty.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(24, 22, 20))));
            helper.getLevel().addFreshEntity(empty);
            kraken.checkWakeTriggers();
            helper.assertTrue(kraken.isSleeping(), "an empty boat does not wake it");
            net.minecraft.world.entity.player.Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
            rider.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(24, 22, 20))));
            boolean ok = rider.startRiding(empty, true);
            kraken.checkWakeTriggers();
            helper.assertTrue(!kraken.isSleeping(), "a boat with a player does; riding=" + ok + " passengers=" + empty.getPassengers().size() + " boat=" + empty.position() + " k=" + kraken.position());
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void tentaclesGrabAndCrushASwimmer(GameTestHelper helper) {
        helper.runAfterDelay(12, () -> {
            flood(helper);
            Kraken kraken = kraken(helper, false);
            Zombie victim = zombie(helper, new BlockPos(26, 10, 20));
            long now = helper.getLevel().getGameTime();
            kraken.grabNearby(now);
            helper.assertTrue(kraken.heldTentacles() >= 1 && kraken.heldTentacles() <= kraken.maxGrabs(), "it grabs, up to its limit; held=" + kraken.heldTentacles() + " wet=" + victim.isInWaterOrBubble() + " vpos=" + victim.position() + " kpos=" + kraken.centre() + " alive=" + victim.isAlive() + " noai=" + kraken.isNoAi());
            float before = victim.getHealth();
            for (int t = 0; t <= 40; t++) {
                victim.invulnerableTime = 0;
                kraken.updateGrabs(now + t);
            }
            helper.assertTrue(victim.getHealth() < before, "the held swimmer is crushed");
            victim.kill();
            kraken.updateGrabs(now + 50);
            helper.assertTrue(kraken.heldTentacles() == 0, "tentacles let go of the dead");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void aBoatWithAPlayerIsCrushed(GameTestHelper helper) {
        helper.runAfterDelay(12, () -> {
            flood(helper);
            Kraken kraken = kraken(helper, false);
            Boat boat = new Boat(helper.getLevel(), 0, 0, 0);
            boat.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(26, 22, 20))));
            helper.getLevel().addFreshEntity(boat);
            net.minecraft.world.entity.player.Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
            rider.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(26, 22, 20))));
            rider.startRiding(boat, true);
            long now = helper.getLevel().getGameTime();
            kraken.grabNearby(now);
            helper.assertTrue(kraken.heldTentacles() >= 1, "a tentacle wraps the boat");
            kraken.updateGrabs(now + Kraken.BOAT_CRUSH_TICKS - 1);
            helper.assertTrue(!boat.isRemoved(), "it holds on for a while first");
            kraken.updateGrabs(now + Kraken.BOAT_CRUSH_TICKS);
            helper.assertTrue(boat.isRemoved(), "then the boat splinters");
            helper.assertTrue(rider.getVehicle() == null, "and its rider is thrown into the water");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void inkBlindsNearbyCreatures(GameTestHelper helper) {
        helper.runAfterDelay(12, () -> {
            flood(helper);
            Kraken kraken = kraken(helper, false);
            Zombie near = zombie(helper, new BlockPos(25, 10, 20));
            kraken.ink();
            helper.assertTrue(near.hasEffect(MobEffects.BLINDNESS), "ink blinds what is close");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void sleepAndSeveredTentaclesSurviveASave(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = kraken(helper, true);
        kraken.sever(5);
        kraken.setHome(helper.absolutePos(CENTRE));
        CompoundTag tag = new CompoundTag();
        kraken.addAdditionalSaveData(tag);
        Kraken loaded = LegendsEntities.KRAKEN.get().create(helper.getLevel());
        loaded.readAdditionalSaveData(tag);
        helper.assertTrue(loaded.isSleeping() && loaded.isSevered(5) && !loaded.isSevered(4), "sleep and severed tentacles are saved");
        helper.assertTrue(helper.absolutePos(CENTRE).equals(loaded.home()), "so is its home");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void aBeakHitHurtsMoreThanABodyHit(GameTestHelper helper) {
        flood(helper);
        Kraken a = kraken(helper, false);
        Kraken b = kraken(helper, false);
        ServerPlayer attacker = player(helper, new BlockPos(5, 3, 5));
        a.beakPart().hurt(helper.getLevel().damageSources().playerAttack(attacker), 10.0F);
        b.hurt(helper.getLevel().damageSources().playerAttack(attacker), 10.0F);
        helper.assertTrue(a.getHealth() < b.getHealth(), "the beak is a weak spot");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void anExplosionWakesASleepingKraken(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = kraken(helper, true);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(30, 10, 20)));
        helper.getLevel().explode(null, at.x, at.y, at.z, 1.0F, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        helper.assertTrue(!kraken.isSleeping(), "an explosion within earshot wakes it");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theKrakenDropsItsTreasures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.LOOT_TABLE, dev.ohnelags.iaflegends.IafLegends.id("entities/kraken")));
        Kraken kraken = LegendsEntities.KRAKEN.get().create(level);
        kraken.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(CENTRE)));
        int grasp = 0;
        for (int i = 0; i < 200; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, kraken)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, kraken.position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
            var drops = table.getRandomItems(params);
            helper.assertTrue(drops.stream().anyMatch(d -> d.is(LegendsItems.KRAKEN_BEAK.get())), "every Kraken drops a beak");
            helper.assertTrue(drops.stream().anyMatch(d -> d.is(LegendsItems.KRAKEN_TENTACLE.get())), "and tentacles");
            helper.assertTrue(drops.stream().anyMatch(d -> d.is(LegendsItems.ABYSSAL_INK.get())), "and ink");
            if (drops.stream().anyMatch(d -> d.is(LegendsItems.KRAKEN_GRASP.get()))) {
                grasp++;
            }
        }
        helper.assertTrue(grasp > 20 && grasp < 90, "Kraken's Grasp drops about a quarter of the time: " + grasp + "/200");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theFirstLureNeedsNoKrakenDrops(GameTestHelper helper) {
        boolean fromSeaLoot = helper.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream()
                .anyMatch(r -> r.value().getResultItem(helper.getLevel().registryAccess()).is(LegendsItems.ABYSSAL_LURE.get())
                        && r.value().getIngredients().stream().noneMatch(i -> i.test(new ItemStack(LegendsItems.ABYSSAL_INK.get()))
                        || i.test(new ItemStack(LegendsItems.KRAKEN_BEAK.get())) || i.test(new ItemStack(LegendsItems.KRAKEN_TENTACLE.get()))));
        helper.assertTrue(fromSeaLoot, "a lure can be crafted from vanilla sea loot alone");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void aBlastDoesNotEmptyEveryTentaclePool(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = kraken(helper, false);
        kraken.updateParts();
        float before = kraken.getHealth();
        Vec3 at = kraken.centre();
        helper.getLevel().explode(null, at.x, at.y, at.z, 4.0F, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        for (int i = 0; i < 8; i++) {
            helper.assertTrue(!kraken.isSevered(i), "tentacle " + i + " survived the blast");
        }
        helper.assertTrue(kraken.getHealth() < before, "but the body took it");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theRealTickLoopHuntsAndGrabs(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = LegendsEntities.KRAKEN.get().create(helper.getLevel());
        kraken.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(CENTRE)));
        helper.getLevel().addFreshEntity(kraken);
        Zombie victim = zombie(helper, new BlockPos(29, 10, 20));
        kraken.setTarget(victim);
        Vec3 start = kraken.position();
        for (int t = 0; t < 80; t++) {
            victim.baseTick();
            kraken.tick();
        }
        helper.assertTrue(kraken.position().distanceTo(start) > 0.5 || kraken.heldTentacles() > 0, "the hunting Kraken moves or grabs");
        helper.assertTrue(kraken.heldTentacles() >= 1 || !victim.isAlive() || victim.getHealth() < victim.getMaxHealth(), "the zombie is caught");
        helper.assertTrue(kraken.isAlive() && !kraken.isSleeping(), "and the Kraken stays awake");
        helper.succeed();
    }

    /** Needs Sable in run/mods: without it the Kraken simply has no ships to attack, and this test passes trivially. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void theKrakenTearsAtShipHulls(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sable")) {
            helper.succeed();
            return;
        }
        flood(helper);
        ShipRig.run(helper);
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aTentacleCanBeHitInTheMiddleAndLetsGoOfWhatItHolds(GameTestHelper helper) {
        flood(helper);
        Kraken kraken = kraken(helper, false);
        helper.runAfterDelay(3, () -> {
            ServerPlayer attacker = player(helper, new BlockPos(5, 3, 5));
            var middle = kraken.getParts()[1 + dev.ohnelags.iaflegends.kraken.TentacleGeometry.TENTACLES + 2];
            helper.assertTrue(((KrakenPart) middle).tentacle() == 2, "the middle part belongs to tentacle 2");
            float before = kraken.tentacleHealth(2);
            helper.assertTrue(middle.hurt(helper.getLevel().damageSources().playerAttack(attacker), 5.0F), "the middle of a tentacle can be hit");
            helper.assertTrue(kraken.tentacleHealth(2) == before - 5.0F, "and the tentacle takes the damage");
            Zombie victim = zombie(helper, new BlockPos(20, 10, 24));
            kraken.grab(2, victim, helper.getLevel().getGameTime());
            helper.assertTrue(kraken.heldBy(2) == victim.getId(), "it holds the zombie");
            middle.hurt(helper.getLevel().damageSources().playerAttack(attacker), 1.0F);
            helper.assertTrue(kraken.heldBy(2) == -1, "a blow on the tentacle that holds makes it let go");
            helper.assertTrue(!kraken.isGrabbable(victim), "and it leaves the victim alone for a while");
            helper.succeed();
        });
    }
}
