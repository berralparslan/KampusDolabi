package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Integer> {

    Optional<Rol> findByRolAdi(String rolAdi);
}
