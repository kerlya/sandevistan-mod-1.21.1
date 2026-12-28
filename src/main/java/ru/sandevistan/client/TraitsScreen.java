package ru.sandevistan.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import ru.sandevistan.LifepathManager;
import ru.sandevistan.SelectCharacterPayload;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class TraitsScreen extends Screen {
    private static final Random RNG = new Random();
    private final String lifepath;
    private final Set<String> chosenTraits = new LinkedHashSet<>();
    private String hoveredTraitId = "";

    public TraitsScreen(String lifepath) {
        super(Text.translatable("traits.sandevistan.title"));
        this.lifepath = lifepath;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void playClick() {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.2f));
    }

    private boolean isHovered(double mx, double my, int bx, int by, int bw, int bh) {
        return mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
    }

    private int getRemainingPoints() {
        int pts = LifepathManager.getBasePoints(this.lifepath);
        for (String id : this.chosenTraits) {
            LifepathManager.TraitDef def = LifepathManager.getTrait(id);
            if (def != null) pts += def.cost();
        }
        return pts;
    }

    private List<LifepathManager.TraitDef> getPositiveTraits() {
        List<LifepathManager.TraitDef> list = new ArrayList<>();
        for (LifepathManager.TraitDef t : LifepathManager.ALL_TRAITS) {
            if (t.positive() && !this.chosenTraits.contains(t.id())) list.add(t);
        }
        return list;
    }

    private List<LifepathManager.TraitDef> getNegativeTraits() {
        List<LifepathManager.TraitDef> list = new ArrayList<>();
        for (LifepathManager.TraitDef t : LifepathManager.ALL_TRAITS) {
            if (!t.positive() && !this.chosenTraits.contains(t.id())) list.add(t);
        }
        return list;
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int totalW = Math.min(this.width - 20, 500);
        int totalH = Math.min(this.height - 16, 236);
        int x0 = (this.width - totalW) / 2;
        int y0 = (this.height - totalH) / 2;

        int gap = 8;
        int colW = (totalW - 20 - gap * 2) / 3;
        int colY = y0 + 26;
        int colH = totalH - 60;

        int posX = x0 + 10;
        int negX = posX + colW + gap;
        int choX = negX + colW + gap;

        List<LifepathManager.TraitDef> posList = getPositiveTraits();
        for (int i = 0; i < posList.size(); i++) {
            int ry = colY + 16 + i * 18;
            if (isHovered(mouseX, mouseY, posX + 3, ry, colW - 6, 16)) {
                this.chosenTraits.add(posList.get(i).id());
                playClick();
                return true;
            }
        }

        List<LifepathManager.TraitDef> negList = getNegativeTraits();
        for (int i = 0; i < negList.size(); i++) {
            int ry = colY + 16 + i * 18;
            if (isHovered(mouseX, mouseY, negX + 3, ry, colW - 6, 16)) {
                this.chosenTraits.add(negList.get(i).id());
                playClick();
                return true;
            }
        }

        List<String> chosenList = new ArrayList<>(this.chosenTraits);
        for (int i = 0; i < chosenList.size(); i++) {
            int ry = colY + 16 + i * 16;
            if (ry > colY + colH / 2 + 8) break;
            if (isHovered(mouseX, mouseY, choX + 3, ry, colW - 6, 15)) {
                this.chosenTraits.remove(chosenList.get(i));
                playClick();
                return true;
            }
        }

        int btnY = y0 + totalH - 26;
        if (isHovered(mouseX, mouseY, x0 + 10, btnY, 74, 18)) {
            playClick();
            MinecraftClient.getInstance().setScreen(new LifepathScreen(this.lifepath));
            return true;
        }

        if (isHovered(mouseX, mouseY, x0 + 92, btnY, 84, 18)) {
            this.chosenTraits.clear();
            for (LifepathManager.TraitDef t : LifepathManager.ALL_TRAITS) {
                if (!t.positive() && RNG.nextBoolean()) {
                    this.chosenTraits.add(t.id());
                }
            }
            for (LifepathManager.TraitDef t : LifepathManager.ALL_TRAITS) {
                if (t.positive() && getRemainingPoints() + t.cost() >= 0 && RNG.nextBoolean()) {
                    this.chosenTraits.add(t.id());
                }
            }
            playClick();
            return true;
        }

        int pts = getRemainingPoints();
        int confX = x0 + totalW - 106;
        if (pts >= 0 && isHovered(mouseX, mouseY, confX, btnY, 96, 18)) {
            playClick();
            String joined = String.join(",", this.chosenTraits);
            SandevistanClient.clientLifepath = this.lifepath;
            SandevistanClient.clientTraits = joined;
            ClientPlayNetworking.send(new SelectCharacterPayload(this.lifepath, joined));
            MinecraftClient.getInstance().setScreen(null);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }
    private void drawBox(DrawContext ctx, int bx, int by, int bw, int bh, int bg, int border) {
        ctx.fill(bx, by, bx + bw, by + bh, bg);
        ctx.fill(bx, by, bx + bw, by + 1, border);
        ctx.fill(bx, by + bh - 1, bx + bw, by + bh, border);
        ctx.fill(bx, by, bx + 1, by + bh, border);
        ctx.fill(bx + bw - 1, by, bx + bw, by + bh, border);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xCC050204);
        this.hoveredTraitId = "";

        int totalW = Math.min(this.width - 20, 500);
        int totalH = Math.min(this.height - 16, 236);
        int x0 = (this.width - totalW) / 2;
        int y0 = (this.height - totalH) / 2;

        drawBox(ctx, x0, y0, totalW, totalH, 0xF211070C, 0xFF00F0FF);

        Text header = Text.translatable("traits.sandevistan.title");
        ctx.drawTextWithShadow(this.textRenderer, header, x0 + 10, y0 + 9, 0xFCEE09);

        int pts = getRemainingPoints();
        String ptsColor = pts < 0 ? "§c" : (pts > 0 ? "§a" : "§e");
        Text ptsText = Text.translatable("traits.sandevistan.points", ptsColor + pts);
        int pw = this.textRenderer.getWidth(ptsText);
        ctx.drawTextWithShadow(this.textRenderer, ptsText, x0 + totalW - pw - 10, y0 + 9, 0xFFFFFF);

        int gap = 8;
        int colW = (totalW - 20 - gap * 2) / 3;
        int colY = y0 + 26;
        int colH = totalH - 60;

        int posX = x0 + 10;
        int negX = posX + colW + gap;
        int choX = negX + colW + gap;

        drawBox(ctx, posX, colY, colW, colH, 0xFF15080E, 0xFF1E5631);
        ctx.drawText(this.textRenderer, Text.translatable("traits.sandevistan.col.pos"), posX + 5, colY + 4, 0x00E676, false);
        List<LifepathManager.TraitDef> posList = getPositiveTraits();
        for (int i = 0; i < posList.size(); i++) {
            LifepathManager.TraitDef t = posList.get(i);
            int ry = colY + 16 + i * 18;
            boolean hov = isHovered(mouseX, mouseY, posX + 3, ry, colW - 6, 16);
            if (hov) this.hoveredTraitId = t.id();
            drawBox(ctx, posX + 3, ry, colW - 6, 16, hov ? 0xFF1E3A2A : 0xFF132219, hov ? 0xFF00E676 : 0xFF264D36);
            String label = this.textRenderer.trimToWidth(Text.translatable("trait.sandevistan." + t.id() + ".name").getString(), colW - 30);
            ctx.drawText(this.textRenderer, label, posX + 6, ry + 4, 0x00E676, false);
            String costStr = String.valueOf(t.cost());
            ctx.drawText(this.textRenderer, costStr, posX + colW - 8 - this.textRenderer.getWidth(costStr), ry + 4, 0x00E676, false);
        }

        drawBox(ctx, negX, colY, colW, colH, 0xFF15080E, 0xFF6B1E34);
        ctx.drawText(this.textRenderer, Text.translatable("traits.sandevistan.col.neg"), negX + 5, colY + 4, 0xFF5252, false);
        List<LifepathManager.TraitDef> negList = getNegativeTraits();
        for (int i = 0; i < negList.size(); i++) {
            LifepathManager.TraitDef t = negList.get(i);
            int ry = colY + 16 + i * 18;
            boolean hov = isHovered(mouseX, mouseY, negX + 3, ry, colW - 6, 16);
            if (hov) this.hoveredTraitId = t.id();
            drawBox(ctx, negX + 3, ry, colW - 6, 16, hov ? 0xFF3A1822 : 0xFF240F15, hov ? 0xFFFF5252 : 0xFF5A1E2D);
            String label = this.textRenderer.trimToWidth(Text.translatable("trait.sandevistan." + t.id() + ".name").getString(), colW - 30);
            ctx.drawText(this.textRenderer, label, negX + 6, ry + 4, 0xFF5252, false);
            String costStr = "+" + t.cost();
            ctx.drawText(this.textRenderer, costStr, negX + colW - 8 - this.textRenderer.getWidth(costStr), ry + 4, 0xFF5252, false);
        }

        int halfH = colH / 2 + 12;
        drawBox(ctx, choX, colY, colW, halfH, 0xFF15080E, 0xFF00F0FF);
        ctx.drawText(this.textRenderer, Text.translatable("traits.sandevistan.col.chosen"), choX + 5, colY + 4, 0x00F0FF, false);
        List<String> chosenList = new ArrayList<>(this.chosenTraits);
        for (int i = 0; i < chosenList.size(); i++) {
            LifepathManager.TraitDef t = LifepathManager.getTrait(chosenList.get(i));
            if (t == null) continue;
            int ry = colY + 16 + i * 16;
            if (ry > colY + halfH - 16) break;
            boolean hov = isHovered(mouseX, mouseY, choX + 3, ry, colW - 6, 15);
            if (hov) this.hoveredTraitId = t.id();
            int c = t.positive() ? 0x00E676 : 0xFF5252;
            drawBox(ctx, choX + 3, ry, colW - 6, 15, hov ? 0xFF2E1220 : 0xFF1E0D15, hov ? 0xFF00F0FF : 0xFF4A1A2C);
            String label = this.textRenderer.trimToWidth(Text.translatable("trait.sandevistan." + t.id() + ".name").getString(), colW - 28);
            ctx.drawText(this.textRenderer, label, choX + 6, ry + 4, c, false);
            String costStr = t.cost() > 0 ? "+" + t.cost() : String.valueOf(t.cost());
            ctx.drawText(this.textRenderer, costStr, choX + colW - 8 - this.textRenderer.getWidth(costStr), ry + 4, c, false);
        }

        int infoY = colY + halfH + 4;
        int infoH = colH - halfH - 4;
        drawBox(ctx, choX, infoY, colW, infoH, 0xFF15080E, 0xFF5A1A2E);
        if (!this.hoveredTraitId.isEmpty()) {
            Text tName = Text.translatable("trait.sandevistan." + this.hoveredTraitId + ".name");
            ctx.drawText(this.textRenderer, this.textRenderer.trimToWidth(tName.getString(), colW - 10), choX + 5, infoY + 4, 0xFCEE09, false);
            List<OrderedText> lines = this.textRenderer.wrapLines(Text.translatable("trait.sandevistan." + this.hoveredTraitId + ".desc"), colW - 10);
            int ly = infoY + 15;
            for (OrderedText l : lines) {
                if (ly > infoY + infoH - 9) break;
                ctx.drawText(this.textRenderer, l, choX + 5, ly, 0xCBD5E1, false);
                ly += 9;
            }
        } else {
            ctx.drawText(this.textRenderer, Text.translatable("traits.sandevistan.hint"), choX + 5, infoY + 6, 0x94A3B8, false);
        }

        int btnY = y0 + totalH - 26;
        boolean backHov = isHovered(mouseX, mouseY, x0 + 10, btnY, 74, 18);
        drawBox(ctx, x0 + 10, btnY, 74, 18, backHov ? 0xFF3A101E : 0xFF1F0B13, backHov ? 0xFF00F0FF : 0xFFFF2A55);
        Text backTxt = Text.translatable("traits.sandevistan.back");
        ctx.drawText(this.textRenderer, backTxt, x0 + 10 + (74 - this.textRenderer.getWidth(backTxt)) / 2, btnY + 5, 0xFFFFFF, false);

        boolean rndHov = isHovered(mouseX, mouseY, x0 + 92, btnY, 84, 18);
        drawBox(ctx, x0 + 92, btnY, 84, 18, rndHov ? 0xFF3A101E : 0xFF1F0B13, rndHov ? 0xFF00F0FF : 0xFF6B1E34);
        Text rndTxt = Text.translatable("traits.sandevistan.random");
        ctx.drawText(this.textRenderer, rndTxt, x0 + 92 + (84 - this.textRenderer.getWidth(rndTxt)) / 2, btnY + 5, 0xFCEE09, false);

        int confX = x0 + totalW - 106;
        boolean canConfirm = pts >= 0;
        boolean confHov = canConfirm && isHovered(mouseX, mouseY, confX, btnY, 96, 18);
        drawBox(ctx, confX, btnY, 96, 18, !canConfirm ? 0xFF14070B : (confHov ? 0xFF1E4D36 : 0xFF153827), !canConfirm ? 0xFF3B1420 : 0xFF00E676);
        Text confTxt = Text.translatable("traits.sandevistan.confirm");
        ctx.drawText(this.textRenderer, confTxt, confX + (96 - this.textRenderer.getWidth(confTxt)) / 2, btnY + 5, canConfirm ? 0x00E676 : 0x5C2A39, false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
