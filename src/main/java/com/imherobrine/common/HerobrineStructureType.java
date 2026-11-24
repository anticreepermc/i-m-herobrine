package com.imherobrine.common;

import net.minecraft.network.chat.Component;

public enum HerobrineStructureType {
    SAND_PYRAMID_SMALL("structure.imherobrine.sand_pyramid_small", HerobrineAction.SELECT_SAND_PYRAMID_SMALL),
    SAND_PYRAMID_MEDIUM("structure.imherobrine.sand_pyramid_medium", HerobrineAction.SELECT_SAND_PYRAMID_MEDIUM),
    SAND_PYRAMID_LARGE("structure.imherobrine.sand_pyramid_large", HerobrineAction.SELECT_SAND_PYRAMID_LARGE),
    COBBLE_PYRAMID_SMALL("structure.imherobrine.cobble_pyramid_small", HerobrineAction.SELECT_COBBLE_PYRAMID_SMALL),
    COBBLE_PYRAMID_MEDIUM("structure.imherobrine.cobble_pyramid_medium", HerobrineAction.SELECT_COBBLE_PYRAMID_MEDIUM),
    COBBLE_PYRAMID_LARGE("structure.imherobrine.cobble_pyramid_large", HerobrineAction.SELECT_COBBLE_PYRAMID_LARGE),
    WORD_HEROBRINE("structure.imherobrine.word_herobrine", HerobrineAction.SELECT_WORD_HEROBRINE),
    WORD_STOP("structure.imherobrine.word_stop", HerobrineAction.SELECT_WORD_STOP),
    LETTER_H("structure.imherobrine.letter_h", HerobrineAction.SELECT_LETTER_H),
    LETTER_E("structure.imherobrine.letter_e", HerobrineAction.SELECT_LETTER_E),
    LETTER_R("structure.imherobrine.letter_r", HerobrineAction.SELECT_LETTER_R),
    LETTER_O("structure.imherobrine.letter_o", HerobrineAction.SELECT_LETTER_O),
    LETTER_B("structure.imherobrine.letter_b", HerobrineAction.SELECT_LETTER_B),
    LETTER_I("structure.imherobrine.letter_i", HerobrineAction.SELECT_LETTER_I),
    LETTER_N("structure.imherobrine.letter_n", HerobrineAction.SELECT_LETTER_N),
    MINE_TUNNEL("structure.imherobrine.mine_tunnel", HerobrineAction.SELECT_MINE_TUNNEL),
    CREEPY_SIGNS("structure.imherobrine.creepy_signs", HerobrineAction.SELECT_CREEPY_SIGNS),
    HEROBRINE_TOTEM("structure.imherobrine.herobrine_totem", HerobrineAction.SELECT_HEROBRINE_TOTEM);

    private final String titleKey;
    private final HerobrineAction selectionAction;

    HerobrineStructureType(String titleKey, HerobrineAction selectionAction) {
        this.titleKey = titleKey;
        this.selectionAction = selectionAction;
    }

    public Component title() {
        return Component.translatable(titleKey);
    }

    public HerobrineAction selectionAction() {
        return selectionAction;
    }
}
