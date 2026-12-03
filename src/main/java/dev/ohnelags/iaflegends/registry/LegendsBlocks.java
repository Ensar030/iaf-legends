package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;
import dev.ohnelags.iaflegends.dread.block.DreadAltarBlock;
import dev.ohnelags.iaflegends.dread.block.FrostPillarBlock;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalBlock;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalKeystoneBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsBlocks {
    public static final DeferredRegister.Blocks REGISTRY = DeferredRegister.createBlocks(IafLegends.MOD_ID);

    /** Blocks a Dread Portal frame may be built from. */
    public static final TagKey<Block> DREAD_PORTAL_FRAME = TagKey.create(Registries.BLOCK, IafLegends.id("dread_portal_frame"));

    public static final DeferredBlock<DreadPortalKeystoneBlock> DREAD_PORTAL_KEYSTONE = REGISTRY.register("dread_portal_keystone",
            () -> new DreadPortalKeystoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.STONE)
                    .pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 2 + state.getValue(DreadPortalKeystoneBlock.SHARDS))));

    public static final DeferredBlock<DreadPortalBlock> DREAD_PORTAL = REGISTRY.register("dread_portal",
            () -> new DreadPortalBlock(BlockBehaviour.Properties.of()
                    .noCollission()
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 11)
                    .pushReaction(PushReaction.BLOCK)
                    .noLootTable()));

    public static final DeferredBlock<DreadAltarBlock> DREAD_ALTAR = REGISTRY.register("dread_altar",
            () -> new DreadAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(30.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .lightLevel(state -> 7)));

    /** Temporary ice of the staff's pillar; crumbles by itself. */
    public static final DeferredBlock<FrostPillarBlock> FROST_PILLAR = REGISTRY.register("frost_pillar",
            () -> new FrostPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.5F)
                    .friction(0.98F)
                    .sound(SoundType.GLASS)
                    .noLootTable()
                    .lightLevel(state -> 3)));

    /** A pale flower of the dark forests. Brewed, it wards off the werewolf curse. */
    public static final DeferredBlock<FlowerBlock> WOLFSBANE = REGISTRY.register("wolfsbane",
            () -> new FlowerBlock(MobEffects.NIGHT_VISION, 6.0F, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));

    /** The egg of the Aeon Dragon. Hatches when lightning strikes close by. */
    public static final DeferredBlock<AeonEggBlock> AEON_EGG = REGISTRY.register("aeon_egg",
            () -> new AeonEggBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 9.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 4)
                    .noOcclusion()));

    /** The altar of the Ifrit's sanctum. A Primordial Ember laid on it calls the Ifrit. */
    public static final DeferredBlock<dev.ohnelags.iaflegends.ifrit.block.IfritAltarBlock> IFRIT_ALTAR = REGISTRY.register("ifrit_altar",
            () -> new dev.ohnelags.iaflegends.ifrit.block.IfritAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(50.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(state -> 10)));

    /** Garlic, grown wild in meadows and forests. A vampire will not hunt anyone who carries it. */
    public static final DeferredBlock<FlowerBlock> GARLIC = REGISTRY.register("garlic",
            () -> new FlowerBlock(MobEffects.WEAKNESS, 6.0F, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));

    private LegendsBlocks() {
    }
}
