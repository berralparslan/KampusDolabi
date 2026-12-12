package com.kampusdolabi.server.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "universiteler")
public class Universite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 200)
    private String ad;

    public Universite() {
    }

    public Integer getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }
}
