import com.kuroneko87.athenaeum.api.module.ModuleManager;
import com.kuroneko87.pyrotech.PyrotechModules;
import net.minecraftforge.common.ForgeConfigSpec;

/** Cloud-side smoke check: Pyrotech's module set resolves through Athenaeum. See tools/harness/README.md. */
public class PyrotechModulesHarness {
  static int pass, fail;
  static void check(String n, boolean ok) { if (ok) { pass++; System.out.println("ok   " + n); } else { fail++; System.out.println("FAIL " + n); } }
  public static void main(String[] args) {
    PyrotechModules.MANAGER.defineConfig(new ForgeConfigSpec.Builder());
    check("12 modules", PyrotechModules.MANAGER.modules().size() == 12);
    check("all enabled by default", PyrotechModules.MANAGER.modules().stream().allMatch(x -> PyrotechModules.isEnabled(x.id())));
    check("static lookup through Athenaeum", ModuleManager.isEnabled("pyrotech", "tech.bloomery"));
    check("config keys", PyrotechModules.MANAGER.modules().stream().map(x -> ModuleManager.configKey(x.id())).toList()
        .equals(java.util.List.of("bucket","hunting","ignition","storage","tech_basic","tech_bloomery","tech_machine","tech_refractory","tool","world_gen","drops","plugin_patchouli")));
    System.out.println("PASS " + pass + " FAIL " + fail);
    System.exit(fail == 0 ? 0 : 1);
  }
}
