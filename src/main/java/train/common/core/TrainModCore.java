package train.common.core;

import net.minecraftforge.fml.common.Loader;
import train.common.Traincraft;
import train.common.core.plugins.PluginRailcraft;

import java.io.File;
import java.io.IOException;
import java.util.Scanner;

public class TrainModCore {
	
	/** Set in Railcraft's config by players who want plain vanilla-like rail recipes. Railcraft 12 calls the option
	 *  vanillaStyleRecipes, older ones useAltRecipes; only the old name was read, so with a fresh Railcraft 12 our
	 *  extra tracks had no recipes at all (and with an old config the game crashed on them, #53). */
	private static boolean rcVanillaRecipes = false;

	private static void readRailcraftConfig() {
		File file = new File(Traincraft.configDirectory, "railcraft/railcraft.cfg");
		if (!file.exists()) return;
		try (Scanner scanner = new Scanner(file, "UTF-8")) {
			while (scanner.hasNextLine()) {
				String line = scanner.nextLine().trim();
				if (line.equals("B:useAltRecipes=true") || line.equals("B:vanillaStyleRecipes=true")) rcVanillaRecipes = true;
			}
		} catch (IOException e) {
			Traincraft.tcLog.warn("Cannot read Railcraft's config: " + e);
		}
	}

	public static void ModsLoaded() {
		if(Loader.isModLoaded("railcraft")){
			readRailcraftConfig();
			if (!rcVanillaRecipes) {
				PluginRailcraft.init();
				Traincraft.tcLog.info("Enabled Traincraft additional tracks for Railcraft");
			} else {
				Traincraft.tcLog.info(
						"You've enabled vanilla rail recipes in Railcraft. Disable them to get Traincraft additional tracks");
			}
		}
	}

}