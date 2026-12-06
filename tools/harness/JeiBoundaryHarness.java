import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Cloud-side check that JEI stays optional (A5.5, D-40): in the compiled Pyrotech main classes, only the JEI plugin and
 * the category refer to the JEI API ("mezz/jei" in the constant pool), the JEI-free view does not, and no class outside
 * integration/jei refers to those two. JEI loads them through its own @JeiPlugin scan only, so without JEI nothing ever
 * loads a JEI type. With the compiled gametest classes as a second argument, also checks that the dev JEI client check
 * keeps JEI types in JeiProbe and its test plugin only (JeiClientDriver is loaded by every dev client, with or without JEI).
 * Usage: java JeiBoundaryHarness.java <main classes dir> [<gametest classes dir>]. See tools/harness/README.md.
 */
public class JeiBoundaryHarness {
  static int pass, fail;
  static void check(String n, boolean ok) { if (ok) { pass++; System.out.println("ok   " + n); } else { fail++; System.out.println("FAIL " + n); } }

  public static void main(String[] args) throws IOException {
    Path root = Path.of(args[0]);
    String pkg = "com/kuroneko87/pyrotech/integration/jei/";
    Set<String> jeiUsers = new TreeSet<>();
    Set<String> outsideUsersOfJeiClasses = new TreeSet<>();
    int classes = 0;
    try (Stream<Path> walk = Files.walk(root)) {
      for (Path p : walk.filter(f -> f.toString().endsWith(".class")).toList()) {
        classes++;
        String name = root.relativize(p).toString().replace('\\', '/');
        String text = new String(Files.readAllBytes(p), StandardCharsets.ISO_8859_1);
        if (text.contains("mezz/jei")) jeiUsers.add(name);
        if (!name.startsWith(pkg) && (text.contains(pkg + "PyrotechJeiPlugin") || text.contains(pkg + "DryingRackCategory"))) outsideUsersOfJeiClasses.add(name);
      }
    }
    Set<String> allowed = Set.of(pkg + "PyrotechJeiPlugin.class", pkg + "DryingRackCategory.class");
    check("scanned " + classes + " classes", classes > 30);
    check("only the plugin and the category refer to JEI: " + jeiUsers, allowed.containsAll(jeiUsers) && jeiUsers.containsAll(allowed));
    check("the JEI-free view has no JEI reference", !jeiUsers.contains(pkg + "DryingRackJeiView.class"));
    check("nothing outside integration/jei refers to the plugin or the category: " + outsideUsersOfJeiClasses, outsideUsersOfJeiClasses.isEmpty());
    if (args.length > 1) {
      Path gt = Path.of(args[1]);
      Set<String> gtUsers = new TreeSet<>();
      try (Stream<Path> walk = Files.walk(gt)) {
        for (Path p : walk.filter(f -> f.toString().endsWith(".class")).toList()) {
          String name = gt.relativize(p).toString().replace('\\', '/');
          if (new String(Files.readAllBytes(p), StandardCharsets.ISO_8859_1).contains("mezz/jei")) gtUsers.add(name.substring(name.lastIndexOf('/') + 1));
        }
      }
      Set<String> gtAllowed = Set.of("JeiProbe.class", "JeiProbe$Collector.class", "PyrotechTestJeiPlugin.class");
      check("gametest: only JeiProbe and the test plugin refer to JEI: " + gtUsers, gtAllowed.containsAll(gtUsers) && gtUsers.contains("JeiProbe.class"));
    }
    System.out.println("PASS " + pass + " FAIL " + fail);
    System.exit(fail == 0 ? 0 : 1);
  }
}
