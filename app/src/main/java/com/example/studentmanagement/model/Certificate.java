package com.example.studentmanagement.model;

public class Certificate {
    private String id;
    private String name;
    private String issuer;
    private String issuedDate;
    private String description;

    public Certificate() {
    }

    public Certificate(String id, String name, String issuer, String issuedDate) {
        this(id, name, issuer, issuedDate, "");
    }

    public Certificate(String id, String name, String issuer, String issuedDate, String description) {
        this.id = id;
        this.name = name;
        this.issuer = issuer;
        this.issuedDate = issuedDate;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getIssuedDate() {
        return issuedDate;
    }

    public void setIssuedDate(String issuedDate) {
        this.issuedDate = issuedDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
