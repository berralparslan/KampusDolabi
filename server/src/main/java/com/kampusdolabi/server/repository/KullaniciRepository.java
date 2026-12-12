package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Kullanici;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface KullaniciRepository
        extends JpaRepository<Kullanici, Integer> {

    Optional<Kullanici> findByEmail(String email);

    Optional<Kullanici> findByKullaniciAdi(String kullaniciAdi);

    boolean existsByEmail(String email);

    boolean existsByKullaniciAdi(String kullaniciAdi);
}
