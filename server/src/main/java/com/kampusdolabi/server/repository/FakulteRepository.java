package com.kampusdolabi.server.repository;

import com.kampusdolabi.server.entity.Fakulte;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FakulteRepository
        extends JpaRepository<Fakulte, Integer> {

    List<Fakulte> findByUniversite_IdOrderByAdAsc(Integer universiteId);
}
