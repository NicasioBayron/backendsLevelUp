package com.Torneo.Torneo.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "clasificaciones_torneo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ClasificacionTorneo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "torneo_id", nullable = false)
    private Torneo torneo;
    @Column(name = "usuario_id") private Long usuarioId;
    @Column(name = "nombre_jugador", nullable = false, length = 100) private String nombreJugador;
    @Column(nullable = false) private Integer puesto;
    @Column(nullable = false) private Integer puntos;
}
