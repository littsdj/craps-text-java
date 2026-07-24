package org.example;

public enum PressChoice {
    SAME,
    PULL,
    INCREASE,
    DOUBLE;

    public static PressChoice fromMenuOption(int option) {
        switch (option) {
            case 1:
                return SAME;
            case 2:
                return PULL;
            case 3:
                return INCREASE;
            case 4:
                return DOUBLE;
            default:
                throw new IllegalArgumentException("Invalid press option: " + option);
        }
    }
}
