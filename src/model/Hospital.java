package model;

import java.io.Serializable;

/** A hospital that requests blood on behalf of patients. */
public class Hospital implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String city;

    public Hospital(String id, String name, String city) {
        this.id = id;
        this.name = name;
        this.city = city;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCity() { return city; }

    @Override
    public String toString() { return name + " (" + city + ")"; }
}
