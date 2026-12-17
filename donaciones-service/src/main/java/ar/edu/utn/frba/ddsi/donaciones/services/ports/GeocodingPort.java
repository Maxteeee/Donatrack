package ar.edu.utn.frba.ddsi.donaciones.services.ports;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;

public interface GeocodingPort {
    Coordenadas geocodificar(DireccionDTO direccion);

    record Coordenadas(Double latitud, Double longitud) {}
}
