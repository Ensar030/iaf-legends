package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * Banner patterns are data-driven (data/iaf_legends/banner_pattern/*.json).
 * The unicorn pattern uses the texture Ice and Fire CE ships but never registered (iceandfire:entity/banner/unicorn).
 */
public final class LegendsBannerPatterns {
    public static final ResourceKey<BannerPattern> UNICORN = ResourceKey.create(Registries.BANNER_PATTERN, IafLegends.id("unicorn"));
    public static final TagKey<BannerPattern> UNICORN_PATTERN_ITEM = TagKey.create(Registries.BANNER_PATTERN, IafLegends.id("pattern_item/unicorn"));

    public static final ResourceKey<BannerPattern> KRAKEN = ResourceKey.create(Registries.BANNER_PATTERN, IafLegends.id("kraken"));
    public static final TagKey<BannerPattern> KRAKEN_PATTERN_ITEM = TagKey.create(Registries.BANNER_PATTERN, IafLegends.id("pattern_item/kraken"));

    public static final ResourceKey<BannerPattern> VAMPIRE = ResourceKey.create(Registries.BANNER_PATTERN, IafLegends.id("vampire"));
    public static final TagKey<BannerPattern> VAMPIRE_PATTERN_ITEM = TagKey.create(Registries.BANNER_PATTERN, IafLegends.id("pattern_item/vampire"));

    public static final ResourceKey<BannerPattern> GOBLIN = ResourceKey.create(Registries.BANNER_PATTERN, IafLegends.id("goblin"));
    public static final TagKey<BannerPattern> GOBLIN_PATTERN_ITEM = TagKey.create(Registries.BANNER_PATTERN, IafLegends.id("pattern_item/goblin"));

    private LegendsBannerPatterns() {
    }
}
