package justfatlard.hemp_craft.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import justfatlard.hemp_craft.Hempcrete;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

/**
 * Hempcrete, hemp cast in clay, sounds as mud bricks do, undyed and in every dye, both to the
 * player at it (from the client's stand-in) and to everyone else (from the real block). It used to
 * sound of wool.
 */
public final class HempcreteSoundsOfClay implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;

		List<String> wrong = new ArrayList<>();
		List<Block> walls = Stream.concat(Stream.of(Hempcrete.PLAIN), Hempcrete.DYED.stream()).toList();
		for (Block wall : walls) {
			String id = BuiltInRegistries.BLOCK.getKey(wall).toString();
			var sound = wall.defaultBlockState().getSounds();
			if (sound.orElse(null) != BlockSoundSets.MUD_BRICKS) wrong.add(id + " sounds " + sound);
			var registered = PandoricalApi.contentRegistry().getBlocks().get(id);
			if (registered == null) {
				wrong.add(id + " is not registered with Pandorical");
				continue;
			}
			Block base = BuiltInRegistries.BLOCK.getValue(Identifier.parse(registered.registration().getBaseBlockId()));
			if (!base.defaultBlockState().getSounds().equals(sound)) wrong.add(id + " stands in as " + base + ", which sounds unlike it");
		}
		if (walls.size() != 17) wrong.add(walls.size() + " hempcrete walls, not one undyed and sixteen dyed");
		if (!wrong.isEmpty()) throw new AssertionError("hempcrete does not sound of clay: " + wrong);
	}
}
