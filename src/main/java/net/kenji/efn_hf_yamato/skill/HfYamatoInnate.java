package net.kenji.efn_hf_yamato.skill;

import com.hm.efn.skill.dodge.WeaponDodgeSkill;
import com.hm.efn.skill.weapon_innate.HfBladeInnate;
import com.p1nero.invincible.skill.ComboBasicAttack;
import net.kenji.efn_hf_yamato.gameasset.HfYamatoSkills;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.skill.SkillContainer;

import java.util.Locale;

/**
 * HF-Yamato innate skill.
 *
 * This is where EFN's dodge lives for the weapon: in EFN 3.4.2 the weapon's innate skill "owns" the dodge
 * (HfBladeInnate extends WeaponGuardInnateSkill extends WeaponDodgeInnateSkill). EFN's client mixin on
 * sendCastRequest sees ownsDodge(...) and asks getDodgeSkill() for the packet; the server side then runs
 * getDodgeSkill().isValidRequest / canExecute / executeOnServer and finally onWeaponDodgeExecuted.
 * So swapping the dodge only needs this override, no mixin into MurasamaDodge.
 *
 * Everything else (zansetsu, zandatsu, guard, airborne lock, stamina regen...) is inherited unchanged.
 */
public class HfYamatoInnate extends HfBladeInnate {

    public HfYamatoInnate(ComboBasicAttack.Builder builder) {
        super(builder);
    }


    @Override
    public ResourceLocation getSkillTexture() {
        return ResourceLocation.fromNamespaceAndPath("efn", "textures/gui/skills/weapon_innate/hf_blade.png");
    }

    @Override
    public WeaponDodgeSkill getDodgeSkill() {
        if (HfYamatoSkills.HF_YAMATO_DODGE instanceof WeaponDodgeSkill dodge) {
            return dodge;
        }
        return super.getDodgeSkill();
    }

    /** EFN sends the player to HfBlade.DodgeCounter here; the HF-Yamato has its own tree, so use its node. */
    @Override
    protected void onWeaponDodgeExecuted(SkillContainer container) {
        this.setCurrentNodeSync(container, HfYamatoSkills.DodgeCounter);
    }
}
