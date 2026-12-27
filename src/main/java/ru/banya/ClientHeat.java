package ru.banya;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = Banya.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientHeat {
    private static int temperature;
    private static boolean danger;
    private static long visibleUntil;

    static void update(int newTemperature, boolean newDanger) {
        temperature = newTemperature;
        danger = newDanger;
        visibleUntil = System.currentTimeMillis() + 1500L;
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? DyedItemColor.getOrDefault(stack, -1) : -1,
                Banya.HAT.get());
    }

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiLayersEvent event) {
        event.registerBelowAll(Banya.id("heat"), ClientHeat::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (System.currentTimeMillis() > visibleUntil) {
            return;
        }
        int width = graphics.guiWidth();
        int alpha = (int) (Mth.clamp((temperature - 30) / 90.0F, 0.0F, 1.0F) * 150.0F);
        graphics.fill(0, 0, width, graphics.guiHeight(), alpha << 24 | 0xC00000);

        Font font = Minecraft.getInstance().font;
        int color = danger ? 0xFF5555 : (temperature >= 70 ? 0xFFAA00 : 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("hud.banya.temperature", temperature), width / 2, 8, color);
        if (danger) {
            graphics.drawCenteredString(font, Component.translatable("hud.banya.danger"), width / 2, 20, 0xFF5555);
        }
    }
}
