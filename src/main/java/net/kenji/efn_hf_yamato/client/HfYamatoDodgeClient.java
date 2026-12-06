package net.kenji.efn_hf_yamato.client;

import com.hm.efn.skill.dodge.WeaponDodgeRequest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillDataManager;

import static net.kenji.efn_hf_yamato.skill.HfYamatoDodge.*;

/** Client half of the HF-Yamato dodge: reads input and builds EFN's WeaponDodgeRequest (kept separate so servers never load it). */
@OnlyIn(Dist.CLIENT)
public final class HfYamatoDodgeClient {

    private HfYamatoDodgeClient() {}

    /** Copy of MurasamaDodge.getExecutionPacket (drawn blade): 0 = forward roll, 1 = back roll, 2 = air roll. */
    public static Object buildRollPacket(SkillContainer container) {
        LocalPlayerPatch patch = container.getClientExecutor();
        LocalPlayer player = patch.getOriginal();
        Input input = player.input;

        float sneak = Mth.clamp(0.3F + EnchantmentHelper.getSneakingSpeedBonus(player), 0.0F, 1.0F);
        input.tick(false, sneak);

        int v = (input.up ? 1 : 0) + (input.down ? -1 : 0);
        int h = (input.left ? 1 : 0) + (input.right ? -1 : 0);

        float camYaw = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
        float yaw = camYaw - (90 * h * (1 - Math.abs(v)) + 45 * v * h);
        boolean airborne = !player.onGround();
        boolean forward = v >= 0 && h == 0;
        int direction = airborne ? (v >= 0 ? 2 : 1) : (v >= 0 ? 0 : 1);

        return new WeaponDodgeRequest(ROLL_REQUEST, direction, Mth.wrapDegrees(yaw), forward).createPacket(container);
    }

    public static Object buildYamatoStepPacket(SkillContainer container) {
        LocalPlayerPatch patch = container.getClientExecutor();
        LocalPlayer player = patch.getOriginal();
        Input input = player.input;

        // Same input refresh EFN's dodges do
        float sneak = Mth.clamp(0.3F + EnchantmentHelper.getSneakingSpeedBonus(player), 0.0F, 1.0F);
        input.tick(false, sneak);

        int v = (input.up ? 1 : 0) + (input.down ? -1 : 0);
        int h = (input.left ? 1 : 0) + (input.right ? -1 : 0);

        float camYaw = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
        float moveYaw = camYaw - (90 * h * (1 - Math.abs(v)) + 45 * v * h);
        boolean airborne = !player.onGround();

        SkillDataManager data = container.getDataManager();
        int state = data.getDataValue(jumpKey());

        int idx = chooseIndex(v, h, airborne, state);
        float yaw = (idx == F || idx == B) ? moveYaw : camYaw;

        // Do NOT update the air budget here. EFN builds this packet BEFORE it fires the cast event that runs
        // canExecute on the client; spending the budget here set JUMP_COUNT to -1 (AIR_SPENT) for an air F/B/L/R
        // step, so canExecute cancelled that same dodge. The server spends the budget and syncs it back instead.
        if (idx == NONE) {
            // Nothing left in the air budget: still send a well-formed request, the server rejects it by budget
            idx = v < 0 ? D : U;
        }

        return new WeaponDodgeRequest(YAMATO_REQUEST, idx, Mth.wrapDegrees(yaw), v > 0 && h == 0).createPacket(container);
    }
}
