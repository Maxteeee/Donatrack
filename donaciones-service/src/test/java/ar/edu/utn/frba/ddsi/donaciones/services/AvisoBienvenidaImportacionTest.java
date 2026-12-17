package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AvisoBienvenidaImportacionTest {

    @Test
    void leEnviaAlDonanteSuCorreoLaContrasenaTemporalYComoCambiarla() {
        var notificaciones = mock(NotificacionesPort.class);
        var donantes = mock(DonanteRepository.class);
        var donante = mock(Donante.class);
        when(donantes.getReferenceById(7L)).thenReturn(donante);
        var fila = new ImportacionFila();
        fila.setDonanteId(7L);
        fila.setNombre("Ana Pérez");
        fila.setEmail("ana@ejemplo.com");

        new AvisoBienvenidaImportacion(notificaciones, donantes, "Temporal2026").enviar(fila);

        var contenido = ArgumentCaptor.forClass(ContenidoNotificacionDTO.class);
        verify(notificaciones).enviarNotificacion(same(donante), contenido.capture());
        assertEquals(TipoNotificacion.BIENVENIDA, contenido.getValue().tipo());
        assertEquals(AvisoBienvenidaImportacion.TITULO, contenido.getValue().titulo());
        assertNotNull(contenido.getValue().fechaEmision());
        String mensaje = contenido.getValue().mensaje();
        assertTrue(mensaje.contains("Ana Pérez"));
        assertTrue(mensaje.contains("ana@ejemplo.com"));
        assertTrue(mensaje.contains("Temporal2026"));
        assertTrue(mensaje.contains("Cambiar contraseña"));
    }
}
