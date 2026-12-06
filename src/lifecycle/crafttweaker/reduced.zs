// Pyrotech scripting fixture, phase "reduced": everything from "full" is gone after /reload; only this line applies.
import mods.pyrotech.DryingRack;

// 1.12: removes every drying rack recipe, the inherited ones included
DryingRack.removeAllRecipes();
