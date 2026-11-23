package dev.ohnelags.iaflegends;

import dev.ohnelags.iaflegends.config.LegendsClientConfig;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsArmor;
import dev.ohnelags.iaflegends.registry.LegendsBlockEntities;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsCreativeTab;
import dev.ohnelags.iaflegends.registry.LegendsLootModifiers;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import net.neoforged.neoforge.common.NeoForge;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ice and Fire: Legends: adds the long-announced "upcoming" content of Ice and Fire to Ice and Fire Community Edition.
 */
@Mod(IafLegends.MOD_ID)
public final class IafLegends {
    public static final String MOD_ID = "iaf_legends";
    public static final Logger LOGGER = LoggerFactory.getLogger("IaF Legends");

    public IafLegends(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, LegendsConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, LegendsClientConfig.SPEC);
        LegendsBlocks.REGISTRY.register(modBus);
        LegendsBlockEntities.REGISTRY.register(modBus);
        LegendsLootModifiers.REGISTRY.register(modBus);
        LegendsEntities.REGISTRY.register(modBus);
        LegendsItems.REGISTRY.register(modBus);
        LegendsArmor.MATERIALS.register(modBus);
        LegendsEffects.EFFECTS.register(modBus);
        LegendsEffects.POTIONS.register(modBus);
        LegendsCreativeTab.REGISTRY.register(modBus);
        modBus.addListener(LegendsEntities::registerAttributes);
        modBus.addListener(LegendsEntities::modifyAttributes);
        modBus.addListener(LegendsEntities::registerSpawnPlacements);
        NeoForge.EVENT_BUS.addListener(LegendsEffects::registerBrewing);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
