/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech;

/**
 * GameTest-only access to package-private test hooks (gametest source set; never in the release jar).
 */
public final class GameTestAccess {

  /**
   * Forces a module on or off for the running game; {@code null} restores the configured value.
   */
  public static void overrideModule(String moduleId, Boolean enabled) {

    if (enabled == null) {
      PyrotechModules.TEST_OVERRIDES.remove(moduleId);
    } else {
      PyrotechModules.TEST_OVERRIDES.put(moduleId, enabled);
    }
  }

  private GameTestAccess() {
  }
}
