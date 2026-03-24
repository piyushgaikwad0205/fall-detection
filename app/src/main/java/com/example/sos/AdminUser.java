package com.example.sos;

public class AdminUser {
    private String id;
    private String name;
    private String email;
    private String phone;
    private String status;
    private String age;
    private String gender;

    public AdminUser() {
        // required empty constructor for firestore
    }

    public AdminUser(String id, String name, String email, String phone, String status, String age, String gender) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.age = age;
        this.gender = gender;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name != null ? name : "Unknown Name";
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email != null ? email : "No Email";
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone != null ? phone : "No Phone";
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStatus() {
        return status != null ? status : "Active";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAge() {
        return age != null ? age : "-";
    }

    public void setAge(String age) {
        this.age = age;
    }

    public String getGender() {
        return gender != null ? gender : "-";
    }

    public void setGender(String gender) {
        this.gender = gender;
    }
}
