package dev.ohnelags.iaflegends.automaton.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.automaton.entity.Automaton;
import dev.ohnelags.iaflegends.automaton.entity.AutomatonCreator;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderers of the Automatons: the two small machines and the Creator's mech. */
public final class AutomatonRenderers {
    private AutomatonRenderers() {
    }

    public static class Machine extends GeoEntityRenderer<Automaton> {
        public Machine(EntityRendererProvider.Context context) {
            super(context, new MachineModel());
            this.shadowRadius = 0.5F;
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    static final class MachineModel extends GeoModel<Automaton> {
        @Override
        public ResourceLocation getModelResource(Automaton a) {
            return IafLegends.id("geo/entity/" + a.kind().id + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Automaton a) {
            return IafLegends.id("textures/entity/automaton/" + a.kind().id + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(Automaton a) {
            return IafLegends.id("animations/entity/automaton.animation.json");
        }
    }

    public static class Creator extends GeoEntityRenderer<AutomatonCreator> {
        public Creator(EntityRendererProvider.Context context) {
            super(context, new CreatorModel());
            this.shadowRadius = 1.8F;
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    static final class CreatorModel extends GeoModel<AutomatonCreator> {
        @Override
        public ResourceLocation getModelResource(AutomatonCreator a) {
            return IafLegends.id("geo/entity/automaton_creator.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(AutomatonCreator a) {
            return IafLegends.id("textures/entity/automaton/automaton_creator.png");
        }

        @Override
        public ResourceLocation getAnimationResource(AutomatonCreator a) {
            return IafLegends.id("animations/entity/automaton_creator.animation.json");
        }
    }
}
