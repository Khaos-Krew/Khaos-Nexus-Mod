package com.khaoskrew.khaosnexus.compat.ftb;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.khaoskrew.khaosnexus.KhaosNexus;

import net.neoforged.fml.loading.FMLPaths;

/** Copies the bundled Hunter's Path chapter into FTB Quests' config folder when the file is missing. */
public final class HunterPathQuests {
    private HunterPathQuests() {}

    public static void install() {
        Path chapters = FMLPaths.CONFIGDIR.get().resolve("ftbquests").resolve("quests").resolve("chapters");
        Path dest = chapters.resolve("hunters_path.snbt");
        if (Files.exists(dest)) {
            try {
                String existing = Files.readString(dest);
                if (existing.contains("hunters_path/spend_skill") && existing.contains("hunters_path/visit_guild_desk")
                        && existing.contains("khaosnexus:hunter_xp")) {
                    return;
                }
            } catch (IOException ignored) {
                return;
            }
        }
        try (InputStream in = HunterPathQuests.class.getResourceAsStream("/data/khaosnexus/ftbquests/chapters/hunters_path.snbt")) {
            if (in == null) {
                KhaosNexus.LOGGER.warn("Hunter's Path FTB chapter is missing from the jar");
                return;
            }
            Files.createDirectories(chapters);
            Files.copy(in, dest);
            KhaosNexus.LOGGER.info("Installed Hunter's Path FTB Quests chapter");
        } catch (IOException e) {
            KhaosNexus.LOGGER.warn("Could not install Hunter's Path chapter: {}", e.toString());
        }
    }
}
