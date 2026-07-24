package org.example;

public class BetResolution {
    private final BetOutcome outcome;
    private final int payout; // meaningful only when outcome == WON; raw win amount before any press decision

    private BetResolution(BetOutcome outcome, int payout) {
        this.outcome = outcome;
        this.payout = payout;
    }

    public static BetResolution won(int payout) {
        return new BetResolution(BetOutcome.WON, payout);
    }

    public static BetResolution lost() {
        return new BetResolution(BetOutcome.LOST, 0);
    }

    public static BetResolution noAction() {
        return new BetResolution(BetOutcome.NO_ACTION, 0);
    }

    public BetOutcome getOutcome() {
        return outcome;
    }

    public int getPayout() {
        return payout;
    }
}
