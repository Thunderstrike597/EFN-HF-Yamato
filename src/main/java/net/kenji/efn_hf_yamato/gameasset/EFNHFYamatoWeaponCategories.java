package net.kenji.efn_hf_yamato.gameasset;

import yesman.epicfight.world.capabilities.item.WeaponCategory;

public enum EFNHFYamatoWeaponCategories implements WeaponCategory {
    HF_YAMATO;

    public final int id;

    EFNHFYamatoWeaponCategories(){
        id = WeaponCategory.ENUM_MANAGER.assign(this);
    }
    @Override
    public int universalOrdinal() {
        return id;
    }
}
