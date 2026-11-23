package dev.ohnelags.iaflegends.gametest;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsBannerPatterns;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.unicorn.entity.Unicorn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** M1: the Unicorn and everything around it (not shipped). */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class UnicornGameTests {
    private UnicornGameTests() {
    }

    private static Unicorn spawnUnicorn(GameTestHelper helper, BlockPos rel) {
        ServerLevel level = helper.getLevel();
        Unicorn unicorn = LegendsEntities.UNICORN.get().create(level);
        BlockPos pos = helper.absolutePos(rel);
        unicorn.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        unicorn.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null);
        level.addFreshEntity(unicorn);
        return unicorn;
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void spawnsWithManeColorsAndRidesBareback(GameTestHelper helper) {
        Set<Unicorn.ManeColor> seen = EnumSet.noneOf(Unicorn.ManeColor.class);
        for (int i = 0; i < 40; i++) {
            Unicorn u = spawnUnicorn(helper, new BlockPos(5 + i % 8, 2, 5 + i / 8));
            seen.add(u.getManeColor());
            if (i > 0) {
                u.discard();
            }
        }
        helper.assertTrue(seen.size() == 3, "expected all three mane colours, saw " + seen);

        Unicorn unicorn = spawnUnicorn(helper, new BlockPos(20, 2, 20));
        helper.assertTrue(unicorn.getMaxHealth() == 30.0F, "unicorn health " + unicorn.getMaxHealth());
        helper.assertTrue(!unicorn.isSaddleable(), "unicorns take no saddle");
        helper.assertTrue(!unicorn.isSaddled(), "a wild unicorn cannot be steered");
        unicorn.setTamed(true);
        helper.assertTrue(unicorn.isSaddled(), "a tamed unicorn is ridden bareback");

        // mane colour survives saving
        unicorn.setManeColor(Unicorn.ManeColor.YELLOW);
        Unicorn copy = LegendsEntities.UNICORN.get().create(helper.getLevel());
        copy.load(unicorn.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        helper.assertTrue(copy.getManeColor() == Unicorn.ManeColor.YELLOW, "mane colour not saved");

        helper.runAfterDelay(60, () -> {
            helper.assertTrue(unicorn.isAlive(), "unicorn died while ticking its AI");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void foalInheritsAParentsManeColor(GameTestHelper helper) {
        Unicorn a = spawnUnicorn(helper, new BlockPos(10, 2, 10));
        Unicorn b = spawnUnicorn(helper, new BlockPos(12, 2, 10));
        a.setManeColor(Unicorn.ManeColor.PINK);
        b.setManeColor(Unicorn.ManeColor.GREY);
        for (int i = 0; i < 20; i++) {
            Unicorn foal = (Unicorn) a.getBreedOffspring(helper.getLevel(), b);
            helper.assertTrue(foal != null, "no foal");
            helper.assertTrue(foal.getManeColor() != Unicorn.ManeColor.YELLOW, "foal colour not from a parent");
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void healsOwnersPetsOrWildAnimalsButNeverMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID owner = UUID.randomUUID();

        Unicorn tamed = spawnUnicorn(helper, new BlockPos(8, 2, 8));
        tamed.setTamed(true);
        tamed.setOwnerUUID(owner);
        Wolf pet = helper.spawn(EntityType.WOLF, new BlockPos(9, 2, 8));
        pet.setTame(true, false);
        pet.setOwnerUUID(owner);
        Wolf stranger = helper.spawn(EntityType.WOLF, new BlockPos(7, 2, 8));
        stranger.setTame(true, false);
        stranger.setOwnerUUID(UUID.randomUUID());
        pet.setHealth(5.0F);
        stranger.setHealth(5.0F);
        tamed.healNearby(level);
        helper.assertTrue(pet.getHealth() > 5.0F, "owner's pet was not healed");
        helper.assertTrue(stranger.getHealth() == 5.0F, "a stranger's pet was healed");

        Unicorn wild = spawnUnicorn(helper, new BlockPos(30, 2, 30));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(31, 2, 30));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(29, 2, 30));
        cow.setHealth(3.0F);
        zombie.setHealth(3.0F);
        wild.healNearby(level);
        helper.assertTrue(cow.getHealth() > 3.0F, "wild unicorn did not heal the cow");
        helper.assertTrue(zombie.getHealth() == 3.0F, "unicorn healed a monster");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void adultKilledByPlayerDropsHornFoalDoesNot(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        Unicorn adult = spawnUnicorn(helper, new BlockPos(10, 2, 10));
        Unicorn foal = spawnUnicorn(helper, new BlockPos(30, 2, 30));
        foal.setAge(-24000);
        adult.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        foal.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(hornsNear(helper, adult.position()) == 1, "adult must drop exactly one horn");
            helper.assertTrue(hornsNear(helper, foal.position()) == 0, "foal must not drop a horn");
            helper.succeed();
        });
    }

    private static int hornsNear(GameTestHelper helper, net.minecraft.world.phys.Vec3 pos) {
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos, pos).inflate(3));
        return items.stream().filter(i -> i.getItem().is(LegendsItems.UNICORN_HORN.get())).mapToInt(i -> i.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void purityBrewsFromHornAndCleansesOnlyHarmfulEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack horn = LegendsItems.UNICORN_HORN.get().getDefaultInstance();
        helper.assertTrue(level.potionBrewing().hasMix(awkward, horn), "no brewing recipe awkward + horn");
        ItemStack brewed = level.potionBrewing().mix(horn, awkward);
        PotionContents contents = brewed.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        helper.assertTrue(contents != null && contents.is(LegendsEffects.PURITY_POTION), "brewed " + brewed);

        Cow cow = helper.spawn(EntityType.COW, new BlockPos(5, 2, 5));
        cow.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        cow.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
        cow.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600));
        LegendsEffects.PURITY.get().applyInstantenousEffect(null, null, cow, 0, 1.0);
        helper.assertTrue(!cow.hasEffect(MobEffects.POISON) && !cow.hasEffect(MobEffects.WEAKNESS), "harmful effects remain");
        helper.assertTrue(cow.hasEffect(MobEffects.MOVEMENT_SPEED), "beneficial effect was removed");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void unicornBannerPatternAndSpawnsAreRegistered(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        Registry<BannerPattern> patterns = access.registryOrThrow(Registries.BANNER_PATTERN);
        var unicorn = patterns.getHolder(LegendsBannerPatterns.UNICORN);
        helper.assertTrue(unicorn.isPresent(), "banner pattern iaf_legends:unicorn missing");
        helper.assertTrue(unicorn.get().value().assetId().toString().equals("iceandfire:unicorn"), "wrong asset " + unicorn.get().value().assetId());
        helper.assertTrue(unicorn.get().is(LegendsBannerPatterns.UNICORN_PATTERN_ITEM), "pattern not in its item tag");
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager().byKey(IafLegends.id("unicorn_banner_pattern")).isPresent(),
                "banner pattern recipe missing");
        helper.assertTrue(access.registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, IafLegends.id("unicorn_spawns"))), "spawn biome modifier missing");
        helper.succeed();
    }
}
