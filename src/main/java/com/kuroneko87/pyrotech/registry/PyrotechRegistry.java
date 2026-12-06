/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.registry;

import com.kuroneko87.athenaeum.api.registry.RegistryBundle;
import com.kuroneko87.pyrotech.Pyrotech;
import com.kuroneko87.pyrotech.PyrotechModules;
import com.kuroneko87.pyrotech.config.PyrotechServerConfig;
import com.kuroneko87.pyrotech.content.core.item.FuelItem;
import com.kuroneko87.pyrotech.content.tech.basic.block.CrudeDryingRackBlock;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import com.kuroneko87.pyrotech.content.tech.basic.recipe.CrudeDryingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

/**
 * Every Pyrotech registry object (always registered, whatever the module toggles: D-04). Content is added device by
 * device; see docs/FEATURE_PARITY_MATRIX.md for what exists.
 */
public final class PyrotechRegistry {

  public static final RegistryBundle REG = RegistryBundle.create(Pyrotech.MOD_ID);

  // ------------------------------------------------------------------ core materials (D-02 flattened ids)

  public static final RegistryObject<Item> STRAW =
      REG.item("straw", () -> new FuelItem(new Item.Properties(), PyrotechServerConfig.STRAW_BURN_TIME_TICKS));
  public static final RegistryObject<Item> PLANT_FIBERS =
      REG.item("plant_fibers", () -> new Item(new Item.Properties()));
  public static final RegistryObject<Item> PLANT_FIBERS_DRIED =
      REG.item("plant_fibers_dried", () -> new FuelItem(new Item.Properties(), PyrotechServerConfig.DRIED_PLANT_FIBERS));
  public static final RegistryObject<Item> PULP =
      REG.item("pulp", () -> new Item(new Item.Properties()));

  // ------------------------------------------------------------------ tech.basic: crude drying rack

  public static final RegistryObject<CrudeDryingRackBlock> CRUDE_DRYING_RACK = REG.blockWithItem("crude_drying_rack",
      () -> new CrudeDryingRackBlock(BlockBehaviour.Properties.of()
          .mapColor(MapColor.WOOD)
          .instrument(NoteBlockInstrument.BASS)
          .strength(0.5f, 5.0f) // 1.12 hardness 0.5, resistance 5.0
          .sound(SoundType.WOOD)
          .ignitedByLava()
          .noOcclusion()),
      new Item.Properties());

  public static final RegistryObject<BlockEntityType<CrudeDryingRackBlockEntity>> CRUDE_DRYING_RACK_BLOCK_ENTITY =
      REG.blockEntity("crude_drying_rack", CrudeDryingRackBlockEntity::new, CRUDE_DRYING_RACK);

  public static final RegistryObject<RecipeType<CrudeDryingRecipe>> CRUDE_DRYING =
      REG.register(Registries.RECIPE_TYPE, "crude_drying", () -> RecipeType.simple(new ResourceLocation(Pyrotech.MOD_ID, "crude_drying")));
  public static final RegistryObject<RecipeSerializer<CrudeDryingRecipe>> CRUDE_DRYING_SERIALIZER =
      REG.register(Registries.RECIPE_SERIALIZER, "crude_drying", CrudeDryingRecipe.Serializer::new);

  // ------------------------------------------------------------------ tech.basic: drying rack (A5.3, D-34)

  public static final RegistryObject<com.kuroneko87.pyrotech.content.tech.basic.block.DryingRackBlock> DRYING_RACK = REG.blockWithItem("drying_rack",
      () -> new com.kuroneko87.pyrotech.content.tech.basic.block.DryingRackBlock(BlockBehaviour.Properties.of()
          .mapColor(MapColor.WOOD)
          .instrument(NoteBlockInstrument.BASS)
          .strength(0.5f, 5.0f) // 1.12 hardness 0.5, resistance 5.0 (same block as the crude rack)
          .sound(SoundType.WOOD)
          .ignitedByLava()
          .noOcclusion()),
      new Item.Properties());

  public static final RegistryObject<BlockEntityType<com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity>> DRYING_RACK_BLOCK_ENTITY =
      REG.blockEntity("drying_rack", com.kuroneko87.pyrotech.content.tech.basic.blockentity.DryingRackBlockEntity::new, DRYING_RACK);

  public static final RegistryObject<RecipeType<com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe>> DRYING =
      REG.register(Registries.RECIPE_TYPE, "drying", () -> RecipeType.simple(new ResourceLocation(Pyrotech.MOD_ID, "drying")));
  public static final RegistryObject<RecipeSerializer<com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe>> DRYING_SERIALIZER =
      REG.register(Registries.RECIPE_SERIALIZER, "drying", com.kuroneko87.pyrotech.content.tech.basic.recipe.DryingRecipe.Serializer::new);

  // ------------------------------------------------------------------ creative tab

  public static final RegistryObject<CreativeModeTab> TAB = REG.register(Registries.CREATIVE_MODE_TAB, "main", () -> CreativeModeTab.builder()
      .title(Component.translatable("itemGroup.pyrotech"))
      .icon(() -> new ItemStack(CRUDE_DRYING_RACK.get()))
      .displayItems((parameters, output) -> {
        // core materials (the core module cannot be disabled)
        output.accept(STRAW.get());
        output.accept(PLANT_FIBERS.get());
        output.accept(PLANT_FIBERS_DRIED.get());
        output.accept(PULP.get());

        if (PyrotechModules.isEnabled(PyrotechModules.TECH_BASIC)) { // D-04: disabled modules hide their items
          output.accept(CRUDE_DRYING_RACK.get());
          output.accept(DRYING_RACK.get());
        }
      })
      .build());

  private PyrotechRegistry() {
  }

  /**
   * Forces class initialization so every {@link RegistryObject} is created before the bundle registers.
   */
  public static void init() {
  }
}
