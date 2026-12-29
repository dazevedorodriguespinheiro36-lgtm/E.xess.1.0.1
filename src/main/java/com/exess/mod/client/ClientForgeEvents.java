package com.exess.mod.client;

import com.exess.mod.ExessMod;
import com.exess.mod.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cor do ceu/nevoa e tela vermelha enquanto o efeito Pesadelo esta ativo. */
@Mod.EventBusSubscriber(modid = ExessMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {

    private static MobEffectInstance nightmare() {
        Player p = Minecraft.getInstance().player;
        return p == null ? null : p.getEffect(ModEffects.NIGHTMARE.get());
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        MobEffectInstance fx = nightmare();
        if (fx == null) {
            return;
        }
        if (fx.getAmplifier() >= 1) {
            event.setRed(0.22F);
            event.setGreen(0.0F);
            event.setBlue(0.0F);
        } else {
            event.setRed(0.12F);
            event.setGreen(0.02F);
            event.setBlue(0.14F);
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiEvent.Post event) {
        MobEffectInstance fx = nightmare();
        if (fx == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        g.fill(0, 0, w, h, fx.getAmplifier() >= 1 ? 0xB8300000 : 0x2A150020);
    }
}
