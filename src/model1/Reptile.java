package model1;

public class Reptile extends Animal{

    private boolean venomous;

    public Reptile(String species, boolean venomous){
        super("Reptile", species);
        this.venomous = venomous;

    }

    @Override
    public int getRiskScore() {
        return venomous ? 20 : 10;
    }
}
