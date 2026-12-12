package com.kampusdolabi.server.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "roller")
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "rol_adi", nullable = false,
            unique = true, length = 30)
    private String rolAdi;

    @Column(nullable = false, length = 255)
    private String aciklama;

    public Rol() {
    }

    public Integer getId() {
        return id;
    }

    public String getRolAdi() {
        return rolAdi;
    }

    public String getAciklama() {
        return aciklama;
    }
}
