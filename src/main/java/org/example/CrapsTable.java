package org.example;


import java.util.ArrayList;
import java.util.List;
import java.util.Random;

//Designed for single player use. I might add some capabilities later that would allow multiplayer support
//such as having an array of Player objects, but for now, I will assume only 1 player at the table.


public class CrapsTable {
    private List<Bet> playerBets = new ArrayList<>();
    private final String FILLER_LINE = "~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~\n";
    private int playerBankroll;
    private int currentRoll;

    //instead of having a boolean for the comeout roll, a point of 0 will indicate that the next roll is the comeout roll
    private int point = 0;

    private Random roller = new Random();

    //session stats, tracked per-bet-resolution (a single roll can resolve multiple bets)
    private final int startingBankroll;
    private int peakBankroll;
    private int totalRolls = 0;
    private int betsWon = 0;
    private int betsLost = 0;
    private int currentWinStreak = 0;
    private int currentLossStreak = 0;
    private int maxWinStreak = 0;
    private int maxLossStreak = 0;

    public CrapsTable(int startingBankroll){
        this.playerBankroll = startingBankroll;
        this.startingBankroll = startingBankroll;
        this.peakBankroll = startingBankroll;
    }


    //nextRoll takes in an int so I can take out randomness for testing
    public void nextRoll(int roll){
        //if roll == 0, generate random roll. otherwise, the roll is whatever the input is
        //purely for testing purposes
        if (roll > 0){
            currentRoll = roll;
        } else{
            currentRoll = rollDice();
        }
        totalRolls++;

        System.out.println("The call is " + currentRoll);

        //if this is the comeout roll
        if (point == 0){
            switch (currentRoll) {
                //natural decisions on comeout rolls
                case 2:
                case 3:
                case 7:
                case 11:
                case 12:
                    resolveBets();
                    break;
                    //point is established
                case 4:
                case 5:
                case 6:
                case 8:
                case 9:
                case 10:
                    resolveBets();
                    point = currentRoll;
            }
        }
        //we have a point, resolve bets then change point to 0 if it was a decision roll
        else {
           resolveBets();
           if (currentRoll == 7 || currentRoll == point){
               point = 0;
           }
        }
    }
    private void resolveBets() {
        int i = 0;
        while (i < playerBets.size()){
            Bet currentBet = playerBets.get(i);
            BetResolution resolution = currentBet.resolve(currentRoll, point);
            int resolutionChange = 0;
            switch (resolution.getOutcome()) {
                case LOST:
                    System.out.println(currentBet.getDescription() + "lost...");
                    betsLost++;
                    currentLossStreak++;
                    currentWinStreak = 0;
                    maxLossStreak = Math.max(maxLossStreak, currentLossStreak);
                    break;
                case WON:
                    resolutionChange = handleWin(currentBet, resolution.getPayout());
                    betsWon++;
                    currentWinStreak++;
                    currentLossStreak = 0;
                    maxWinStreak = Math.max(maxWinStreak, currentWinStreak);
                    break;
                case NO_ACTION:
                    break;
            }
            playerBankroll += resolutionChange;
            peakBankroll = Math.max(peakBankroll, playerBankroll);
            //if bet no longer exists, remove it from the bet list
            if (currentBet.getIsDead()){
                playerBets.remove(currentBet);
            } else{
                i ++;
            }

        }
    }

    private int handleWin(Bet bet, int payout) {
        System.out.println(bet.getDescription() + " won " + payout + " dollars!");
        String options = "You Can: \n --- 1 Same Bet\n --- 2 Pull Bet\n" +
                " --- 3 Increase Bet\n --- 4 Double Bet";
        int pressOption = GameOperationCLI.getUserChoice(4, options);
        PressChoice choice = PressChoice.fromMenuOption(pressOption);
        int increaseAmount = 0;
        if (choice == PressChoice.INCREASE) {
            increaseAmount = GameOperationCLI.getUserChoice(payout, "How much to increase?");
        }
        return bet.applyPressDecision(choice, payout, increaseAmount);
    }

