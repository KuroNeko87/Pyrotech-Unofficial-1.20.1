/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
/**
 * Optional JEI integration (A5.5, D-40): the drying rack categories. Only {@link com.kuroneko87.pyrotech.integration.jei.PyrotechJeiPlugin}
 * and {@link com.kuroneko87.pyrotech.integration.jei.DryingRackCategory} refer to the JEI API, and only JEI loads them;
 * {@link com.kuroneko87.pyrotech.integration.jei.DryingRackJeiView} is JEI-free and holds what the categories display,
 * so GameTests can check it without JEI. Pyrotech owns these categories (Athenaeum D-A44: no shared JEI base until a
 * second consumer needs one).
 */
package com.kuroneko87.pyrotech.integration.jei;
