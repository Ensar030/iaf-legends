package dev.ohnelags.iaflegends.aeon.client;

import dev.ohnelags.iaflegends.aeon.AeonNetwork;
import dev.ohnelags.iaflegends.aeon.TimeWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

/** The little screen of the End of Eternity: the time of day on a slider, and the weather on three buttons. */
public class TimeWeatherScreen extends Screen {
    private static final int WIDTH = 200;
    private TimeSlider slider;
    private int weather = TimeWeather.KEEP_WEATHER;
    private Button clear;
    private Button rain;
    private Button thunder;

    public TimeWeatherScreen() {
        super(Component.translatable("screen.iaf_legends.eternity"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - WIDTH / 2;
        int top = this.height / 2 - 40;
        long now = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getDayTime() : 0L;
        this.slider = this.addRenderableWidget(new TimeSlider(left, top, WIDTH, 20, (int) Math.floorMod(now, (long) TimeWeather.DAY)));
        int third = (WIDTH - 8) / 3;
        this.clear = this.addRenderableWidget(Button.builder(Component.translatable("screen.iaf_legends.eternity.clear"), b -> this.weather = TimeWeather.CLEAR)
                .bounds(left, top + 28, third, 20).build());
        this.rain = this.addRenderableWidget(Button.builder(Component.translatable("screen.iaf_legends.eternity.rain"), b -> this.weather = TimeWeather.RAIN)
                .bounds(left + third + 4, top + 28, third, 20).build());
        this.thunder = this.addRenderableWidget(Button.builder(Component.translatable("screen.iaf_legends.eternity.thunder"), b -> this.weather = TimeWeather.THUNDER)
                .bounds(left + 2 * (third + 4), top + 28, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.iaf_legends.eternity.apply"), b -> {
            PacketDistributor.sendToServer(new AeonNetwork.SetTimeWeather(this.slider.ticks(), this.weather));
            this.onClose();
        }).bounds(left, top + 56, WIDTH / 2 - 2, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).bounds(left + WIDTH / 2 + 2, top + 56, WIDTH / 2 - 2, 20).build());
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int top = this.height / 2 - 40;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, top - 22, 0xE8C8FF);
        Minecraft mc = this.minecraft;
        if (mc != null && mc.level != null && mc.player != null) {
            int delta = TimeWeather.timeDelta(mc.level.getDayTime(), this.slider.ticks());
            int cost = dev.ohnelags.iaflegends.aeon.Xp.pointsForLevels(TimeWeather.timeCost(delta) + (this.weather != TimeWeather.KEEP_WEATHER ? dev.ohnelags.iaflegends.config.LegendsConfig.AEON_WEATHER_COST.get() : 0));
            int have = dev.ohnelags.iaflegends.aeon.Xp.points(mc.player);
            Component info = Component.translatable("screen.iaf_legends.eternity.cost", cost, have);
            graphics.drawCenteredString(this.font, info, this.width / 2, top + 84, have >= cost || mc.player.isCreative() ? 0xA0FFA0 : 0xFF8080);
        }
    }

    /** Time of day as a slider: 0 to 24000 ticks, shown as a clock. */
    private static final class TimeSlider extends AbstractSliderButton {
        TimeSlider(int x, int y, int width, int height, int ticks) {
            super(x, y, width, height, Component.empty(), ticks / (double) TimeWeather.DAY);
            this.updateMessage();
        }

        int ticks() {
            return (int) Math.min(TimeWeather.DAY - 1, Math.round(this.value * TimeWeather.DAY));
        }

        @Override
        protected void updateMessage() {
            // 0 ticks is 6:00 in the morning
            int minutes = (int) ((this.ticks() / 1000.0 * 60 + 6 * 60) % (24 * 60));
            this.setMessage(Component.translatable("screen.iaf_legends.eternity.time", String.format("%02d:%02d", minutes / 60, minutes % 60)));
        }

        @Override
        protected void applyValue() {
        }
    }
}
