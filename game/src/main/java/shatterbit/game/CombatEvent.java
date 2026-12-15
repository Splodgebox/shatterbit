package shatterbit.game;

import bitgrid.scene.DamagePattern;

public sealed interface CombatEvent {
    record TurnStarted(int turn) implements CombatEvent {}

    record EnemyTurnStarted() implements CombatEvent {}

    record CardPlayed(Card card, Aim aim) implements CombatEvent {}

    record EnemyHit(DamagePattern pattern, Aim aim, int damage, int blocked, boolean weakPoint)
            implements CombatEvent {
        public int hpLost() {
            return damage - blocked;
        }
    }

    record PlayerHit(int damage, int blocked) implements CombatEvent {
        public int hpLost() {
            return damage - blocked;
        }
    }

    record PartDamaged(String partId, int wear, int remaining) implements CombatEvent {}

    record PartBroken(String partId, String name) implements CombatEvent {}

    record EnemyStaggered(String partId) implements CombatEvent {}

    record PartRegrown(String partId, String name) implements CombatEvent {}

    record PlayerBlocked(int amount) implements CombatEvent {}

    record EnemyBlocked(int amount) implements CombatEvent {}

    record EnemyCharged() implements CombatEvent {}

    record EnemyPhaseChanged(int phase, String announcement) implements CombatEvent {}

    record CardsDrawn(int count) implements CombatEvent {}

    record Exposed() implements CombatEvent {}

    record EnergyGained(int amount) implements CombatEvent {}

    record PlayerHealed(int amount) implements CombatEvent {}

    record CardExhausted(Card card) implements CombatEvent {}

    record JunkAdded(Card card, int count) implements CombatEvent {}

    record CombatEnded(boolean won) implements CombatEvent {}
}
