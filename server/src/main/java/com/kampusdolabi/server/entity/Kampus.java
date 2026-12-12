package com.kampusdolabi.server.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "kampusler")
public class Kampus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "universite_id", nullable = false)
    private Universite universite;

    @Column(nullable = false, length = 150)
    private String ad;

    public Kampus() {
    }

    public Integer getId() {
        return id;
    }

    public Universite getUniversite() {
        return universite;
    }

    public String getAd() {
        return ad;
    }
}
