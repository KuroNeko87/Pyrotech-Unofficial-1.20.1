/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.client;

import com.kuroneko87.athenaeum.api.client.render.InteractableRenderer;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.registry.PyrotechRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only registrations. Devices with click zones use Athenaeum's generic renderer (1.12 {@code TESRInteractable}):
 * one line per block entity type.
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PyrotechClientSetup {

  @SubscribeEvent
  public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {

    InteractableRenderer.register(event, PyrotechRegistry.CRUDE_DRYING_RACK_BLOCK_ENTITY.get());
    InteractableRenderer.register(event, PyrotechRegistry.DRYING_RACK_BLOCK_ENTITY.get());
  }

  private PyrotechClientSetup() {
  }
}
