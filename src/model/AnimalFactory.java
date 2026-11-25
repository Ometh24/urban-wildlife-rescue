package model;

import exception.InvalidAnimalTypeException;

// Factory pattern: creates the right kind of Animal from a piece of text

public class AnimalFactory {

    public static Animal create(String type, String species, boolean flag)
            throws InvalidAnimalTypeException {
        if (type == null) {
            throw new InvalidAnimalTypeException("The animal type is missing");
        }
        if (type.equalsIgnoreCase("bird")) {
            return new Bird(species, flag);
        } else if (type.equalsIgnoreCase("reptile")) {
            return new Reptile(species, flag);
        } else if (type.equalsIgnoreCase("mammal")) {
            return new Mammal(species, flag);
        }
        throw new InvalidAnimalTypeException("Invalid animal type: " + type);
    }
}