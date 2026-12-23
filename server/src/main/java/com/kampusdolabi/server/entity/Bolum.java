package com.kampusdolabi.server.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "bolumler")
public class Bolum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fakulte_id", nullable = false)
    private Fakulte fakulte;

    @Column(nullable = false, length = 200)
    private String ad;

    public Bolum() {
    }

    public Integer getId() {
        return id;
    }

    public Fakulte getFakulte() {
        return fakulte;
    }

    public String getAd() {
        return ad;
    }
}
