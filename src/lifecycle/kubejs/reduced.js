// Pyrotech scripting fixture, phase "reduced": everything from "full" is gone after /reload; only this applies.
ServerEvents.highPriorityData(event => {
  // switch the inheritance rule off
  event.addJson('pyrotech:athenaeum/recipe_inheritance/crude_drying_rack_to_drying_rack', { enabled: false })
})
