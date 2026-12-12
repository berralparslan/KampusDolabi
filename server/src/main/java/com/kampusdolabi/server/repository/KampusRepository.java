package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Kampus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface KampusRepository
        extends JpaRepository<Kampus, Integer> {

    List<Kampus> findByUniversite_IdOrderByAdAsc(Integer universiteId);
}
