package com.Torneo.Torneo.repository;

import com.Torneo.Torneo.model.ClasificacionTorneo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClasificacionTorneoRepository extends JpaRepository<ClasificacionTorneo, Long> {
    List<ClasificacionTorneo> findByTorneoIdOrderByPuestoAsc(Long torneoId);
    void deleteByTorneoId(Long torneoId);
}
