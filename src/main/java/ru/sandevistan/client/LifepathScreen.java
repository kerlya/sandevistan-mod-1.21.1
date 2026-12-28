package ru.sandevistan.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.random.Random;
import ru.sandevistan.SandevistanMod;

import java.util.List;

public class LifepathScreen extends Screen {
    private static final String[] PATHS = new String[]{"nomad", "streetkid", "corpo"};
    private String selected = "nomad";
    private final float[] hoverAnim = new float[]{0.0f, 0.0f, 0.0f};

    public LifepathScreen() {
        super(Text.translatable("lifepath.sandevistan.title"));
    }

    public LifepathScreen(String initialSelected) {
        super(Text.translatable("lifepath.sandevistan.title"));
        if (initialSelected != null && !initialSelected.isEmpty()) {
            this.selected = initialSelected;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void playClick() {
        var sm = MinecraftClient.getInstance().getSoundManager();
        sm.play(
            new PositionedSoundInstance(
                SandevistanMod.UI_CLICK.getId(),
                SoundCategory.MASTER,
                1.0f, 1.0f,
                Random.create(),
                false, 0,
                SoundInstance.AttenuationType.NONE,
                0.0, 0.0, 0.0, true
            )
        );
        sm.resumeAll();
    }

    private boolean isHovered(double mx, double my, int bx, int by, int bw, int bh) {
        return mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int totalW = Math.min(this.width - 24, 480);
        int totalH = Math.min(this.height - 20, 234);
        int x0 = (this.width - totalW) / 2;
        int y0 = (this.height - totalH) / 2;

        int gap = 12;
        int cardW = (totalW - 28 - gap * 2) / 3;
        int cardY = y0 + 28;
        int cardH = totalH - 64;

        for (int i = 0; i < 3; i++) {
            int cx = x0 + 14 + i * (cardW + gap);
            if (isHovered(mouseX, mouseY, cx - 4, cardY - 4, cardW + 8, cardH + 8)) {
                this.selected = PATHS[i];
                playClick();
                return true;
            }
        }

        int nextW = 126;
        int nextH = 20;
        int nextX = x0 + totalW - nextW - 14;
        int nextY = y0 + totalH - 27;
        if (isHovered(mouseX, mouseY, nextX, nextY, nextW, nextH)) {
            playClick();
            MinecraftClient.getInstance().setScreen(new TraitsScreen(this.selected));
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawCardArt(DrawContext ctx, String path, int ax, int ay, int aw, int ah) {
        if ("nomad".equals(path)) {
            ctx.fill(ax, ay, ax + aw, ay + ah / 2, 0xFF28486B);
            ctx.fill(ax, ay + ah / 3, ax + aw, ay + ah / 2, 0xFFD98A3C);
            int cityX = ax + aw / 2 - 14;
            int cityY = ay + ah / 2 - 12;
            ctx.fill(cityX, cityY + 4, cityX + 5, ay + ah / 2, 0xFF556B82);
            ctx.fill(cityX + 7, cityY, cityX + 13, ay + ah / 2, 0xFF6B8299);
            ctx.fill(cityX + 15, cityY + 3, cityX + 21, ay + ah / 2, 0xFF4B6075);
            ctx.fill(cityX + 23, cityY + 6, cityX + 28, ay + ah / 2, 0xFF5C728A);
            ctx.fill(ax, ay + ah / 2, ax + aw, ay + ah, 0xFFB88646);
            ctx.fill(ax + aw / 3, ay + ah / 2, ax + aw * 2 / 3, ay + ah, 0xFF8C6232);
        } else if ("streetkid".equals(path)) {
            ctx.fill(ax, ay, ax + aw, ay + ah, 0xFF0E1624);
            ctx.fill(ax + 6, ay + 6, ax + aw / 2 - 4, ay + ah, 0xFF2B2418);
            ctx.fill(ax + 10, ay + 10, ax + 18, ay + 20, 0xFFFCEE09);
            ctx.drawText(this.textRenderer, "01", ax + 11, ay + 11, 0xFF0A0A0A, false);
            ctx.fill(ax + aw / 2 + 2, ay + 12, ax + aw - 6, ay + ah, 0xFF1A2838);
            ctx.fill(ax + aw / 2 + 6, ay + 18, ax + aw - 10, ay + 21, 0xFF00F0FF);
            ctx.fill(ax + aw / 2 + 6, ay + 26, ax + aw - 10, ay + 29, 0xFFFF2A55);
            ctx.fill(ax, ay + ah - 14, ax + aw, ay + ah - 11, 0xFFFCEE09);
        } else {
            ctx.fill(ax, ay, ax + aw, ay + ah, 0xFF08080A);
            int cx = ax + aw / 2;
            int cy = ay + ah / 2 - 8;
            ctx.fill(cx - 12, cy - 12, cx + 12, cy + 12, 0xFFCC1122);
            ctx.fill(cx - 10, cy - 10, cx + 10, cy + 10, 0xFF08080A);
            ctx.fill(cx - 2, cy - 9, cx + 2, cy + 9, 0xFFCC1122);
            ctx.fill(cx - 7, cy - 5, cx - 3, cy + 3, 0xFFCC1122);
            ctx.fill(cx + 3, cy - 5, cx + 7, cy + 3, 0xFFCC1122);
            Text logo = Text.literal("ARASAKA");
            int lw = this.textRenderer.getWidth(logo);
            ctx.drawText(this.textRenderer, logo, cx - lw / 2, ay + ah - 15, 0xFFCC1122, false);
        }
    }
    private void drawFullCyberBackdrop(DrawContext ctx) {
        ctx.fill(0, 0, this.width, this.height, 0xFF060305);
        for (int gx = 0; gx < this.width; gx += 24) {
            ctx.fill(gx, 0, gx + 1, this.height, 0x1400F0FF);
        }
        for (int gy = 0; gy < this.height; gy += 24) {
            ctx.fill(0, gy, this.width, gy + 1, 0x14FF2A55);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        drawFullCyberBackdrop(ctx);

        int totalW = Math.min(this.width - 24, 480);
        int totalH = Math.min(this.height - 20, 234);
        int x0 = (this.width - totalW) / 2;
        int y0 = (this.height - totalH) / 2;

        ctx.fill(x0, y0, x0 + totalW, y0 + totalH, 0xFF11070C);
        ctx.fill(x0, y0, x0 + totalW, y0 + 2, 0xFF00F0FF);
        ctx.fill(x0, y0 + totalH - 2, x0 + totalW, y0 + totalH, 0xFFFF2A55);
        ctx.fill(x0, y0, x0 + 2, y0 + totalH, 0xFFFF2A55);
        ctx.fill(x0 + totalW - 2, y0, x0 + totalW, y0 + totalH, 0xFF00F0FF);

        Text header = Text.translatable("lifepath.sandevistan.title");
        int hw = this.textRenderer.getWidth(header);
        ctx.drawTextWithShadow(this.textRenderer, header, x0 + (totalW - hw) / 2, y0 + 10, 0xFCEE09);

        int gap = 12;
        int baseCardW = (totalW - 28 - gap * 2) / 3;
        int baseCardY = y0 + 28;
        int baseCardH = totalH - 64;

        for (int i = 0; i < 3; i++) {
            String path = PATHS[i];
            int baseX = x0 + 14 + i * (baseCardW + gap);
            boolean isSel = this.selected.equals(path);
            boolean hov = isHovered(mouseX, mouseY, baseX - 3, baseCardY - 3, baseCardW + 6, baseCardH + 6);

            float targetAnim = hov ? 1.0f : (isSel ? 0.45f : 0.0f);
            hoverAnim[i] += (targetAnim - hoverAnim[i]) * 0.22f;

            int expandX = Math.round(hoverAnim[i] * 4.0f);
            int expandY = Math.round(hoverAnim[i] * 5.0f);
            int cx = baseX - expandX;
            int cardY = baseCardY - expandY;
            int cardW = baseCardW + expandX * 2;
            int cardH = baseCardH + expandY * 2;

            int bg = isSel ? 0xFF260E18 : (hov ? 0xFF1F0C15 : 0xFF15080E);
            int border = isSel ? 0xFF00F0FF : (hov ? 0xFFFF2A55 : 0xFF5A1A2E);
            ctx.fill(cx, cardY, cx + cardW, cardY + cardH, bg);
            ctx.fill(cx, cardY, cx + cardW, cardY + 1, border);
            ctx.fill(cx, cardY + cardH - 1, cx + cardW, cardY + cardH, border);
            ctx.fill(cx, cardY, cx + 1, cardY + cardH, border);
            ctx.fill(cx + cardW - 1, cardY, cx + cardW, cardY + cardH, border);

            int artH = 60 + expandY;
            drawCardArt(ctx, path, cx + 4, cardY + 4, cardW - 8, artH);

            int titleY = cardY + artH + 7;
            ctx.fill(cx + 4, titleY, cx + cardW - 4, titleY + 16, isSel ? 0xFF00F0FF : 0xFF2B101A);
            Text name = Text.translatable("lifepath.sandevistan." + path + ".name");
            int nw = this.textRenderer.getWidth(name);
            ctx.drawText(this.textRenderer, name, cx + (cardW - nw) / 2, titleY + 4, isSel ? 0x0A0A0A : 0xFCEE09, false);

            int bonusY = titleY + 20;
            ctx.drawText(this.textRenderer, Text.translatable("lifepath.sandevistan.bonuses"), cx + 6, bonusY, 0x00F0FF, false);

            Text desc = Text.translatable("lifepath.sandevistan." + path + ".desc");
            List<OrderedText> lines = this.textRenderer.wrapLines(desc, cardW - 12);
            int ly = bonusY + 11;
            for (OrderedText line : lines) {
                if (ly > cardY + cardH - 9) break;
                ctx.drawText(this.textRenderer, line, cx + 6, ly, 0xE2E8F0, false);
                ly += 10;
            }
        }

        int nextW = 126;
        int nextH = 20;
        int nextX = x0 + totalW - nextW - 14;
        int nextY = y0 + totalH - 27;
        boolean nextHov = isHovered(mouseX, mouseY, nextX, nextY, nextW, nextH);
        ctx.fill(nextX, nextY, nextX + nextW, nextY + nextH, nextHov ? 0xFF3A101E : 0xFF1F0B13);
        int nb = nextHov ? 0xFF00F0FF : 0xFFFF2A55;
        ctx.fill(nextX, nextY, nextX + nextW, nextY + 1, nb);
        ctx.fill(nextX, nextY + nextH - 1, nextX + nextW, nextY + nextH, nb);
        ctx.fill(nextX, nextY, nextX + 1, nextY + nextH, nb);
        ctx.fill(nextX + nextW - 1, nextY, nextX + nextW, nextY + nextH, nb);

        Text nextLabel = Text.translatable("lifepath.sandevistan.next");
        int nlw = this.textRenderer.getWidth(nextLabel);
        ctx.drawText(this.textRenderer, nextLabel, nextX + (nextW - nlw) / 2, nextY + 6, nextHov ? 0x00F0FF : 0xFFFFFF, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
