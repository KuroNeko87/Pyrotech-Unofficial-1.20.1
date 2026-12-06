/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
package com.kuroneko87.pyrotech.gametest.jei;

import java.util.List;

/**
 * JEI as the client check sees it, without JEI types in the signature: {@link JeiClientDriver} is loaded in every dev
 * client (event subscriber), with or without JEI; only {@link JeiProbe} touches the JEI API, and only JEI creates it.
 */
public interface JeiCheck {

  /** @return problems; empty when JEI shows exactly {@code expected} */
  List<String> check(JeiExpected expected);

  /** Opens JEI's recipe screen on one category ({@code true}: crude rack). */
  void show(boolean crude);

  /** @return every displayed recipe (id, output, inputs, duration label), for the reload round trip */
  String fingerprint();
}
