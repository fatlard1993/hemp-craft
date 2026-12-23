package justfatlard.hemp_craft.gametest;

import justfatlard.pandorical.gametest.LootFinds;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.Map;

/** A sniffer digs up hemp seeds now and then, and the seeds the game gives it as often as ever. */
public final class SnifferDigsSeeds implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			String wrong = world.getServer().computeOnServer(s -> wrong(s.overworld(), world.getConnection().getServerPlayer().blockPosition()));
			if (!wrong.isEmpty()) throw new AssertionError(wrong);
		}
		System.out.println("[hemp-craft test] PASSED SnifferDigsSeeds");
	}

	private static String wrong(ServerLevel level, BlockPos at) {
		return LootFinds.wrong(level, at, BuiltInLootTables.SNIFFER_DIGGING, Map.of(
			"1 hemp-craft-justfatlard:indica_seeds", 0.032,
			"1 hemp-craft-justfatlard:sativa_seeds", 0.032,
			"1 hemp-craft-justfatlard:hybrid_seeds", 0.016), 20_000);
	}
}
