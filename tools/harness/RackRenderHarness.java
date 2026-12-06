/*
 * Pyrotech (Unofficial Port) - Minecraft 1.20.1 Forge port of codetaylor's Pyrotech (Apache-2.0).
 * Modified from the original by KuroNeko87. See NOTICE.
 */
import com.kuroneko87.athenaeum.api.interaction.ZoneSpace;
import com.kuroneko87.athenaeum.api.render.ProgressParticles;
import com.kuroneko87.athenaeum.api.render.Transform;
import com.kuroneko87.pyrotech.content.tech.basic.blockentity.CrudeDryingRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Cloud checks (A4.4) of the crude drying rack's display and particles against 1.12 {@code TileDryingRackCrude}:
 * the item transform, where the item lands for each facing (through the same rotation the renderer uses), and the
 * particle point and spread per facing, with the EAST correction of D-31. Plain JVM.
 */
public class RackRenderHarness {
  static int pass, fail;
  static void check(String n, boolean ok) { if (ok) { pass++; System.out.println("ok   " + n); } else { fail++; System.out.println("FAIL " + n); } }
  static boolean eq(Vec3 a, double x, double y, double z) { return Math.abs(a.x - x) < 1e-9 && Math.abs(a.y - y) < 1e-9 && Math.abs(a.z - z) < 1e-9; }

  public static void main(String[] args) {
    Transform t = CrudeDryingRackBlockEntity.DISPLAY;
    check("transform: translate (0.5, 0.5, 0.15) as 1.12", t.translationX() == 0.5f && t.translationY() == 0.5f && Math.abs(t.translationZ() - 0.15f) < 1e-7);
    check("transform: uniform scale 0.75 as 1.12", t.scaleX() == 0.75f && t.scaleY() == 0.75f && t.scaleZ() == 0.75f);
    check("transform: no rotation (1.12 identity quaternion)", !t.hasRotation());

    // where the item centre lands, per facing: the renderer rotates by ZoneSpace.renderYawDegrees, equal to ZoneSpace.toLocal (RenderHarness)
    Vec3 centre = new Vec3(t.translationX(), t.translationY(), t.translationZ());
    double z = t.translationZ();
    check("item NORTH at (0.5, 0.5, 0.15)", eq(ZoneSpace.toLocal(centre, Direction.NORTH), 0.5, 0.5, z));
    check("item SOUTH at (0.5, 0.5, 0.85)", eq(ZoneSpace.toLocal(centre, Direction.SOUTH), 0.5, 0.5, 1 - z));
    check("item EAST at (0.85, 0.5, 0.5)", eq(ZoneSpace.toLocal(centre, Direction.EAST), 1 - z, 0.5, 0.5));
    check("item WEST at (0.15, 0.5, 0.5)", eq(ZoneSpace.toLocal(centre, Direction.WEST), z, 0.5, 0.5));
    AABB rackZone = new AABB(0, 11 / 16.0, 0, 1, 1, 5 / 16.0);
    check("item centre lies in the rack's click zone (z 0..5/16), so item and outline agree", centre.z > rackZone.minZ && centre.z < rackZone.maxZ);

    // particles, 1.12 TileDryingRackCrude#displayProgressParticles
    BlockPos o = BlockPos.ZERO;
    Vec3 p = CrudeDryingRackBlockEntity.PARTICLE_POINT, r = CrudeDryingRackBlockEntity.PARTICLE_RANGE;
    check("particles NORTH (0.5, 0.4, 0.25) as 1.12", eq(ProgressParticles.worldPoint(o, Direction.NORTH, p), 0.5, 0.4, 0.125 + 0.125));
    check("particles SOUTH (0.5, 0.4, 0.75) as 1.12", eq(ProgressParticles.worldPoint(o, Direction.SOUTH, p), 0.5, 0.4, 0.875 - 0.125));
    check("particles WEST (0.25, 0.4, 0.5) as 1.12", eq(ProgressParticles.worldPoint(o, Direction.WEST, p), 0.125 + 0.125, 0.4, 0.5));
    Vec3 east = ProgressParticles.worldPoint(o, Direction.EAST, p);
    check("particles EAST (0.75, 0.4, 0.5): D-31 (1.12 had 0.825 - 0.125 = 0.70)", eq(east, 0.75, 0.4, 0.5));
    check("particle spread NORTH/SOUTH (0.125, 0.125, 0.0625) as 1.12", eq(ProgressParticles.worldRange(Direction.NORTH, r), 0.125, 0.125, 0.0625)
        && eq(ProgressParticles.worldRange(Direction.SOUTH, r), 0.125, 0.125, 0.0625));
    check("particle spread EAST/WEST (0.0625, 0.125, 0.125) as 1.12", eq(ProgressParticles.worldRange(Direction.EAST, r), 0.0625, 0.125, 0.125)
        && eq(ProgressParticles.worldRange(Direction.WEST, r), 0.0625, 0.125, 0.125));
    check("particle interval 40 ticks as 1.12", CrudeDryingRackBlockEntity.PARTICLE_INTERVAL_TICKS == 40);

    System.out.println("RackRenderHarness PASS " + pass + " FAIL " + fail);
    if (fail > 0) System.exit(1);
  }
}
