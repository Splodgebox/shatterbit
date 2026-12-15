package shatterbit.audio;

import bitgrid.audio.SoundEffect;

public enum Sfx implements SoundEffect {
    CARD_PICK("sfx_card_pick", 0.6f),
    CARD_PLAY("sfx_card_play", 0.7f),
    SLASH("sfx_slash", 0.9f),
    PIERCE("sfx_pierce", 0.9f),
    WEAK_POINT("sfx_weak_point", 1.0f),
    BLOCKED("sfx_blocked", 0.8f),
    PLAYER_HIT("sfx_player_hit", 0.9f),
    BLOCK_GAIN("sfx_block_gain", 0.7f),
    ENEMY_GUARD("sfx_enemy_guard", 0.8f),
    CHARGE("sfx_charge", 0.8f),
    SCAN("sfx_scan", 0.7f),
    HEAL("sfx_heal", 0.8f),
    ENERGY("sfx_energy", 0.7f),
    PHASE_TWO("sfx_phase_two", 1.0f),
    DISSOLVE("sfx_dissolve", 0.9f),
    UI_MOVE("sfx_ui_move", 0.4f),
    UI_SELECT("sfx_ui_select", 0.6f),
    REWARD("sfx_reward", 0.8f),
    PART_BREAK("sfx_part_break", 1.0f);

    public final String file;
    public final float volume;

    Sfx(String file, float volume) {
        this.file = file;
        this.volume = volume;
    }

    @Override
    public String file() {
        return file;
    }

    @Override
    public float volume() {
        return volume;
    }
}
