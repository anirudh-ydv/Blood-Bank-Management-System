package model;

import java.io.Serializable;

/** Abstract base class for every person/user in the system. */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private int age;
    private String contact;

    protected Person(String id, String name, int age, String contact) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.contact = contact;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    /** Role shown in listings (polymorphic). */
    public abstract String getRole();

    @Override
    public String toString() {
        return String.format("%s | %-15s | Age %d | %s", id, name, age, contact);
    }
}
