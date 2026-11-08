package model1;

public class Mammal extends Animal {

    private boolean needsSedation;

    public Mammal(String species, boolean needsSedation) {
        super("Mammal", species);
        this.needsSedation = needsSedation;
    }

    @Override
    public int getRiskScore() {
        return needsSedation ? 15 : 10;
    }
}
