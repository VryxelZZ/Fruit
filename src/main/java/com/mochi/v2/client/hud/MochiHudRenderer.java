package com.mochi.v2.client.hud;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.network.PlayerPowerStatePayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/**
 * Vẽ HUD góc phải màn hình:
 *  - Bảng 5 chiêu Z, X, C, V, F (trạng thái sẵn sàng + thanh hồi chiêu)
 *  - Thanh tụ lực [Z] / [V]
 *  - Thanh né đòn [Passive] Elemental Reflex
 *  - Chớp Anime Impact Frame trắng-xanh-đen cực mạnh cho cú nện đất của chiêu [C]
 */
public final class MochiHudRenderer {
    private MochiHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();

        // 1) Anime Impact Frame (2-3 tick) khi chiêu [C] nện đất
        if (ClientMochiState.impactFrameTicks > 0) {
            int color = (ClientMochiState.impactFrameTicks == 3)
                    ? 0xCCFFFFFF   // chớp trắng tinh
                    : (ClientMochiState.impactFrameTicks == 2)
                    ? 0xBB0A1931   // tương phản xanh-đen đậm
                    : 0x66FFFFFF;  // chớp phụ
            ctx.fill(0, 0, sw, sh, color);
        }

        PlayerPowerStatePayload st = ClientMochiState.localState;
        if (!st.hasFruit()) return;

        TextRenderer tr = client.textRenderer;
        int panelW = 148;
        int x0 = sw - panelW - 10;
        int y0 = sh / 2 - 64;

        // Khung nền mờ hiện đại
        ctx.fill(x0 - 4, y0 - 16, sw - 6, y0 + 124, 0x990D1626);
        ctx.fill(x0 - 4, y0 - 16, sw - 6, y0 - 14, 0xFF4A90E2);
        ctx.drawTextWithShadow(tr, "§f§lMOCHI V2", x0 + 2, y0 - 12, 0xFFFFFFFF);
        if (st.invulnerable()) {
            ctx.drawTextWithShadow(tr, "§eI-FRAME", x0 + 88, y0 - 12, 0xFFFFD966);
        }

        drawSkillBar(ctx, tr, x0, y0 + 2, panelW - 6, "Z", "Missile Jab", st.cdZ(), st.maxCdZ());
        drawSkillBar(ctx, tr, x0, y0 + 22, panelW - 6, "X", "Pastry River", st.cdX(), st.maxCdX());
        drawSkillBar(ctx, tr, x0, y0 + 42, panelW - 6, "C", "Clothesline", st.cdC(), st.maxCdC());
        drawSkillBar(ctx, tr, x0, y0 + 62, panelW - 6, "V", "Fusillade", st.cdV(), st.maxCdV());
        drawSkillBar(ctx, tr, x0, y0 + 82, panelW - 6, "F", "Donut Wheel", st.cdF(), st.maxCdF());

        // Thanh tụ lực Z hoặc tiến độ V
        if (st.chargeTicksZ() > 0) {
            float ratio = Math.min(1f, st.chargeTicksZ() / (float) Math.max(1, st.maxChargeZ()));
            int barW = panelW - 6;
            ctx.fill(x0, y0 + 104, x0 + barW, y0 + 111, 0xAA222222);
            ctx.fill(x0, y0 + 104, x0 + (int) (barW * ratio), y0 + 111, 0xFFFF9800);
        } else {
            // Elemental Reflex passive charges
            String dodgeTxt = "Reflex: " + "●".repeat(st.dodgeCharges()) + "○".repeat(Math.max(0, st.maxDodgeCharges() - st.dodgeCharges()));
            ctx.drawTextWithShadow(tr, dodgeTxt, x0 + 2, y0 + 105, 0xFFB8DCFF);
        }
    }

    private static void drawSkillBar(DrawContext ctx, TextRenderer tr, int x, int y, int w,
                                     String key, String name, int cd, int maxCd) {
        boolean ready = cd <= 0;
        int bg = ready ? 0xAA162A4A : 0xAA1A1F29;
        ctx.fill(x, y, x + w, y + 16, bg);

        if (!ready && maxCd > 0) {
            float ratio = Math.min(1f, cd / (float) maxCd);
            ctx.fill(x, y, x + (int) (w * ratio), y + 16, 0xCC1E4B8F);
        } else {
            ctx.fill(x, y, x + 3, y + 16, 0xFFEFF6FF);
        }

        ctx.drawTextWithShadow(tr, "§f[" + key + "] §7" + name, x + 6, y + 4, ready ? 0xFFFFFFFF : 0xFF9FB0C8);
        String status = ready ? "§aOK" : String.format("§e%.1fs", cd / 20.0f);
        ctx.drawTextWithShadow(tr, status, x + w - tr.getWidth(status) - 4, y + 4, 0xFFFFFFFF);
    }
}
