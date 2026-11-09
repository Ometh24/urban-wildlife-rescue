package model;

public class Equipment {
    private String equipmentID;
    private String Name;
    private String category;

    public Equipment(String equipmentID, String Name, String category) {

        this.equipmentID = equipmentID;
        this.Name = Name;
        this.category = category;
    }
    public String getEquipmentID() {return equipmentID;}
    public String getName() {return Name;}
    public String getCategory() {return category;}
}
