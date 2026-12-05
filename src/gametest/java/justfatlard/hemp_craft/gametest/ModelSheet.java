package justfatlard.hemp_craft.gametest;

import justfatlard.pandorical.gametest.Pictures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CloudStatus;
import net.minecraft.core.BlockPos;

/**
 * Every piece of a plant laid out in rows and photographed, so a change to the model script can be
 * checked by eye or by diffing these frames against the ones taken before it: a stalk plant at
 * each place in the taper with young, grown and no fan leaves and in flower, and an untrimmed
 * planting at every stage, bud stage and form, for each strain.
 *
 * <p>Not for the readme. The frames stay in build/run/clientGameTest/screenshots, as
 * {@code sheet_stalks_<strain>.png} and {@code sheet_crops_<strain>.png}. The server is frozen
 * before anything is placed: each specimen is set by hand, and a plant left to tick would grow
 * itself into the shape its own record says.
 */
public final class ModelSheet implements FabricClientGameTest {

	private static final int WIDTH = 1920;
	private static final int HEIGHT = 1080;
	private static final String[] STRAINS = {"indica", "sativa", "hybrid"};
	/** Stalk specimens, a row each: leaves, buds and fill, across every place in the taper. */
	private static final int[][] STALK_ROWS = {{0, 0, 4}, {1, 0, 4}, {2, 0, 4}, {1, 2, 2}, {2, 3, 3}};
	private static final int STALK_STEP = 5;
	private static final int CROP_STEP = 3;
	/** How far apart the strains' sheets stand, so no branch of one reaches into the next. */
	private static final int SHEET_GAP = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Only pictures come of this, so without -Ppictures its world is not built at all.
		if (!Pictures.wanted()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();

			context.getInput().pressKey(options -> options.keyToggleGui);
			context.runOnClient(client -> {
				client.options.renderDistance().set(12);
				client.options.cloudStatus().set(CloudStatus.OFF);
			});
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("weather clear");
			server.runCommand("time set 1000");
			server.runCommand("gamemode spectator @a");
			server.runOnServer(s -> s.tickRateManager().setFrozen(true));

			BlockPos origin = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
			int x = origin.getX();
			int y = origin.getY();
			int z = origin.getZ();

			for (int i = 0; i < STRAINS.length; i++) {
				stalks(server, STRAINS[i], x + SHEET_GAP * i, y, z + 10);
				crops(server, STRAINS[i], x + SHEET_GAP * i, y, z + 50);
			}
			context.waitTicks(20);

			// Away and back, so every chunk these touched is sent again, as the showcase does.
			server.runCommand("tp @a %d %d %d".formatted(x + 600, y + 30, z));
			context.waitTicks(80);
			server.runCommand("tp @a %d %d %d".formatted(x, y + 10, z));
			context.waitTicks(120);

			for (int i = 0; i < STRAINS.length; i++) {
				int sx = x + SHEET_GAP * i;
				// Each sheet from the south and above, its middle in the middle of the frame.
				double stalkMidX = sx + STALK_STEP * 1.5;
				double stalkMidZ = z + 10 + STALK_STEP * 2.0;
				look(server, stalkMidX, y + 9.0, stalkMidZ - 14.0, stalkMidX, y + 0.8, stalkMidZ);
				context.waitTicks(40);
				shoot(context, "sheet_stalks_" + STRAINS[i]);

				double cropMidX = sx + CROP_STEP * 3.5;
				double cropMidZ = z + 50 + CROP_STEP * 2.0;
				look(server, cropMidX, y + 7.0, cropMidZ - 12.0, cropMidX, y + 0.6, cropMidZ);
				context.waitTicks(40);
				shoot(context, "sheet_crops_" + STRAINS[i]);
			}
		}
	}

	/**
	 * Stalk plants as single roots on farmland, which draw what any stalk block draws: across, each
	 * place in the taper from the tip to the trunk; down, the rows of STALK_ROWS. The variant moves
	 * along with the column and the row, so every one shows somewhere.
	 */
	private void stalks(TestServerContext server, String strain, int x, int y, int z) {
		for (int row = 0; row < STALK_ROWS.length; row++) {
			int[] spec = STALK_ROWS[row];
			for (int thickness = 0; thickness < 4; thickness++) {
				int px = x + STALK_STEP * thickness;
				int pz = z + STALK_STEP * row;
				server.runCommand("setblock %d %d %d minecraft:farmland[moisture=7]".formatted(px, y - 1, pz));
				server.runCommand(("setblock %d %d %d hemp-craft-justfatlard:hemp_root"
					+ "[strain=%s,thickness=%d,leaves=%d,buds=%d,fill=%d,variant=%d]")
					.formatted(px, y, pz, strain, thickness, spec[0], spec[1], spec[2], (thickness + row) % 4));
			}
		}
	}

	/**
	 * Untrimmed plantings: a row for each bud stage, across the four stages of the lower block and
	 * then a full lower block under each stage of the upper; and a last row of seedling clumps.
	 */
	private void crops(TestServerContext server, String strain, int x, int y, int z) {
		for (int buds = 0; buds < 4; buds++) {
			for (int col = 0; col < 8; col++) {
				int px = x + CROP_STEP * col;
				int pz = z + CROP_STEP * buds;
				int variant = (col + buds) % 4;
				int stage = Math.min(col, 3);
				server.runCommand("setblock %d %d %d minecraft:farmland[moisture=7]".formatted(px, y - 1, pz));
				server.runCommand(("setblock %d %d %d hemp-craft-justfatlard:hemp_crop"
					+ "[strain=%s,form=lanky,stage=%d,buds=%d,variant=%d]")
					.formatted(px, y, pz, strain, stage, buds, variant));
				if (col >= 4) {
					server.runCommand(("setblock %d %d %d hemp-craft-justfatlard:hemp_stems"
						+ "[strain=%s,stage=%d,buds=%d,variant=%d]")
						.formatted(px, y + 1, pz, strain, col - 4, buds, variant));
				}
			}
		}
		for (int stage = 0; stage < 4; stage++) {
			int px = x + CROP_STEP * stage;
			int pz = z + CROP_STEP * 4;
			server.runCommand("setblock %d %d %d minecraft:farmland[moisture=7]".formatted(px, y - 1, pz));
			server.runCommand(("setblock %d %d %d hemp-craft-justfatlard:hemp_crop"
				+ "[strain=%s,form=cluster,stage=%d,buds=0,variant=%d]")
				.formatted(px, y, pz, strain, stage, stage % 4));
		}
	}

	/** Stand the camera at one place and point it at another; the y is the feet. */
	private void look(TestServerContext server, double x, double y, double z,
			double atX, double atY, double atZ) {
		double dx = atX - x;
		double dy = atY - (y + 1.62);
		double dz = atZ - z;
		double yaw = -Math.toDegrees(Math.atan2(dx, dz));
		double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		server.runCommand("tp @a %.2f %.2f %.2f %.1f %.1f".formatted(x, y, z, yaw, pitch));
	}

	private void shoot(ClientGameTestContext context, String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name)
			.withSize(WIDTH, HEIGHT)
			.disableCounterPrefix());
	}
}
