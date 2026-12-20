package com.mochi.v2.client;

import com.mochi.v2.MochiV2Mod;
import com.mochi.v2.client.hud.MochiHudRenderer;
import com.mochi.v2.client.render.FakeDebrisEntityRenderer;
import com.mochi.v2.client.render.MochiVfxRenderer;
import com.mochi.v2.entity.ModEntities;
import com.mochi.v2.network.PlayerPowerStatePayload;
import com.mochi.v2.network.SkillActionPayload;
import com.mochi.v2.network.VfxEventPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/**
 * Entrypoint phía Client:
 *  - Đăng ký KeyBinding Z, X, C, V, F
 *  - Đăng ký CustomPayload S2C receiver
 *  - Đăng ký EntityRenderer cho FakeDebrisEntity
 *  - Đăng ký WorldRenderEvents cho Procedural 3D VFX
 *  - Đăng ký HUD góc phải & Anime Impact Frame overlay
 */
public class MochiV2Client implements ClientModInitializer {
    public static KeyBinding KEY_Z;
    public static KeyBinding KEY_X;
    public static KeyBinding KEY_C;
    public static KeyBinding KEY_V;
    public static KeyBinding KEY_F;

    private static boolean prevZ, prevV, prevF;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(MochiV2Mod.id("main"));
        KEY_Z = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mochi_v2.skill_z", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, category));
        KEY_X = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mochi_v2.skill_x", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, category));
        KEY_C = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mochi_v2.skill_c", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
        KEY_V = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mochi_v2.skill_v", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
        KEY_F = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mochi_v2.skill_f", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F, category));

        // Nhận gói tin trạng thái & VFX từ Server
        ClientPlayNetworking.registerGlobalReceiver(PlayerPowerStatePayload.ID, (payload, context) ->
                context.client().execute(() -> ClientMochiState.onStatePayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(VfxEventPayload.ID, (payload, context) ->
                context.client().execute(() -> ClientMochiState.onVfxPayload(payload))
        );

        // Đăng ký Renderer cho FakeDebrisEntity (lấy BlockState thật)
        EntityRendererRegistry.register(ModEntities.FAKE_DEBRIS, FakeDebrisEntityRenderer::new);

        // Đăng ký vẽ Procedural 3D VFX trong thế giới
        WorldRenderEvents.END_MAIN.register(MochiVfxRenderer::renderAll);

        // Đăng ký HUD góc phải màn hình + Anime Impact Frame
        HudRenderCallback.EVENT.register(MochiHudRenderer::render);

        // Tick bàn phím & hiệu ứng client
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientMochiState.tickClient();
            if (client.player == null || !ClientMochiState.localState.hasFruit()) return;

            // [Z] Giữ để tụ lực, thả để phóng
            boolean downZ = KEY_Z.isPressed();
            if (downZ && !prevZ) sendAction(SkillActionPayload.ACTION_Z, true);
            else if (!downZ && prevZ) sendAction(SkillActionPayload.ACTION_Z, false);
            prevZ = downZ;

            // [X] Nhấn kích hoạt
            while (KEY_X.wasPressed()) sendAction(SkillActionPayload.ACTION_X, true);

            // [C] Nhấn kích hoạt
            while (KEY_C.wasPressed()) sendAction(SkillActionPayload.ACTION_C, true);

            // [V] Giữ hoặc nhấn để chạy trọn chuỗi
            boolean downV = KEY_V.isPressed();
            if (downV && !prevV) sendAction(SkillActionPayload.ACTION_V, true);
            else if (!downV && prevV) sendAction(SkillActionPayload.ACTION_V, false);
            prevV = downV;

            // [F] Giữ để lăn bánh xe gai
            boolean downF = KEY_F.isPressed();
            if (downF && !prevF) sendAction(SkillActionPayload.ACTION_F, true);
            else if (!downF && prevF) sendAction(SkillActionPayload.ACTION_F, false);
            prevF = downF;

            // Tự lướt tới mượt phía Client theo hướng chuột (không cần giữ WASD) cho [F], [C] Pha 1, và [V]
            if (!ClientMochiState.localState.grabLocked() && !ClientMochiState.localState.trueStunned()) {
                Vec3d look = client.player.getRotationVector();
                Vec3d flat = new Vec3d(look.x, 0, look.z);
                if (flat.lengthSquared() > 0.001) {
                    flat = flat.normalize();
                    if (ClientMochiState.localState.wheelTransformed()) {
                        double spd = downF ? 0.88 : 1.50; // F lăn xe, C pha 1 lao cực nhanh
                        double vy = client.player.isOnGround() ? 0.02 : client.player.getVelocity().y;
                        client.player.setVelocity(flat.x * spd, vy, flat.z * spd);
                    } else if (ClientMochiState.localState.chargeTicksV() > 0
                            && ClientMochiState.localState.chargeTicksV() <= 78) {
                        double spd = (ClientMochiState.localState.chargeTicksV() <= 12) ? 0.58 : 0.42;
                        double vy = client.player.isOnGround() ? 0.02 : Math.max(client.player.getVelocity().y, -0.12);
                        client.player.setVelocity(flat.x * spd, vy, flat.z * spd);
                    }
                }
            }
        });
    }

    public static void sendAction(int actionId, boolean pressed) {
        if (ClientPlayNetworking.canSend(SkillActionPayload.ID)) {
            ClientPlayNetworking.send(new SkillActionPayload(actionId, pressed));
        }
    }
}
