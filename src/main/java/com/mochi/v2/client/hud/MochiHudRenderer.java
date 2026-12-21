package com.mochi.v2.client.hud;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.network.PlayerPowerStatePayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Vẽ toàn bộ giao diện HUD phong cách Blox Fruits:
 *  1) Anime Impact Frame trắng-xanh-đen (2-3 tick) khi [C] nện đất
 *  2) Bảng 5 chiêu Z, X, C, V, F góc phải (trạng thái sẵn sàng, cooldown, thanh tụ lực, Elemental Reflex)
 *  3) Thanh máu người chơi kiểu Blox Fruits ở góc dưới bên trái (Health cur/max + Energy/Reflex)
 *  4) Thanh máu Boss / Mục tiêu kiểu Blox Fruits ở giữa trên màn hình
 */
public final class MochiHudRenderer {
    private static final NumberFormat NUM_FMT = NumberFormat.getIntegerInstance(Locale.US);
    private static int lastTargetId = -1;
    private static long lastTargetTimeMs = 0L;

    private MochiHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        TextRenderer tr = client.textRenderer;

        // 1) Anime Impact Frame (2-3 tick) khi chiêu [C] nện đất
        if (ClientMochiState.impactFrameTicks > 0) {
            int color = (ClientMochiState.impactFrameTicks == 3)
                    ? 0xCCFFFFFF
                    : (ClientMochiState.impactFrameTicks == 2)
                    ? 0xBB0A1931
                    : 0x66FFFFFF;
            ctx.fill(0, 0, sw, sh, color);
        }

        // 2) Thanh máu người chơi kiểu Blox Fruits ở góc dưới bên trái
        drawPlayerHealthBar(ctx, tr, client, sh);

        // 3) Thanh máu Boss / Mục tiêu kiểu Blox Fruits ở giữa phía trên
        drawBossHealthBar(ctx, tr, client, sw);

        // 4) Bảng kỹ năng Mochi V2 ở góc phải màn hình
        PlayerPowerStatePayload st = ClientMochiState.localState;
        if (!st.hasFruit()) return;

        int panelW = 148;
        int x0 = sw - panelW - 10;
        int y0 = sh / 2 - 64;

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

