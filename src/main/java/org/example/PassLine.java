package org.example;

public class PassLine extends Bet{
    private static final String PASS_LINE_NAME = "Pass Line Bet";
    public PassLine(int betAmount) {
        super(0, betAmount, PASS_LINE_NAME);

    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {

        if (point == 0) {
            switch (diceRoll){

                case 2:
                case 3:
                case 12:
                    isDead = true;
                    return BetResolution.lost();
                case 7:
                case 11:
                    return BetResolution.won(betAmount);
                case 4:
                case 5:
                case 6:
                case 8:
                case 9:
                case 10:
                    decisionValue = diceRoll;
                    return BetResolution.noAction();
            }
        }
        if (point != 0){
            if (diceRoll == 7){
                isDead = true;
                return BetResolution.lost();
            }
            if (diceRoll == point){
                return BetResolution.won(betAmount);
            }
        }
        return BetResolution.noAction();
    }

    @Override
    public boolean isPullable() {
        return decisionValue == 0;
    }


}
