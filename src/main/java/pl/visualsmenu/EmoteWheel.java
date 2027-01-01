package pl.visualsmenu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class EmoteWheel extends Screen {
    private static final int[][] OFFSETS = {{0, -55}, {55, 32}, {-55, 32}};

    public EmoteWheel() {
        super(Text.literal("Emotki"));
    }

    private int hovered(double mx, double my) {
        for (int i = 0; i < 3; i++) {
            if (Math.hypot(mx - width / 2.0 - OFFSETS[i][0], my - height / 2.0 - OFFSETS[i][1]) < 34) return i;
        }
        return -1;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        int bg = ((int) (c.menuAlpha * 255) << 24) | c.menuColor;
        MenuScreen.rounded(ctx, width / 2 - 100, height / 2 - 100, 200, 200, 100, bg & 0x80FFFFFF);
        for (int i = 0; i < 3; i++) {
            int x = width / 2 + OFFSETS[i][0], y = height / 2 + OFFSETS[i][1];
            MenuScreen.rounded(ctx, x - 32, y - 32, 64, 64, 32,
                    hovered(mouseX, mouseY) == i ? 0xE0000000 | c.accentColor : bg);
            ctx.drawCenteredTextWithShadow(textRenderer, Emotes.NAMES[i], x, y - 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = hovered(mx, my);
        if (i >= 0) Emotes.start(i);
        close();
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