        if (st.chargeTicksZ() > 0) {
            float ratio = Math.min(1f, st.chargeTicksZ() / (float) Math.max(1, st.maxChargeZ()));
            int barW = panelW - 6;
            ctx.fill(x0, y0 + 104, x0 + barW, y0 + 111, 0xAA222222);
            ctx.fill(x0, y0 + 104, x0 + (int) (barW * ratio), y0 + 111, 0xFFFF9800);
        } else {
            String dodgeTxt = "Reflex: " + "●".repeat(st.dodgeCharges()) + "○".repeat(Math.max(0, st.maxDodgeCharges() - st.dodgeCharges()));
            ctx.drawTextWithShadow(tr, dodgeTxt, x0 + 2, y0 + 105, 0xFFB8DCFF);
        }
    }

    /** Thanh máu người chơi phong cách Blox Fruits ở góc dưới bên trái (Health cur/max). */
    private static void drawPlayerHealthBar(DrawContext ctx, TextRenderer tr, MinecraftClient client, int sh) {
        float hp = Math.max(0f, client.player.getHealth());
        float maxHp = Math.max(1f, client.player.getMaxHealth());
        float ratio = Math.min(1f, hp / maxHp);

        int barW = 166;
        int barH = 18;
        int x = 10;
        int y = sh - 28;

        // Viền ngoài đen + nền xanh đậm
        ctx.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xDD0A120A);
        ctx.fill(x, y, x + barW, y + barH, 0xFF163814);

        // Màu thanh máu neon xanh lá chuẩn Blox Fruits (chuyển vàng/đỏ khi máu thấp)
        int mainColor = ratio > 0.5f ? 0xFF1CE014 : (ratio > 0.25f ? 0xFFE6C212 : 0xFFE62B1E);
        int highlightColor = ratio > 0.5f ? 0xFF6AFF5E : (ratio > 0.25f ? 0xFFFFEC70 : 0xFFFF7A70);
        int fillW = (int) (barW * ratio);
        if (fillW > 0) {
            ctx.fill(x, y, x + fillW, y + barH, mainColor);
            ctx.fill(x, y, x + fillW, y + 4, highlightColor); // Dải bóng sáng trên cùng
            ctx.fill(x, y + barH - 3, x + fillW, y + barH, 0x44000000); // Đổ bóng dưới
        }

        // Góc vát chéo nhẹ kiểu Blox Fruits bên trái
        ctx.fill(x, y, x + 5, y + barH, 0x33000000);

        String label = "Health  " + NUM_FMT.format((int) Math.ceil(hp)) + "/" + NUM_FMT.format((int) Math.ceil(maxHp));
        ctx.drawTextWithShadow(tr, label, x + 8, y + 5, 0xFFFFFFFF);

    }

    /** Thanh máu Boss / Mục tiêu phong cách Blox Fruits ở giữa trên màn hình. */
    private static void drawBossHealthBar(DrawContext ctx, TextRenderer tr, MinecraftClient client, int sw) {
        if (client.world == null || client.player == null) return;

        LivingEntity boss = findBossOrTarget(client);
        if (boss == null || !boss.isAlive()) return;

        float hp = Math.max(0f, boss.getHealth());
        float maxHp = Math.max(1f, boss.getMaxHealth());
        float ratio = Math.min(1f, hp / maxHp);

        boolean isBoss = isMinecraftBoss(boss);
        String name = boss.getName().getString() + (isBoss ? " §6[Raid Boss]" : " §7[Target]");

        int barW = 248;
        int barH = 14;
        int x = (sw - barW) / 2;
        int y = 20;

        // Tên Boss căn giữa phía trên thanh máu
        int nameW = tr.getWidth(name);
        ctx.drawTextWithShadow(tr, name, (sw - nameW) / 2, y - 12, 0xFFFFFFFF);

        // Khung thanh máu bo viền đen + xanh lá sáng bóng giống ảnh mẫu
        ctx.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xEE0B0E0B);
        ctx.fill(x, y, x + barW, y + barH, 0xFF1A2B18);

        int mainColor = ratio > 0.5f ? 0xFF1FD61A : (ratio > 0.25f ? 0xFFE6C212 : 0xFFE02B20);
        int highlightColor = ratio > 0.5f ? 0xFF72FF68 : (ratio > 0.25f ? 0xFFFFEB70 : 0xFFFF7A72);
        int fillW = (int) (barW * ratio);
        if (fillW > 0) {
            ctx.fill(x, y, x + fillW, y + barH, mainColor);
            ctx.fill(x, y, x + fillW, y + 3, highlightColor);
            ctx.fill(x, y + barH - 2, x + fillW, y + barH, 0x44000000);
        }

        // Chỉ số máu căn giữa ngay trong thanh
        String hpText = NUM_FMT.format((int) Math.ceil(hp)) + "/" + NUM_FMT.format((int) Math.ceil(maxHp));
        int hpW = tr.getWidth(hpText);
        ctx.drawTextWithShadow(tr, hpText, (sw - hpW) / 2, y + 3, 0xFFFFFFFF);
    }

    private static LivingEntity findBossOrTarget(MinecraftClient client) {
        // 1. Ưu tiên Boss gần trong bán kính 48 block
        Box bossBox = client.player.getBoundingBox().expand(48.0);
        for (LivingEntity e : client.world.getEntitiesByClass(LivingEntity.class, bossBox,
                ent -> ent != client.player && ent.isAlive() && isMinecraftBoss(ent))) {
            return e;
        }
        // 2. Nếu đang ngắm vào mob nào thì hiển thị & nhớ trong 4 giây
        if (client.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity le && le.isAlive()) {
            lastTargetId = le.getId();
            lastTargetTimeMs = System.currentTimeMillis();
            return le;
        }
        if (lastTargetId != -1 && (System.currentTimeMillis() - lastTargetTimeMs) < 4000L) {
            Entity e = client.world.getEntityById(lastTargetId);
            if (e instanceof LivingEntity le && le.isAlive() && le.distanceTo(client.player) < 48f) {
                return le;
            }
        }
        return null;
    }

    private static boolean isMinecraftBoss(LivingEntity e) {
        return e instanceof WitherEntity
                || e instanceof EnderDragonEntity
                || e instanceof WardenEntity
                || e instanceof ElderGuardianEntity
                || e.getMaxHealth() >= 100f;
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
