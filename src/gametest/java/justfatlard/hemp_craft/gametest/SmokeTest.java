package justfatlard.hemp_craft.gametest;

import java.util.List;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.resources.Identifier;

/**
 * This mod loads, its mixins bind, and a world comes up with it installed.
 *
 * <p>The showcase used to be the only test here, and so the only thing that ever brought a world up
 * with this mod in it. It builds its scene only for a pictures run now, so this is what an
 * ordinary run reaches a world with. Anything worth watching this mod do with a player in hand
 * belongs in the body of {@link Smoke#run}.
 */
public final class SmokeTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "hemp-craft-justfatlard", session -> {
			// At the full level: drawing on a joint is composed on the client from an ember's crackle and air.
			composed(context, "draw", 2, "a joint's draw");
		});
	}

	/** A composed sound has to load, keep its pattern, and name only sounds the game has. */
	private static void composed(ClientGameTestContext context, String name, int steps, String what) {
		// Pandorical's client classes are not on this test's compile path, so it is asked by name.
		var id = Identifier.fromNamespaceAndPath("hemp-craft-justfatlard", name);
		Object composed = context.computeOnClient(client -> call(strands(), null, "composed", id));
		if (composed == null) throw new AssertionError(what + " was not loaded as a composed sound");
		List<?> pattern = (List<?>) call(composed.getClass(), composed, "pattern");
		if (pattern.size() != steps) throw new AssertionError(what + " lost its pattern: " + pattern);
		for (Object named : (List<?>) call(composed.getClass(), composed, "sounds")) {
			if (context.computeOnClient(client -> client.getSoundManager().getSoundEvent((Identifier) named)) == null) {
				throw new AssertionError(what + " names " + named + ", which the game has no sound for");
			}
		}
	}

	private static Class<?> strands() {
		try {
			return Class.forName("justfatlard.pandorical.client.ambience.Strands");
		} catch (ClassNotFoundException e) {
			throw new AssertionError("Pandorical has no Strands to ask for composed sounds", e);
		}
	}

	private static Object call(Class<?> type, Object on, String method, Object... args) {
		try {
			for (var each : type.getMethods()) {
				if (each.getName().equals(method) && each.getParameterCount() == args.length) return each.invoke(on, args);
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not ask Pandorical's " + type.getSimpleName() + "." + method, e);
		}
		throw new AssertionError("Pandorical's " + type.getSimpleName() + " has no " + method);
	}
}
