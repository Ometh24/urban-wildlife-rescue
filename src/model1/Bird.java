package model1;

public class Bird extends Animal {
    private boolean canFly;

    public Bird(String species, boolean canFly) {
        super("Bird", species);
        this.canFly = canFly;
    }

    @Override
    public int getRiskScore() {
        return canFly ? 5 : 10;

    }
}
