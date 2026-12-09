package com.apqrs.service;

import com.apqrs.model.Cita;
import com.apqrs.model.Pqrs;
import com.apqrs.model.Usuario;
import com.apqrs.repository.CitaRepository;
import com.apqrs.repository.PqrsRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AvisoResidenteServiceTest {

    private final CitaRepository citas = mock(CitaRepository.class);
    private final PqrsRepository pqrs = mock(PqrsRepository.class);
    private final AvisoResidenteService servicio = new AvisoResidenteService(pqrs, citas);

    private Usuario residente() {
        Usuario u = new Usuario();
        u.setIdUsuario(7);
        return u;
    }

    @Test
    void avisaDeUnaCitaCanceladaPorAdministracionYDeUnaPqrsRespondida() {
        Cita cancelada = new Cita();
        cancelada.setFecha(LocalDate.now().plusDays(5));
        cancelada.setHora(LocalTime.of(9, 0));
        cancelada.setCancelada(true);
        cancelada.setNotificadaResidente(false);
        cancelada.setFechaRespuesta(LocalDateTime.now());

        Pqrs respondida = new Pqrs();
        respondida.setIdPqrs(3);
        respondida.setAsunto("Ruido nocturno");
        respondida.setRespuesta("Ya hablamos con el vecino.");
        respondida.setFechaRespuesta(LocalDateTime.now().minusDays(1));

        when(citas.findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(7)).thenReturn(List.of(cancelada));
        when(pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(7)).thenReturn(List.of(respondida));

        List<AvisoResidenteService.Aviso> avisos = servicio.avisosDe(residente());

        assertThat(avisos).hasSize(2);
        assertThat(avisos).extracting(AvisoResidenteService.Aviso::getTitulo)
                .containsExactlyInAnyOrder("Cita cancelada por administración", "Tu PQRS fue respondida");
    }

    @Test
    void noAvisaDeRespuestasAntiguasNiDeCitasYaVistas() {
        Pqrs vieja = new Pqrs();
        vieja.setIdPqrs(1);
        vieja.setAsunto("Antigua");
        vieja.setRespuesta("Listo.");
        vieja.setFechaRespuesta(LocalDateTime.now().minusDays(30));

        Cita vista = new Cita();
        vista.setFecha(LocalDate.now().plusDays(20));
        vista.setHora(LocalTime.of(10, 0));
        vista.setNotificadaResidente(true);

        when(citas.findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(7)).thenReturn(List.of(vista));
        when(pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(7)).thenReturn(List.of(vieja));

        assertThat(servicio.avisosDe(residente())).isEmpty();
    }
}
