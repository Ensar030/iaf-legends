package dev.ohnelags.iaflegends;

import dev.ohnelags.iaflegends.config.LegendsClientConfig;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsArmor;
import dev.ohnelags.iaflegends.werewolf.LycanNetwork;
import dev.ohnelags.iaflegends.registry.LegendsAttachments;
import dev.ohnelags.iaflegends.registry.LegendsDataComponents;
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
        LegendsAttachments.REGISTRY.register(modBus);
        LegendsDataComponents.REGISTRY.register(modBus);
        LegendsBlockEntities.REGISTRY.register(modBus);
        LegendsLootModifiers.REGISTRY.register(modBus);
        LegendsEntities.REGISTRY.register(modBus);
        dev.ohnelags.iaflegends.registry.LegendsSounds.REGISTRY.register(modBus);
        LegendsItems.REGISTRY.register(modBus);
        LegendsArmor.MATERIALS.register(modBus);
        LegendsEffects.EFFECTS.register(modBus);
        LegendsEffects.POTIONS.register(modBus);
        LegendsCreativeTab.REGISTRY.register(modBus);
        modBus.addListener(LegendsEntities::registerAttributes);
        modBus.addListener(LegendsEntities::modifyAttributes);
        modBus.addListener(LegendsEntities::registerSpawnPlacements);
        modBus.addListener(LycanNetwork::register);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(dev.ohnelags.iaflegends.bestiary.LegendsBestiary::register));
        modBus.addListener(IafLegends::modifyDefaultComponents);
        NeoForge.EVENT_BUS.addListener(LegendsEffects::registerBrewing);
    }

    /** The Staff of the Dreaded Queen strikes a little farther and harder than a bare hand. */
    private static void modifyDefaultComponents(net.neoforged.neoforge.event.ModifyDefaultComponentsEvent event) {
        event.modify(com.iafenvoy.iceandfire.registry.IafItems.DREAD_QUEEN_STAFF.get(), builder -> builder.set(
                net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE,
                                new net.minecraft.world.entity.ai.attributes.AttributeModifier(id("staff_reach"), 1.5,
                                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                                net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                                new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID, 3.0,
                                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                                net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                        .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                                new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID, -2.2,
                                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                                net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                        .build()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
