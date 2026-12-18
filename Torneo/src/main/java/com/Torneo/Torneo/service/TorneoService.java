package com.Torneo.Torneo.service;

import com.Torneo.Torneo.dto.TorneoDTO;
import com.Torneo.Torneo.model.InscripcionTorneo;
import com.Torneo.Torneo.model.PartidaTorneo;
import com.Torneo.Torneo.model.Torneo;
import com.Torneo.Torneo.repository.InscripcionTorneoRepository;
import com.Torneo.Torneo.repository.PartidaTorneoRepository;
import com.Torneo.Torneo.repository.TorneoRepository;
import com.Torneo.Torneo.repository.ClasificacionTorneoRepository;
import com.Torneo.Torneo.model.ClasificacionTorneo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TorneoService {

    @Autowired
    private TorneoRepository torneoRepository;

    @Autowired
    private InscripcionTorneoRepository inscripcionTorneoRepository;

    @Autowired
    private PartidaTorneoRepository partidaTorneoRepository;

    @Autowired private ClasificacionTorneoRepository clasificacionRepository;

    public List<Torneo> listarTodos() {
        return torneoRepository.findAllByOrderByFechaAsc();
    }

    public Optional<Torneo> obtenerPorId(Long id) {
        return torneoRepository.findById(id);
    }

    @Transactional
    public Torneo crearTorneo(TorneoDTO.CrearTorneoRequest req) {
        Torneo torneo = Torneo.builder()
                .titulo(req.getTitle())
                .juego(req.getGame())
                .descripcion(req.getDescription() != null ? req.getDescription() : "")
                .modalidad(req.getMode() != null ? req.getMode() : "LIGUILLA")
                .premio(req.getPrize() != null ? req.getPrize() : "Premio sorpresa")
                .imagen(req.getImage() != null ? req.getImage() : "valorant.png")
                .fecha(req.getDate())
                .maxParticipantes(req.getMaxParticipants())
                .numeroJornadas(req.getJornadas())
                .estado("Inscripciones abiertas")
                .fechaCreacion(LocalDateTime.now())
                .build();

        return torneoRepository.save(torneo);
    }

    @Transactional
    public Torneo actualizarTorneo(Long id, TorneoDTO.CrearTorneoRequest req) {
        Torneo torneo = torneoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));
        torneo.setTitulo(req.getTitle());
        torneo.setJuego(req.getGame());
        torneo.setDescripcion(req.getDescription() != null ? req.getDescription() : "");
        torneo.setModalidad(req.getMode() != null ? req.getMode() : torneo.getModalidad());
        torneo.setPremio(req.getPrize() != null ? req.getPrize() : "Premio sorpresa");
        torneo.setImagen(req.getImage() != null ? req.getImage() : torneo.getImagen());
        torneo.setFecha(req.getDate());
        torneo.setMaxParticipantes(req.getMaxParticipants());
        torneo.setNumeroJornadas(req.getJornadas());
        return torneoRepository.save(torneo);
    }

    @Transactional
    public InscripcionTorneo inscribirJugador(Long torneoId, TorneoDTO.InscribirJugadorRequest req) {
        Torneo torneo = torneoRepository.findById(torneoId)
                .orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));

        if (inscripcionTorneoRepository.findByTorneoId(torneoId).size() >= torneo.getMaxParticipantes()) {
            throw new IllegalArgumentException("El torneo ya alcanzó su cupo máximo de participantes.");
        }

        if (req.getUsuarioId() != null && inscripcionTorneoRepository.existsByTorneoIdAndUsuarioId(torneoId, req.getUsuarioId())) {
            throw new IllegalArgumentException("El usuario ya está inscrito en este torneo.");
        }

        InscripcionTorneo inscripcion = InscripcionTorneo.builder()
                .torneo(torneo)
                .usuarioId(req.getUsuarioId())
                .nombreJugador(req.getNombreJugador())
                .correoJugador(req.getCorreoJugador())
                .fechaInscripcion(LocalDateTime.now())
                .estado("CONFIRMADA")
                .build();

        InscripcionTorneo saved = inscripcionTorneoRepository.save(inscripcion);
        if ("ELIMINACION".equalsIgnoreCase(torneo.getModalidad())) {
            actualizarFixtureConParticipantes(torneo);
        } else if ("LIGUILLA".equalsIgnoreCase(torneo.getModalidad())) {
            actualizarLiguilla(torneo);
        }
        return saved;
    }

    private void actualizarFixtureConParticipantes(Torneo torneo) {
        List<PartidaTorneo> partidas = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneo.getId());
        List<String> jugadores = inscripcionTorneoRepository.findByTorneoId(torneo.getId()).stream()
                .map(InscripcionTorneo::getNombreJugador).toList();
        int cuadro = 1;
        while (cuadro < torneo.getMaxParticipantes()) cuadro *= 2;
        int rondas = Integer.numberOfTrailingZeros(cuadro);
        int orden = partidas.stream().mapToInt(PartidaTorneo::getOrden).max().orElse(0) + 1;
        for (int rondaNumero = 1; rondaNumero <= rondas; rondaNumero++) {
            String nombre = nombreRonda(cuadro, rondaNumero);
            int enfrentamientos = cuadro / (int) Math.pow(2, rondaNumero);
            long existentes = partidas.stream().filter(p -> nombre.equals(p.getRonda())).count();
            for (int i = (int) existentes; i < enfrentamientos; i++) {
                partidas.add(PartidaTorneo.builder().torneo(torneo).ronda(nombre)
                        .jugadorUno("Por definir").jugadorDos("Por definir").orden(orden++)
                        .estado("PENDIENTE").build());
            }
        }
        partidaTorneoRepository.saveAll(partidas);
        partidas = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneo.getId());
        String primeraRonda = nombreRonda(cuadro, 1);
        List<PartidaTorneo> primerasPartidas = partidas.stream().filter(p -> primeraRonda.equals(p.getRonda())).toList();
        int jugadorIndex = 0;
        for (PartidaTorneo partida : primerasPartidas) {
            partida.setJugadorUno(jugadorIndex < jugadores.size() ? jugadores.get(jugadorIndex++) : "Por definir");
            partida.setJugadorDos(jugadorIndex < jugadores.size() ? jugadores.get(jugadorIndex++) : "Por definir");
        }
        partidaTorneoRepository.saveAll(primerasPartidas);
    }

    private String nombreRonda(int cuadro, int ronda) {
        int enfrentamientos = cuadro / (int) Math.pow(2, ronda);
        if (enfrentamientos == 1) return "Final";
        if (enfrentamientos == 2) return "Semifinales";
        if (enfrentamientos == 4) return "Cuartos de final";
        return "Octavos de final";
    }

    private void actualizarLiguilla(Torneo torneo) {
        List<InscripcionTorneo> inscripciones = inscripcionTorneoRepository.findByTorneoId(torneo.getId());
        List<PartidaTorneo> partidas = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneo.getId());
        int orden = partidas.stream().mapToInt(PartidaTorneo::getOrden).max().orElse(0) + 1;
        for (int i = 0; i < inscripciones.size(); i++) {
            for (int j = i + 1; j < inscripciones.size(); j++) {
                String uno = inscripciones.get(i).getNombreJugador();
                String dos = inscripciones.get(j).getNombreJugador();
                boolean existe = partidas.stream().anyMatch(p ->
                        (uno.equals(p.getJugadorUno()) && dos.equals(p.getJugadorDos())) ||
                        (uno.equals(p.getJugadorDos()) && dos.equals(p.getJugadorUno())));
                if (!existe) {
                    int jornada = ((orden - 1) % Math.max(1, torneo.getNumeroJornadas())) + 1;
                    partidas.add(PartidaTorneo.builder().torneo(torneo).ronda("Jornada " + jornada)
                            .jugadorUno(uno).jugadorDos(dos).orden(orden++)
                            .estado("PENDIENTE").build());
                }
            }
        }
        partidaTorneoRepository.saveAll(partidas);
    }

    @Transactional
    public void retirarJugador(Long torneoId, Long usuarioId) {
        Torneo torneo = torneoRepository.findById(torneoId)
                .orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));
        boolean hayPartidaFinalizada = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneoId).stream()
                .anyMatch(partida -> "FINALIZADA".equalsIgnoreCase(partida.getEstado())
                        && partida.getGanador() != null && !partida.getGanador().isBlank());
        if (hayPartidaFinalizada) {
            throw new IllegalArgumentException("No es posible retirarse: el torneo ya tiene enfrentamientos finalizados.");
        }
        int eliminadas = inscripcionTorneoRepository.deleteByTorneoIdAndUsuarioId(torneoId, usuarioId);
        if (eliminadas == 0) throw new IllegalArgumentException("El usuario no está inscrito en este torneo.");
        if ("ELIMINACION".equalsIgnoreCase(torneo.getModalidad())) actualizarFixtureConParticipantes(torneo);
    }

    @Transactional
    public void eliminarTorneo(Long torneoId) {
        if (!torneoRepository.existsById(torneoId)) {
            throw new IllegalArgumentException("Torneo no encontrado");
        }
        torneoRepository.deleteById(torneoId);
    }

    @Transactional
    public void reiniciarTorneo(Long torneoId) {
        Torneo torneo = torneoRepository.findById(torneoId)
                .orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));
        partidaTorneoRepository.deleteByTorneoId(torneoId);
        partidaTorneoRepository.flush();
        clasificacionRepository.deleteByTorneoId(torneoId);
        clasificacionRepository.flush();
        if ("ELIMINACION".equalsIgnoreCase(torneo.getModalidad())) {
            actualizarFixtureConParticipantes(torneo);
        } else {
            actualizarLiguilla(torneo);
        }
    }

    public List<InscripcionTorneo> listarParticipantes(Long torneoId) {
        return inscripcionTorneoRepository.findByTorneoId(torneoId);
    }

    public List<PartidaTorneo> listarPartidas(Long torneoId) {
        Torneo torneo = torneoRepository.findById(torneoId)
                .orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));
        List<PartidaTorneo> partidas = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneoId);
        if (partidas.isEmpty() && "ELIMINACION".equalsIgnoreCase(torneo.getModalidad())) {
            actualizarFixtureConParticipantes(torneo);
        } else if (partidas.isEmpty() && "LIGUILLA".equalsIgnoreCase(torneo.getModalidad())) {
            actualizarLiguilla(torneo);
        }
        return partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(torneoId);
    }

    public List<ClasificacionTorneo> listarClasificacion(Long torneoId) {
        return clasificacionRepository.findByTorneoIdOrderByPuestoAsc(torneoId);
    }

    @Transactional
    public List<ClasificacionTorneo> guardarClasificacion(Long torneoId, List<TorneoDTO.ClasificacionRequest> requests) {
        Torneo torneo = torneoRepository.findById(torneoId).orElseThrow(() -> new IllegalArgumentException("Torneo no encontrado"));
        if (!"MARIO KART".equalsIgnoreCase(torneo.getJuego())) throw new IllegalArgumentException("La clasificación por puestos solo aplica a Mario Kart.");
        if (requests.size() != inscripcionTorneoRepository.findByTorneoId(torneoId).size()) throw new IllegalArgumentException("Debe asignar puesto a todos los participantes.");
        if (requests.stream().map(TorneoDTO.ClasificacionRequest::getPuesto).distinct().count() != requests.size()) throw new IllegalArgumentException("No se puede repetir un puesto.");
        clasificacionRepository.deleteByTorneoId(torneoId); clasificacionRepository.flush();
        List<ClasificacionTorneo> rows = requests.stream().map(req -> ClasificacionTorneo.builder().torneo(torneo).usuarioId(req.getUsuarioId()).nombreJugador(req.getNombreJugador()).puesto(req.getPuesto()).puntos(req.getPuesto() <= 5 ? 6 - req.getPuesto() : 0).build()).toList();
        return clasificacionRepository.saveAll(rows);
    }

    @Transactional
    public PartidaTorneo actualizarPartida(Long partidaId, TorneoDTO.ActualizarPartidaRequest req) {
        PartidaTorneo partida = partidaTorneoRepository.findById(partidaId)
                .orElseThrow(() -> new IllegalArgumentException("Partida no encontrada"));

        if (req.getPuntajeUno() != null) partida.setPuntajeUno(req.getPuntajeUno());
        if (req.getPuntajeDos() != null) partida.setPuntajeDos(req.getPuntajeDos());
        if (req.getGanador() != null) partida.setGanador(req.getGanador());
        if (req.getEstado() != null) partida.setEstado(req.getEstado());

        PartidaTorneo saved = partidaTorneoRepository.save(partida);
        if (req.getGanador() != null && !req.getGanador().isBlank()) {
            avanzarGanador(saved);
        }
        return saved;
    }

    private void avanzarGanador(PartidaTorneo partida) {
        List<PartidaTorneo> partidas = partidaTorneoRepository.findByTorneoIdOrderByOrdenAsc(partida.getTorneo().getId());
        List<PartidaTorneo> rondaActual = partidas.stream().filter(p -> p.getRonda().equals(partida.getRonda())).toList();
        int posicion = rondaActual.indexOf(partida);
        if (posicion < 0) posicion = (int) partidas.stream().filter(p -> p.getRonda().equals(partida.getRonda()) && p.getOrden() < partida.getOrden()).count();
        String siguienteRonda = siguienteRonda(partida.getRonda());
        if (siguienteRonda == null) return;
        List<PartidaTorneo> siguientes = partidas.stream().filter(p -> siguienteRonda.equals(p.getRonda())).toList();
        int siguienteIndex = posicion / 2;
        if (siguienteIndex >= siguientes.size()) return;
        PartidaTorneo siguiente = siguientes.get(siguienteIndex);
        if (posicion % 2 == 0) siguiente.setJugadorUno(partida.getGanador());
        else siguiente.setJugadorDos(partida.getGanador());
        partidaTorneoRepository.save(siguiente);
    }

    private String siguienteRonda(String ronda) {
        if ("Octavos de final".equals(ronda)) return "Cuartos de final";
        if ("Cuartos de final".equals(ronda)) return "Semifinales";
        if ("Semifinales".equals(ronda)) return "Final";
        return null;
    }
}

