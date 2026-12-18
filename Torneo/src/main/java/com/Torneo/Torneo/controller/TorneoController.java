package com.Torneo.Torneo.controller;

import com.Torneo.Torneo.dto.TorneoDTO;
import com.Torneo.Torneo.model.InscripcionTorneo;
import com.Torneo.Torneo.model.PartidaTorneo;
import com.Torneo.Torneo.model.Torneo;
import com.Torneo.Torneo.model.ClasificacionTorneo;
import com.Torneo.Torneo.service.TorneoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/torneos")
public class TorneoController {

    @Autowired
    private TorneoService torneoService;

    @Value("${jwt.secret:levelup_secret_key_para_firmar_jwt_tokens_de_usuario_seguros_2026!}")
    private String jwtSecret;

    @GetMapping
    public ResponseEntity<List<Torneo>> listarTodos() {
        return ResponseEntity.ok(torneoService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        return torneoService.obtenerPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> crearTorneo(@Valid @RequestBody TorneoDTO.CrearTorneoRequest req) {
        try {
            Torneo nuevo = torneoService.crearTorneo(req);
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarTorneo(
            @PathVariable Long id,
            @Valid @RequestBody TorneoDTO.CrearTorneoRequest req) {
        try {
            return ResponseEntity.ok(torneoService.actualizarTorneo(id, req));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarTorneo(@PathVariable Long id) {
        try {
            torneoService.eliminarTorneo(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/reiniciar")
    public ResponseEntity<?> reiniciarTorneo(@PathVariable Long id) {
        try {
            torneoService.reiniciarTorneo(id);
            return ResponseEntity.ok(Map.of("mensaje", "Torneo reiniciado desde la primera ronda"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/inscripciones")
    public ResponseEntity<?> inscribirJugador(
            @PathVariable Long id,
            @Valid @RequestBody TorneoDTO.InscribirJugadorRequest req) {
        try {
            InscripcionTorneo inscripcion = torneoService.inscribirJugador(id, req);
            return ResponseEntity.status(HttpStatus.CREATED).body(inscripcion);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/inscripciones")
    public ResponseEntity<List<InscripcionTorneo>> listarParticipantes(@PathVariable Long id) {
        return ResponseEntity.ok(torneoService.listarParticipantes(id));
    }

    @DeleteMapping("/{id}/inscripciones/usuario/{usuarioId}")
    public ResponseEntity<?> retirarJugador(@PathVariable Long id, @PathVariable Long usuarioId) {
        try {
            torneoService.retirarJugador(id, usuarioId);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/partidas")
    public ResponseEntity<List<PartidaTorneo>> listarPartidas(@PathVariable Long id) {
        return ResponseEntity.ok(torneoService.listarPartidas(id));
    }

    @GetMapping("/{id}/clasificacion")
    public ResponseEntity<List<ClasificacionTorneo>> listarClasificacion(@PathVariable Long id) { return ResponseEntity.ok(torneoService.listarClasificacion(id)); }

    @PutMapping("/{id}/clasificacion")
    public ResponseEntity<?> guardarClasificacion(@PathVariable Long id, @Valid @RequestBody List<TorneoDTO.ClasificacionRequest> req, @RequestHeader(value = "Authorization", required = false) String authorization) {
        try { if (!esAdmin(authorization)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo un administrador puede modificar la clasificación.")); return ResponseEntity.ok(torneoService.guardarClasificacion(id, req)); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PatchMapping("/partidas/{partidaId}")
    public ResponseEntity<?> actualizarPartida(
            @PathVariable Long partidaId,
            @RequestBody TorneoDTO.ActualizarPartidaRequest req,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            if (!esAdmin(authorization)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo un administrador puede modificar los enfrentamientos."));
            }
            PartidaTorneo partida = torneoService.actualizarPartida(partidaId, req);
            return ResponseEntity.ok(partida);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private boolean esAdmin(String authorization) {
        try {
            if (authorization == null || !authorization.startsWith("Bearer ")) return false;
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(authorization.substring(7)).getPayload();
            return "ADMIN".equalsIgnoreCase(String.valueOf(claims.get("rol")));
        } catch (Exception ignored) {
            return false;
        }
    }
}