    private int rollDice(){
        int die1 = roller.nextInt(5) + 1;
        int die2 = roller.nextInt(5) + 1;
        return die1 + die2;
    }

    public void prepareForRoll(){
        String announcement;
        if (point == 0){
            announcement = "This is the come-out roll. Pass-Line and Don't Pass bets are open!\n" +
                    "Place Bets are off on the come out";
            System.out.println(announcement);
            manageBets(true);

        }else {
            announcement = "The point is " + point + ".";// +
          //          "\nLine Bets are locked in. Place bets are open!\n" +
          //          "You can also increase or pull bets.";
            System.out.println(announcement);
            manageBets(false);
        }
    }

    private void manageBets(boolean isComeOutRoll) {
        while (true){
            String options = FILLER_LINE + "Your bankroll is " + playerBankroll +
                    "\n1 -- Make/Increase a bet!\n" +
                    "2 -- Take down a bet\n" +
                    "3 -- List my bets\n" +
                    "4 -- Let's Roll!\n" +
                    "5 -- help (not yet supported)\n" +
                    "6 -- Session stats";
            int userChoice = GameOperationCLI.getUserChoice(6, options);
            switch (userChoice) {
                case 1:
                    makeBet(isComeOutRoll);
                    break;
                case 2:
                    removeBet();
                    break;
                case 3:
                    listBets();
                    break;
                case 4:
                    return;
                case 5:
                    System.out.println("Help feature will be available soon");
                    break;
                case 6:
                    printSessionStats();
                    break;
            }
        }

    }

    private void printSessionStats() {
        int netProfit = playerBankroll - startingBankroll;
        String netProfitDisplay = (netProfit >= 0 ? "+" : "") + netProfit;
        System.out.println(FILLER_LINE + "Session Stats\n" +
                "Rolls: " + totalRolls + "\n" +
                "Bets Won: " + betsWon + "\n" +
                "Bets Lost: " + betsLost + "\n" +
                "Current Bankroll: " + playerBankroll + " (started with " + startingBankroll + ", net " + netProfitDisplay + ")\n" +
                "Peak Bankroll: " + peakBankroll + "\n" +
                "Longest Win Streak: " + maxWinStreak + "\n" +
                "Longest Loss Streak: " + maxLossStreak);
    }

