package com.exess.mod;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ExessMod.MODID);

    /** Nivel 0 = presenca da Rainha (ceu roxo/escuro). Nivel 1 = chuva vermelha do Gato. */
    public static final RegistryObject<MobEffect> NIGHTMARE = EFFECTS.register("nightmare", NightmareEffect::new);

    public static class NightmareEffect extends MobEffect {
        public NightmareEffect() {
            super(MobEffectCategory.NEUTRAL, 0x550000);
        }
    }
}
