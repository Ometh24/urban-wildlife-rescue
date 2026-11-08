import model1.*;

public class Main {
    public static void main(String[] args) {
        Animal[] animals = {
                new Bird("Owl", true),
                new Reptile("Cobra", true),
                new Mammal("Fox", false)
        };

        for (int i = 0; i < animals.length; i++) {
            Animal a = animals[i];
            System.out.println(a.getAnimalType() + " - " + a.getSpeciesCategory()
                    + " | risk score: " + a.getRiskScore());
        }
    }
}