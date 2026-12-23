package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Universite;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UniversiteRepository
        extends JpaRepository<Universite, Integer> {
}
