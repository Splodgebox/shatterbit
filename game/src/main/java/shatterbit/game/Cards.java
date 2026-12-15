package shatterbit.game;

import bitgrid.scene.DamagePattern;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@UtilityClass
public class Cards {
    public static final Card SLASH = Card.builder()
            .name("Slash").cost(1).targeting(Targeting.ENEMY)
            .damage(6).pattern(DamagePattern.SLASH)
            .text("Deal 6 damage.")
            .build();

    public static final Card PIERCE = Card.builder()
            .name("Pierce").cost(1).targeting(Targeting.ENEMY)
            .damage(4).pattern(DamagePattern.PIERCE).pierce(true)
            .text("Deal 4 damage. Ignores armour.")
            .build();

    public static final Card GUARD = Card.builder()
            .name("Guard").cost(1).targeting(Targeting.SELF)
            .block(5)
            .text("Gain 5 block.")
            .build();

    public static final Card SCAN = Card.builder()
            .name("Scan").cost(0).targeting(Targeting.SELF)
            .draw(1).exposes(true)
            .text("Draw 1. Your next weak point hit deals double.")
            .build();

    public static final Card STATIC = Card.builder()
            .name("Static").cost(0).unplayable(true)
            .text("Unplayable. Noise in the signal.")
            .build();

    public static final Card CLEAVE = Card.builder()
            .name("Cleave").cost(2).targeting(Targeting.ENEMY)
            .damage(12).pattern(DamagePattern.SLASH).rarity(Rarity.COMMON)
            .text("Deal 12 damage.")
            .build();

    public static final Card BARRAGE = Card.builder()
            .name("Barrage").cost(1).targeting(Targeting.ENEMY)
            .damage(3).hits(3).rarity(Rarity.COMMON)
            .text("Deal 3 damage 3 times.")
            .build();

    public static final Card RIPOSTE = Card.builder()
            .name("Riposte").cost(1).targeting(Targeting.ENEMY)
            .damage(4).block(4).pattern(DamagePattern.SLASH).rarity(Rarity.COMMON)
            .text("Deal 4 damage. Gain 4 block.")
            .build();

    public static final Card BRACE = Card.builder()
            .name("Brace").cost(2)
            .block(12).rarity(Rarity.COMMON)
            .text("Gain 12 block.")
            .build();

    public static final Card RECOMPILE = Card.builder()
            .name("Recompile").cost(1)
            .draw(2).rarity(Rarity.COMMON)
            .text("Draw 2.")
            .build();

    public static final Card SUNDER = Card.builder()
            .name("Sunder").cost(1).targeting(Targeting.ENEMY)
            .damage(5).pattern(DamagePattern.PIERCE).sunder(true).rarity(Rarity.COMMON)
            .text("Deal 5 damage. Wears parts 3x as fast.")
            .build();

    public static final Card SWEEP = Card.builder()
            .name("Sweep").cost(1).targeting(Targeting.ENEMY)
            .damage(5).pattern(DamagePattern.SLASH).sweep(true).rarity(Rarity.UNCOMMON)
            .text("Deal 5 damage. Wears every part.")
            .build();

    public static final Card LANCE = Card.builder()
            .name("Lance").cost(2).targeting(Targeting.ENEMY)
            .damage(10).pattern(DamagePattern.PIERCE).pierce(true).rarity(Rarity.UNCOMMON)
            .text("Deal 10 damage. Ignores armour.")
            .build();

    public static final Card OVERCLOCK = Card.builder()
            .name("Overclock").cost(0)
            .energy(2).junk(1).rarity(Rarity.UNCOMMON)
            .text("Gain 2 energy. Add a Static to your discard pile.")
            .build();

    public static final Card PATCH = Card.builder()
            .name("Patch").cost(1)
            .heal(6).exhaust(true).rarity(Rarity.UNCOMMON)
            .text("Heal 6. Exhaust.")
            .build();

    public static final Card DEEP_SCAN = Card.builder()
            .name("Deep Scan").cost(1)
            .draw(2).exposes(true).rarity(Rarity.UNCOMMON)
            .text("Draw 2. Your next weak point hit deals double.")
            .build();

    public static final Card EXECUTE = Card.builder()
            .name("Execute").cost(3).targeting(Targeting.ENEMY)
            .damage(26).pattern(DamagePattern.SLASH).exhaust(true).rarity(Rarity.RARE)
            .text("Deal 26 damage. Exhaust.")
            .build();

    public static final Card SHATTER = Card.builder()
            .name("Shatter").cost(2).targeting(Targeting.ENEMY)
            .damage(6).hits(2).pattern(DamagePattern.PIERCE).pierce(true).rarity(Rarity.RARE)
            .text("Deal 6 damage twice. Ignores armour.")
            .build();

    public static final List<Card> REWARD_POOL = List.of(
            CLEAVE, BARRAGE, RIPOSTE, BRACE, RECOMPILE, SUNDER,
            LANCE, OVERCLOCK, PATCH, DEEP_SCAN, SWEEP,
            EXECUTE, SHATTER);

    public static List<Card> starterDeck() {
        List<Card> deck = new ArrayList<>();
        deck.addAll(Collections.nCopies(4, SLASH));
        deck.addAll(Collections.nCopies(2, PIERCE));
        deck.addAll(Collections.nCopies(3, GUARD));
        deck.add(SCAN);
        return deck;
    }
}
