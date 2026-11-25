package model;

public abstract class Animal {
    private String animalType;
    private String speciesCategory;
    private String specificNeeds;

    public Animal(String animalType, String speciesCategory) {
        this.animalType = animalType;
        this.speciesCategory = speciesCategory;
        this.specificNeeds = "";

    }
    public String getAnimalType() {return animalType;}
    public String getSpeciesCategory() {return speciesCategory;}
    public String getSpecificNeeds() {return specificNeeds;}
    public void setSpecificNeeds(String needs) {this.specificNeeds = needs;}

    public abstract int getRiskScore();
    public abstract boolean getAnimalFlag();

}
