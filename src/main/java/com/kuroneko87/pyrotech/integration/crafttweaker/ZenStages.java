/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.integration.crafttweaker;

import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.kuroneko87.athenaeum.integration.crafttweaker.ZenStageRequirement;
import org.openzen.zencode.java.ZenCodeType;

/**
 * {@code mods.pyrotech.Stages}: the 1.12 builder names ({@code and}, {@code or}, {@code not}), returning Athenaeum's
 * {@code mods.athenaeum.StageRequirement} (D-A43). Arrays hold either stage names or requirements (wrap names with {@code mods.athenaeum.StageRequirement.stage} to mix).
 */
@ZenRegister
@ZenCodeType.Name("mods.pyrotech.Stages")
public final class ZenStages {

  @ZenCodeType.Method
  public static ZenStageRequirement and(ZenStageRequirement[] stages) {

    return ZenStageRequirement.all(stages);
  }

  @ZenCodeType.Method
  public static ZenStageRequirement and(String[] stages) {

    return ZenStageRequirement.all(stages);
  }

  @ZenCodeType.Method
  public static ZenStageRequirement or(ZenStageRequirement[] stages) {

    return ZenStageRequirement.any(stages);
  }

  @ZenCodeType.Method
  public static ZenStageRequirement or(String[] stages) {

    return ZenStageRequirement.any(stages);
  }

  @ZenCodeType.Method
  public static ZenStageRequirement not(String stage) {

    return ZenStageRequirement.not(stage);
  }

  @ZenCodeType.Method
  public static ZenStageRequirement not(ZenStageRequirement stages) {

    return ZenStageRequirement.not(stages);
  }

  private ZenStages() {
  }
}
