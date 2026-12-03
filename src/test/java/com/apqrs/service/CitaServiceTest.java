package com.apqrs.service;

import com.apqrs.entity.*;
import com.apqrs.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/** Reglas del nuevo flujo: el residente agenda dentro de la disponibilidad que define el administrador. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CitaServiceTest {

    @Mock CitaRepository citas;
    @Mock ConfiguracionAgendaRepository configuracion;
    @Mock TipoCitaRepository tiposCita;
    @Mock PqrsRepository pqrs;
    @Mock SeguimientoRepository seguimientos;
    @Mock NotificacionService notificaciones;

    CitaService servicio;
    Usuario residente;
    LocalDate lunes;

    @BeforeEach
    void preparar() {
        servicio = new CitaService(citas, configuracion, tiposCita, pqrs, seguimientos, notificaciones);
        // Disponibilidad por defecto: lunes a sábado, 08:00 a 17:00, cupos de 30 minutos.
        when(configuracion.findById(ConfiguracionAgenda.ID_UNICO)).thenReturn(Optional.of(new ConfiguracionAgenda()));
        TipoCita tipo = new TipoCita();
        tipo.setIdTipoCita(1);
        tipo.setNombre("General");
        when(tiposCita.findById(1)).thenReturn(Optional.of(tipo));
        when(citas.saveAndFlush(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

        residente = new Usuario();
        residente.setIdUsuario(7);
        residente.setNombre("Ana");
        residente.setApellido("Pérez");

        lunes = LocalDate.now().plusDays(3);
        while (lunes.getDayOfWeek() != DayOfWeek.MONDAY) {
            lunes = lunes.plusDays(1);
        }
    }

    @Test
    void agendaUnCupoLibreYAvisaAAdministracion() {
        Cita c = servicio.agendar(residente, lunes, LocalTime.of(9, 0), 1, "Consulta sobre la cuota", null);

        assertThat(c.getUsuario()).isSameAs(residente);
        assertThat(c.isConfirmada()).isTrue();
        assertThat(c.isNotificadaResidente()).isTrue(); // la agendó él mismo: no necesita aviso
        verify(notificaciones).crearParaAdmin(eq("Cita agendada"), anyString(), eq(TipoNotificacion.CITA), any(Cita.class), isNull());
    }

    @Test
    void rechazaUnCupoYaOcupado() {
        when(citas.existsByFechaAndHoraAndCanceladaFalse(lunes, LocalTime.of(9, 0))).thenReturn(true);

        assertThatThrownBy(() -> servicio.agendar(residente, lunes, LocalTime.of(9, 0), 1, "Motivo", null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("tomado");
    }

    @Test
    void rechazaUnDiaQueAdministracionNoAtiende() {
        LocalDate domingo = lunes.plusDays(6);

        assertThatThrownBy(() -> servicio.agendar(residente, domingo, LocalTime.of(9, 0), 1, "Motivo", null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no atiende");
    }

    @Test
    void rechazaUnaHoraFueraDelHorarioDeAtencion() {
        assertThatThrownBy(() -> servicio.agendar(residente, lunes, LocalTime.of(22, 0), 1, "Motivo", null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("horario de atención");
    }

    @Test
    void rechazaUnaFechaPasada() {
        assertThatThrownBy(() -> servicio.agendar(residente, LocalDate.now().minusDays(1), LocalTime.of(9, 0), 1, "Motivo", null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("pasó");
    }

    @Test
    void soloPermiteUnaCitaActivaPorDia() {
        when(citas.existsByUsuarioIdUsuarioAndFechaAndCanceladaFalse(7, lunes)).thenReturn(true);

        assertThatThrownBy(() -> servicio.agendar(residente, lunes, LocalTime.of(9, 0), 1, "Motivo", null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Ya tienes una cita");
    }

    @Test
    void unResidenteNoPuedeCancelarLaCitaDeOtro() {
        Usuario otro = new Usuario();
        otro.setIdUsuario(99);
        Cita ajena = new Cita();
        ajena.setIdCitas(5);
        ajena.setUsuario(otro);
        ajena.setFecha(lunes);
        ajena.setHora(LocalTime.of(9, 0));
        when(citas.findById(5)).thenReturn(Optional.of(ajena));

        assertThatThrownBy(() -> servicio.cancelarPorResidente(residente, 5))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no te pertenece");
    }
}
