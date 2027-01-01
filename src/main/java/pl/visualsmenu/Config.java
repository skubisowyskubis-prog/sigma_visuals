package pl.visualsmenu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean enabled = true;
    public boolean onlyPlayers = false;
    public int shape = 0;
    public float size = 1.0f;
    public float duration = 0.8f;
    public float thickness = 0.06f;
    public int effectColor = 0xFF3B6B;
    public int secondColor = 0x22D3EE;
    public int colorMode = 0; // 0 jeden, 1 tęcza, 2 gradient
    public float tilt = 18f;
    public float menuScale = 0.8f;

    public static class Cosmetic {
        public int style = 0; // 0 = brak
        public int color = 0x7C5CFF, color2 = 0x22D3EE;
        public float size = 1f, height = 0f, alpha = 0.9f;
        public boolean spin = false;
        public int who = 0; // 0 ja, 1 inni, 2 wszyscy
    }
    public Cosmetic hat = new Cosmetic(), cape = new Cosmetic(), wings = new Cosmetic(), glasses = new Cosmetic();

    public int sky = 0;
    public int skyTop = 0x0B0626, skyBottom = 0x3B1D6E;
    public float skyBright = 1f;

    public boolean lightning = true, critStars = true, particles = false, targetHud = true, selfTag = true;
    public int starColor = 0xFFD60A, particleColor = 0xC084FC;
    public float starCount = 10, starSize = 1f;

    public int menuColor = 0x101014;
    public float menuAlpha = 0.75f;
    public int accentColor = 0x7C5CFF;
    public int rounding = 12;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualsmenu.json");
    public static Config INSTANCE = load();

    private static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            System.err.println("[VisualsMenu] Błąd odczytu configu: " + e.getMessage());
        }
        return new Config();
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[VisualsMenu] Błąd zapisu configu: " + e.getMessage());
        }
    }
}
