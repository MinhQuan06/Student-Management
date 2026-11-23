package com.example.studentmanagement.model;

public class Certificate {
    private String id;
    private String name;
    private String issuer;
    private String issuedDate;

    public Certificate() {

    }

    public Certificate(String id, String name, String issuer, String issuedDate) {
        this.id = id;
        this.name = name;
        this.issuer = issuer;
        this.issuedDate = issuedDate;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public void setIssuedDate(String issuedDate) {
        this.issuedDate = issuedDate;
    }
}
