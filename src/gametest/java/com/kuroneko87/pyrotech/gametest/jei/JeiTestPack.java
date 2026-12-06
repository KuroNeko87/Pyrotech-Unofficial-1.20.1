/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import com.kuroneko87.pyrotech.Pyrotech;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Path;

/**
 * The opt-in test datapack {@value #ID} (dev only, source {@link PackSource#FEATURE}: never enabled on its own), as
 * Athenaeum's lifecycle pack. The JEI client check switches it on and off with a reload. Contents
 * ({@code src/gametest/resources/pyrotech_jei_pack}): the crude recipe {@code pyrotech:crude_drying/sponge} removed
 * (overridden with a false condition), the inherited {@code pyrotech:crude_drying_rack/crude_drying/paper} excluded by
 * the switch file, {@code pyrotech:crude_drying_rack/crude_drying/straw} replaced by an explicit recipe with that id,
 * the explicit drying recipe {@code pyrotech_jei:bone_meal} and the crude recipe {@code pyrotech_jei:crude_kelp} (inherited).
 */
@Mod.EventBusSubscriber(modid = Pyrotech.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class JeiTestPack {

  public static final String ID = Pyrotech.MOD_ID + ":jei_test_pack";

  @SubscribeEvent
  public static void onAddPackFinders(AddPackFindersEvent event) {

    if (event.getPackType() != PackType.SERVER_DATA) {
      return;
    }
    Path root = ModList.get().getModFileById(Pyrotech.MOD_ID).getFile().findResource("pyrotech_jei_pack");
    Pack pack = Pack.readMetaAndCreate(ID, Component.literal("Pyrotech JEI test pack"), false,
        id -> new PathPackResources(id, root, true), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.FEATURE);

    if (pack != null) {
      event.addRepositorySource(consumer -> consumer.accept(pack));
    }
  }

  private JeiTestPack() {
  }
}