    private void makeBet(boolean isComeOutRoll) {
        if (isComeOutRoll){
            String options = FILLER_LINE + "Make a Bet\n" +
                    "1 -- Pass-Line Bet\n" +
                    "2 -- Don't Pass Bet\n" +
                    "3 -- Field Bet\n" +
                    "4 -- Previous menu";
            int betChoiceNumber = GameOperationCLI.getUserChoice(4, options);
            if (betChoiceNumber == 4){
                return;
            }
            int betAmountNumber = GameOperationCLI.getUserChoice(playerBankroll, "How Much?");
            switch (betChoiceNumber){
                case 1:
                    addToPlayerBets(new PassLine(betAmountNumber));
                    playerBankroll -= betAmountNumber;
                    break;
                case 2:
                    addToPlayerBets(new DontPassLine(betAmountNumber));
                    playerBankroll -= betAmountNumber;
                    break;
                case 3:
                    addToPlayerBets(new FieldBet(betAmountNumber));
                    playerBankroll -= betAmountNumber;
                    break;
            }
        }
        else{
            String options = FILLER_LINE + "Make a Bet\n" +
                    "1 -- Place Bet on the 4\n" +
                    "2 -- Place Bet on the 5\n" +
                    "3 -- Place Bet on the 6\n" +
                    "4 -- Place Bet on the 8\n" +
                    "5 -- Place Bet on the 9\n" +
                    "6 -- Place Bet on the 10\n" +
                    "7 -- Field Bet\n" +
                    "8 -- Come Bet\n" +
                    "9 -- Don't Come Bet\n" +
                    "10 -- Pass Line Odds\n" +
                    "11 -- Don't Pass Odds\n" +
                    "12 -- Previous menu";
            int betChoiceNumber = GameOperationCLI.getUserChoice(12, options);
            if (betChoiceNumber == 12){
                return;
            }
            if (betChoiceNumber == 10 && !hasBetNamed(PassLine.class)){
                System.out.println("You need an active Pass-Line bet before you can take odds.");
                return;
            }
            if (betChoiceNumber == 11 && !hasBetNamed(DontPassLine.class)){
                System.out.println("You need an active Don't Pass bet before you can lay odds.");
                return;
            }
            int betAmountNumber = GameOperationCLI.getUserChoice(playerBankroll, "How Much?");
            playerBankroll -= betAmountNumber;
            //place bet numbers, indexed by menu choice 1-6
            int[] placeBetNumbers = {4, 5, 6, 8, 9, 10};
            switch (betChoiceNumber){
                case 1:
                case 2:
                case 3:
                case 4:
                case 5:
                case 6:
                    addToPlayerBets(new PlaceBet(placeBetNumbers[betChoiceNumber - 1], betAmountNumber));
                    break;
                case 7:
                    addToPlayerBets(new FieldBet(betAmountNumber));
                    break;
                case 8:
                    addToPlayerBets(new ComeBet(betAmountNumber));
                    break;
                case 9:
                    addToPlayerBets(new DontComeBet(betAmountNumber));
                    break;
                case 10:
                    addToPlayerBets(new PassLineOdds(point, betAmountNumber));
                    break;
                case 11:
                    addToPlayerBets(new DontPassOdds(point, betAmountNumber));
                    break;
            }

        }

    }

    private boolean hasBetNamed(Class<? extends Bet> betType) {
        for (Bet bet : playerBets){
            if (betType.isInstance(bet)){
                return true;
            }
        }
        return false;
    }
    private void removeBet() {
        if(playerBets.isEmpty()){
            System.out.println("You have no bets to pull");
            return;
        }
        //these options viewed by player as index from 1, but processed as index of 0. Calculations included.
        System.out.println(FILLER_LINE);
        for (int i = 0; i < playerBets.size(); i++){
            Bet currentBet = playerBets.get(i);
            String currentBetSummary = " --- " + currentBet.getBetAmount() + " dollar " + currentBet.getBetName() + " ---";
            System.out.println((i + 1) + currentBetSummary );
        }
        int selectedIndex = GameOperationCLI.getUserChoice(playerBets.size(), FILLER_LINE + "Select a bet to pull") - 1;
        Bet selectedBet = playerBets.get(selectedIndex);

        //if the bet is able to be pulled, remove from playerBets and refund bet amount
        if (selectedBet.isPullable()){
            int selectedBetBetAmount = selectedBet.getBetAmount();
            playerBets.remove(selectedIndex);
            playerBankroll += selectedBetBetAmount;
            System.out.println("Your " + selectedBet.getBetName() + " has been pulled.");
        } else {
            System.out.println("This bet is already locked in.");
        }

    }

    private void addToPlayerBets(Bet betToAdd){
        String newBetName = betToAdd.getBetName();
        for (Bet bet: playerBets){
            //if the bet already exists, just pressure the bet. Otherwise, add it to playerBets
            if (bet.getBetName().equals(newBetName)){
                bet.setBetAmount(bet.getBetAmount() + betToAdd.getBetAmount());
                return;
            }
        }
        playerBets.add(betToAdd);
    }


    private void listBets(){
        System.out.println("Here is a list of your bets\n \n");
        if (playerBets.size() == 0){
            System.out.println("You have no bets to display");
        }
        for(Bet bet : playerBets){
            String betSummary = "--- " + bet.getBetAmount() + " dollar " + bet.getBetName() + " ---";
            System.out.println(betSummary);
        }
    }

    public int getPoint() {
        return point;
    }
}
