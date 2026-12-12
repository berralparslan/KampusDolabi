package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Bolum;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BolumRepository
        extends JpaRepository<Bolum, Integer> {

    List<Bolum> findByFakulte_IdOrderByAdAsc(Integer fakulteId);
}
