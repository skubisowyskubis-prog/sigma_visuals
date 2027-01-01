package pl.visualsmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MenuScreen extends Screen {
    private static final int W = 360, H = 230;
    private static final int[] EFFECT_COLORS = {
            0xFFFFFF, 0xBFC3CC, 0x6B7280, 0x111111, 0xEF4444, 0x991B1B,
            0xFF3B6B, 0xEC4899, 0xF9A8D4, 0xD946EF, 0x7C5CFF, 0x4C1D95,
            0x3B82F6, 0x1E40AF, 0x22D3EE, 0x14B8A6, 0x34D399, 0x16A34A,
            0xA3E635, 0xFFD60A, 0xFBBF24, 0xFF8A00, 0xEA580C, 0x92400E};
    private static final int[] COLORS = {
            0xFF3B6B, 0xFF8A00, 0xFFD60A, 0x34D399, 0x22D3EE,
            0x3B82F6, 0x7C5CFF, 0xEC4899, 0xFFFFFF, 0xEF4444};
    private static final int[] MENU_COLORS = {0x000000, 0x101014, 0x2A2A30, 0x44444C, 0x0F172A, 0x1E1030};
    private static final String[] SHAPES = {"Kółko", "Trójkąt", "Kwadrat", "Gwiazda", "Paski",
            "Sześciokąt", "Przerywane", "Podwójne", "Spirala", "Komety", "Atom",
            "Łuki", "Opaska", "Celownik", "Kwadrat 2", "Czaszka", "Pierścień"};

    private static int tab = 0;

    /** Klikalny obszar; wartość to pozycja kursora 0..1 (dla suwaków). */
    private record Hit(int x, int y, int w, int h, boolean slider, Consumer<Float> action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Hit dragging;
    private boolean editSecond;
    static float uiScale = 1f;
    private int category = 0;
    private boolean binding;

    public MenuScreen() {
        super(Text.literal("Visuals Menu"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        hits.clear();
        int x = (width - W) / 2, y = (height - H) / 2;

        ctx.fill(0, 0, width, height, 0x40000000);
        uiScale = c.menuScale;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, height / 2f, 0);
        ctx.getMatrices().scale(c.menuScale, c.menuScale, 1);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0);
        rounded(ctx, x, y, W, H, c.rounding, argb(c.menuColor, c.menuAlpha));
        rounded(ctx, x + 6, y + 6, 82, H - 12, Math.max(0, c.rounding - 4), 0x30000000);
        text(ctx, "VISUALS", x + 16, y + 16, 0xFF000000 | c.accentColor);

        String[] tabs = {"Efekty", "Kosmetyki", "Niebo", "Dodatki", "Ustawienia"};
        for (int n = 0; n < tabs.length; n++) {
            int t = n;
            button(ctx, x + 12, y + 36 + n * 22, 70, 18, tabs[n], tab == n, () -> tab = t);
        }
        switch (tab) {
            case 0 -> visuals(ctx, x, y);
            case 1 -> cosmetics(ctx, x, y);
            case 2 -> sky(ctx, x, y);
            case 3 -> extras(ctx, x, y);
            default -> settings(ctx, x, y);
        }
        ctx.getMatrices().pop();
        uiScale = 1f;
    }

    private void visuals(DrawContext ctx, int x, int y) {
        Config c = Config.INSTANCE;
        int l = x + 100, r = x + 232;

        text(ctx, "Efekt celowania", l, y + 8, 0xFFFFFFFF);
        toggle(ctx, l, y + 19, "Włączone", c.enabled, () -> c.enabled = !c.enabled);
        toggle(ctx, l, y + 33, "Tylko gracze", c.onlyPlayers, () -> c.onlyPlayers = !c.onlyPlayers);

        for (int n = 0; n < SHAPES.length; n++) {
            int shape = n;
            button(ctx, l + (n % 2) * 60, y + 47 + (n / 2) * 11, 56, 10,
                    SHAPES[n], c.shape == n, () -> c.shape = shape);
        }
        slider(ctx, l, y + 148, 116, "Rozmiar", c.size, 0.7f, 2f, v -> c.size = v);
        slider(ctx, l, y + 168, 116, "Obrót", c.duration, 0.2f, 2f, v -> c.duration = v);
        slider(ctx, l, y + 188, 116, "Grubość", c.thickness, 0.02f, 0.2f, v -> c.thickness = v);
        slider(ctx, l, y + 208, 116, "Przechył", c.tilt, 0, 40, v -> c.tilt = v);

        button(ctx, r, y + 14, 34, 14, "Jeden", c.colorMode == 0, () -> c.colorMode = 0);
        button(ctx, r + 36, y + 14, 34, 14, "Tęcza", c.colorMode == 1, () -> c.colorMode = 1);
        button(ctx, r + 72, y + 14, 46, 14, "Gradient", c.colorMode == 2, () -> c.colorMode = 2);
        if (c.colorMode != 2) editSecond = false;
        if (c.colorMode == 2) {
            button(ctx, r, y + 32, 56, 14, "Kolor 1", !editSecond, () -> editSecond = false);
            button(ctx, r + 60, y + 32, 58, 14, "Kolor 2", editSecond, () -> editSecond = true);
        } else {
            text(ctx, "Kolor efektu", r, y + 35, 0xFFBBBBBB);
        }
        int current = editSecond ? c.secondColor : c.effectColor;
        swatches(ctx, r, y + 52, EFFECT_COLORS, 6, 20, current, this::setColor);
        String[] names = {"R", "G", "B"};
        for (int n = 0; n < 3; n++) {
            int shift = 16 - n * 8;
            slider(ctx, r, y + 124 + n * 22, 114, names[n], (current >> shift) & 255, 0, 255,
                    v -> setColor((current & ~(255 << shift)) | (Math.round(v) << shift)));
        }
        text(ctx, "Podgląd", r, y + 194, 0xFFBBBBBB);
        for (int n = 0; n < 57; n++) {
            ctx.fill(r + n * 2, y + 206, r + n * 2 + 2, y + 218, 0xFF000000 | HitEffects.colorAt(n / 57f));
        }
    }

    private void setColor(int color) {
        if (editSecond) Config.INSTANCE.secondColor = color;
        else Config.INSTANCE.effectColor = color;
        if (Config.INSTANCE.colorMode == 1) Config.INSTANCE.colorMode = 0;
    }

    private void settings(DrawContext ctx, int x, int y) {
        Config c = Config.INSTANCE;
        int l = x + 100;

        text(ctx, "Ustawienia menu", l, y + 16, 0xFFFFFFFF);
        text(ctx, "Kolor tła", l, y + 34, 0xFFBBBBBB);
        swatches(ctx, l, y + 48, MENU_COLORS, 6, 23, c.menuColor, col -> c.menuColor = col);
        slider(ctx, l, y + 66, 200, "Krycie tła", c.menuAlpha, 0.2f, 1f, v -> c.menuAlpha = v);
        slider(ctx, l, y + 90, 200, "Zaokrąglenie", c.rounding, 0, 20, v -> c.rounding = Math.round(v));
        text(ctx, "Rozmiar menu", l, y + 118, 0xFFBBBBBB);
        button(ctx, l + 80, y + 115, 40, 14, "Mały", c.menuScale == 0.7f, () -> c.menuScale = 0.7f);
        button(ctx, l + 124, y + 115, 44, 14, "Średni", c.menuScale == 0.8f, () -> c.menuScale = 0.8f);
        button(ctx, l + 172, y + 115, 40, 14, "Duży", c.menuScale == 1f, () -> c.menuScale = 1f);
        text(ctx, "Kolor akcentu", l, y + 140, 0xFFBBBBBB);
        swatches(ctx, l, y + 154, COLORS, 10, 23, c.accentColor, col -> c.accentColor = col);
        button(ctx, l, y + 200, 110, 18, "Przywróć domyślne", false, () -> Config.INSTANCE = new Config());
    }

    private static final String[] CATEGORIES = {"Czapki", "Peleryny", "Skrzydła", "Okulary"};
    private static final String[][] STYLES = {
            {"Brak", "Chiński", "Mikołaj", "Cylinder", "Korona", "Aureola", "Czarodziej"},
            {"Brak", "Gładka", "Gradient", "Tęcza", "Galaktyka", "Płomienie", "Błyskawica"},
            {"Brak", "Anielskie", "Demonie", "Motyle"},
            {"Brak", "Słoneczne", "Okrągłe", "Cyber"}};
    private static final String[] SKIES = {"Zwykłe", "Galaktyka", "Zorza", "Zachód", "Anime", "Krwawy księżyc", "Gwiazdy"};
    private static final int[][] SKY_COLORS = {
            {0, 0}, {0x0B0626, 0x3B1D6E}, {0x020B1A, 0x0F3D3E}, {0x2E1065, 0xFF7A59},
            {0x60A5FA, 0xFBCFE8}, {0x120204, 0x7F1D1D}, {0x01030F, 0x1E3A5F}};

    private void cosmetics(DrawContext ctx, int x, int y) {
        Config c = Config.INSTANCE;
        int l = x + 100, r = x + 232;
        Config.Cosmetic[] all = {c.hat, c.cape, c.wings, c.glasses};
        for (int n = 0; n < 4; n++) {
            int cat = n;
            button(ctx, l + n * 63, y + 8, 60, 14, CATEGORIES[n], category == n, () -> category = cat);
        }
        Config.Cosmetic k = all[category];
        String[] styles = STYLES[category];
        for (int n = 0; n < styles.length; n++) {
            int st = n;
            button(ctx, l + (n % 2) * 60, y + 30 + (n / 2) * 14, 56, 12, styles[n], k.style == n, () -> k.style = st);
        }
        String[] who = {"Ja", "Inni", "Wszyscy"};
        for (int n = 0; n < 3; n++) {
            int w = n;
            button(ctx, l + n * 39, y + 90, 37, 13, who[n], k.who == n, () -> k.who = w);
        }
        slider(ctx, l, y + 110, 116, "Rozmiar", k.size, 0.5f, 1.8f, v -> k.size = v);
        slider(ctx, l, y + 132, 116, "Wysokość", k.height, -0.3f, 0.5f, v -> k.height = v);
        slider(ctx, l, y + 154, 116, "Krycie", k.alpha, 0.2f, 1f, v -> k.alpha = v);
        toggle(ctx, l, y + 180, "Obracanie (czapki)", k.spin, () -> k.spin = !k.spin);

        button(ctx, r, y + 30, 56, 13, "Kolor 1", !editSecond, () -> editSecond = false);
        button(ctx, r + 60, y + 30, 58, 13, "Kolor 2", editSecond, () -> editSecond = true);
        swatches(ctx, r, y + 50, EFFECT_COLORS, 6, 20, editSecond ? k.color2 : k.color, col -> {
            if (editSecond) k.color2 = col;
            else k.color = col;
        });
    }

    private void sky(DrawContext ctx, int x, int y) {
        Config c = Config.INSTANCE;
        int l = x + 100, r = x + 232;
        text(ctx, "Niebo", l, y + 10, 0xFFFFFFFF);
        for (int n = 0; n < SKIES.length; n++) {
            int st = n;
            button(ctx, l, y + 26 + n * 18, 116, 15, SKIES[n], c.sky == n, () -> {
                c.sky = st;
                if (st > 0) {
                    c.skyTop = SKY_COLORS[st][0];
                    c.skyBottom = SKY_COLORS[st][1];
                }
            });
        }
        slider(ctx, l, y + 164, 116, "Jasność", c.skyBright, 0.3f, 1.5f, v -> c.skyBright = v);
        text(ctx, "Góra nieba", r, y + 30, 0xFFBBBBBB);
        swatches(ctx, r, y + 42, EFFECT_COLORS, 6, 20, c.skyTop, col -> c.skyTop = col);
        text(ctx, "Horyzont", r, y + 124, 0xFFBBBBBB);
        swatches(ctx, r, y + 136, EFFECT_COLORS, 6, 20, c.skyBottom, col -> c.skyBottom = col);
    }

    private void extras(DrawContext ctx, int x, int y) {
        Config c = Config.INSTANCE;
        int l = x + 100, r = x + 232;
        toggle(ctx, l, y + 12, "Piorun po zabiciu", c.lightning, () -> c.lightning = !c.lightning);
        toggle(ctx, l, y + 30, "Gwiazdki przy kryt.", c.critStars, () -> c.critStars = !c.critStars);
        toggle(ctx, l, y + 48, "Cząsteczki", c.particles, () -> c.particles = !c.particles);
        toggle(ctx, l, y + 66, "Panel celu", c.targetHud, () -> c.targetHud = !c.targetHud);
        toggle(ctx, l, y + 84, "Mój nick (F5)", c.selfTag, () -> c.selfTag = !c.selfTag);
        slider(ctx, l, y + 104, 116, "Ilość gwiazdek", c.starCount, 3, 30, v -> c.starCount = v);
        slider(ctx, l, y + 128, 116, "Rozmiar gwiazdek", c.starSize, 0.5f, 2f, v -> c.starSize = v);
        text(ctx, "Emotki (koło)", l, y + 158, 0xFFBBBBBB);
        String key = binding ? "Naciśnij klawisz..."
                : "Klawisz: " + VisualsMenuClient.emoteKey.getBoundKeyLocalizedText().getString();
        button(ctx, l, y + 170, 116, 16, key, binding, () -> binding = true);
        text(ctx, "Skok przerywa taniec", l, y + 192, 0xFF999999);

        text(ctx, "Kolor gwiazdek", r, y + 12, 0xFFBBBBBB);
        swatches(ctx, r, y + 24, EFFECT_COLORS, 6, 20, c.starColor, col -> c.starColor = col);
        text(ctx, "Kolor cząsteczek", r, y + 106, 0xFFBBBBBB);
        swatches(ctx, r, y + 118, EFFECT_COLORS, 6, 20, c.particleColor, col -> c.particleColor = col);
    }

    // ---------- elementy ----------

    private void button(DrawContext ctx, int x, int y, int w, int h, String label,
                        boolean active, Runnable onClick) {
        rounded(ctx, x, y, w, h, 5, active ? 0xFF000000 | Config.INSTANCE.accentColor : 0x35FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 7) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, false, v -> onClick.run()));
    }

    private void toggle(DrawContext ctx, int x, int y, String label, boolean on, Runnable onClick) {
        rounded(ctx, x, y, 22, 12, 6, on ? 0xFF000000 | Config.INSTANCE.accentColor : 0x50FFFFFF);
        rounded(ctx, on ? x + 12 : x + 2, y + 2, 8, 8, 4, 0xFFFFFFFF);
        text(ctx, label, x + 28, y + 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, 28 + textRenderer.getWidth(label), 12, false, v -> onClick.run()));
    }

    private void slider(DrawContext ctx, int x, int y, int w, String label, float value,
                        float min, float max, Consumer<Float> set) {
        String shown = max > 10 ? String.valueOf(Math.round(value)) : String.format("%.2f", value);
        text(ctx, label + ": " + shown, x, y, 0xFFBBBBBB);
        float f = Math.max(0, Math.min(1, (value - min) / (max - min)));
        rounded(ctx, x, y + 12, w, 4, 2, 0x50FFFFFF);
        rounded(ctx, x, y + 12, Math.max(4, (int) (w * f)), 4, 2, 0xFF000000 | Config.INSTANCE.accentColor);
        rounded(ctx, x + (int) ((w - 8) * f), y + 10, 8, 8, 4, 0xFFFFFFFF);
        hits.add(new Hit(x, y + 8, w, 12, true, p -> set.accept(min + (max - min) * p)));
    }

    private void swatches(DrawContext ctx, int x, int y, int[] colors, int perRow, int step,
                          int selected, Consumer<Integer> set) {
        for (int i = 0; i < colors.length; i++) {
            int col = colors[i];
            int sx = x + (i % perRow) * step, sy = y + (i / perRow) * 18;
            if (col == selected) rounded(ctx, sx - 2, sy - 2, 18, 18, 7, 0xFFFFFFFF);
            rounded(ctx, sx, sy, 14, 14, 5, 0xFF000000 | col);
            hits.add(new Hit(sx, sy, 14, 14, false, v -> set.accept(col)));
        }
    }

    private void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(textRenderer, s, x, y, color, false);
    }

    private static int argb(int rgb, float alpha) {
        return ((int) (alpha * 255) << 24) | rgb;
    }

    /** Zaokrąglony prostokąt rysowany w prawdziwych pikselach, z wygładzonymi rogami. */
    static void rounded(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        float s = (float) MinecraftClient.getInstance().getWindow().getScaleFactor() * uiScale;
        ctx.getMatrices().push();
        ctx.getMatrices().scale(1 / s, 1 / s, 1);
        int px = Math.round(x * s), py = Math.round(y * s);
        int pw = Math.round(w * s), ph = Math.round(h * s);
        int r = Math.min(Math.round(radius * s), Math.min(pw, ph) / 2);

        ctx.fill(px, py + r, px + pw, py + ph - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * (double) r - dy * dy);
            int in = (int) Math.ceil(inset);
            int edge = ((int) ((color >>> 24) * (in - inset)) << 24) | (color & 0xFFFFFF);
            for (int row : new int[]{py + i, py + ph - 1 - i}) {
                ctx.fill(px + in, row, px + pw - in, row + 1, color);
                if (in > 0 && (edge >>> 24) > 0) {
                    ctx.fill(px + in - 1, row, px + in, row + 1, edge);
                    ctx.fill(px + pw - in, row, px + pw - in + 1, row + 1, edge);
                }
            }
        }
        ctx.getMatrices().pop();
    }

    // ---------- sterowanie ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        mx = unscale(mx, width);
        my = unscale(my, height);
        for (Hit hit : hits) {
            if (hit.contains(mx, my)) {
                if (hit.slider) dragging = hit;
                apply(hit, mx);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return false;
        apply(dragging, unscale(mx, width));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return true;
    }

    private double unscale(double v, int size) {
        return (v - size / 2.0) / Config.INSTANCE.menuScale + size / 2.0;
    }

    private void apply(Hit hit, double mx) {
        hit.action.accept((float) Math.max(0, Math.min(1, (mx - hit.x) / hit.w)));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding) {
            if (keyCode != 256) { // 256 = Esc
                VisualsMenuClient.emoteKey.setBoundKey(InputUtil.fromKeyCode(keyCode, scanCode));
                KeyBinding.updateKeysByCode();
                client.options.write();
            }
            binding = false;
            return true;
        }
        if (VisualsMenuClient.openKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
