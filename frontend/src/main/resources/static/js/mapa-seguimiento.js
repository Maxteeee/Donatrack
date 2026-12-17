(() => {
    'use strict';
    const mapaElemento = document.getElementById('seguimiento-mapa');
    if (!mapaElemento) return;
    // El mismo mapa sirve al donante y a la entidad beneficiaria: cada página indica de dónde leer los datos.
    const baseUrl = mapaElemento.dataset?.baseUrl || '/donante/mapa-seguimiento';
    // El administrador ve la flota completa y no tiene historial de entregas
    const esAdmin = mapaElemento.dataset?.modo === 'admin';
    const actividad = document.getElementById('seguimiento-actividad');
    const avisos = document.getElementById('seguimiento-avisos');
    const timeline = document.getElementById('seguimiento-timeline');
    const vacio = document.getElementById('seguimiento-historial-vacio');
    const historialError = document.getElementById('seguimiento-historial-error');
    const anteriores = document.getElementById('seguimiento-anteriores');
    const recientes = document.getElementById('seguimiento-recientes');
    const marcadores = new Map();
    const listaFlota = document.getElementById('seguimiento-flota');
    const contadorEnRuta = document.getElementById('seguimiento-contador-en-ruta');
    let camionSeleccionado = null;
    let mapa = null;
    let encuadrado = false;
    let navegacionManual = false;
    let historialAntiguo = false;
    let siguienteCursor = null;
    let temporizador = null;
    let consulta = null;
    let consultaHistorial = null;
    let versionHistorial = 0;
    let fallos = 0;
    let cerrado = false;
    if (typeof L !== 'undefined') {
        // Centro visual inicial; nunca se usa como ubicación de un camión.
        mapa = L.map(mapaElemento).setView([-34.6037, -58.3816], 11);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; OpenStreetMap contributors', maxZoom: 19
        }).addTo(mapa);
        mapa.on('dragstart', () => { navegacionManual = true; });
        mapa.on('zoomstart', event => { if (event.originalEvent) navegacionManual = true; });
    }

    function coordenadas(lat, lon) {
        return typeof lat === 'number' && typeof lon === 'number' && Number.isFinite(lat)
            && Number.isFinite(lon) && Math.abs(lat) <= 90 && Math.abs(lon) <= 180;
    }
    function textoElemento(etiqueta, texto, clase) {
        const elemento = document.createElement(etiqueta);
        elemento.textContent = texto;
        if (clase) elemento.className = clase;
        return elemento;
    }
    function marcar(clave, lat, lon, destino, popup, etiqueta, cantidad = 1) {
        if (!mapa || !coordenadas(lat, lon)) return;
        let marcador = marcadores.get(clave);
        if (!marcador) {
            const icon = L.divIcon({
                html: `<span class="dt-map__marker${destino ? ' dt-map__marker--destino' : ''}"><i class="bi ${destino ? 'bi-geo-alt-fill' : 'bi-truck'}"></i>${cantidad > 1 ? `<b class="dt-map__marker-count">${cantidad}</b>` : ''}</span>`,
                className: '', iconSize: [32, 32], iconAnchor: [16, 16]
            });
            marcador = L.marker([lat, lon], { icon, title: etiqueta }).addTo(mapa);
            marcadores.set(clave, marcador);
        } else marcador.setLatLng([lat, lon]);
        marcador.bindPopup(popup, esAdmin ? { maxWidth: 240, maxHeight: 120, autoPanPadding: [12, 12] } : {});
        return marcador;
    }
    function mostrarMapa(datos) {
        if (esAdmin) { mostrarMapaAdmin(datos); return; }
        const advertencias = [...datos.avisos];
        if (!mapa) advertencias.push('No se pudo cargar el mapa. El historial y los traslados siguen disponibles.');
        const visibles = new Set();
        const limites = [];
        datos.destinos.forEach(destino => {
            if (!coordenadas(destino.latitud, destino.longitud)) {
                advertencias.push(`La entidad ${destino.nombre} no tiene coordenadas disponibles.`);
                return;
            }
            const clave = `entidad:${destino.id}`;
            visibles.add(clave);
            const popup = document.createElement('div');
            popup.append(textoElemento('strong', destino.nombre), textoElemento('p', destino.direccion || ''));
            marcar(clave, destino.latitud, destino.longitud, true, popup, destino.nombre);
            limites.push([destino.latitud, destino.longitud]);
        });
        datos.camiones.forEach(camion => {
            if (!coordenadas(camion.latitud, camion.longitud)) {
                advertencias.push(`El camión ${camion.patente} todavía no tiene ubicación disponible.`);
                return;
            }
            const clave = `camion:${camion.id}`;
            visibles.add(clave);
            const popup = document.createElement('div');
            popup.append(textoElemento('strong', camion.patente));
            camion.donaciones.forEach(donacion => popup.append(textoElemento('p', donacion)));
            const nombres = datos.destinos.filter(d => camion.entidadIds.includes(d.id)).map(d => d.nombre);
            popup.append(textoElemento('p', `Destinos: ${nombres.join(', ')}`));
            marcar(clave, camion.latitud, camion.longitud, false, popup, camion.patente);
            limites.push([camion.latitud, camion.longitud]);
        });
        for (const [clave, marcador] of marcadores) {
            if (!visibles.has(clave)) { marcador.remove(); marcadores.delete(clave); }
        }
        if (mapa && limites.length && !encuadrado && !navegacionManual) {
            mapa.fitBounds(limites, { padding: [24, 24], maxZoom: 14 });
            encuadrado = true;
        }
        actividad.textContent = !datos.logisticaDisponible ? 'El seguimiento de camiones no está disponible temporalmente.'
            : datos.entregasActivas === 0 ? (datos.avisos.length ? 'No hay camiones para mostrar; revisá los avisos del seguimiento.'
                : (esAdmin ? 'No hay entregas en traslado en este momento.' : 'No tenés entregas activas en este momento.'))
            : `${datos.camiones.length} ${datos.camiones.length === 1 ? 'camión' : 'camiones'} ${esAdmin ? 'en traslado' : 'con tus donaciones en traslado'}.`;
        avisos.textContent = advertencias.join(' ');
    }
    function mostrarMapaAdmin(datos) {
        const visibles = new Set();
        const grupos = new Map();
        const limitesDestinos = [];
        const advertencias = [...datos.avisos];
        if (!mapa) advertencias.push('No se pudo cargar el mapa. La lista de camiones sigue disponible.');
        datos.destinos.forEach(destino => {
            if (!coordenadas(destino.latitud, destino.longitud)) return;
            const clave = `entidad:${destino.id}`;
            const popup = document.createElement('div');
            popup.append(textoElemento('strong', destino.nombre), textoElemento('p', destino.direccion || ''));
            marcar(clave, destino.latitud, destino.longitud, true, popup, destino.nombre);
            visibles.add(clave);
            limitesDestinos.push([destino.latitud, destino.longitud]);
        });
        const camiones = [...datos.camiones].sort((a, b) => a.patente.localeCompare(b.patente));
        camiones.forEach(camion => {
            if (!coordenadas(camion.latitud, camion.longitud)) return;
            const clave = `${camion.latitud},${camion.longitud}`;
            if (!grupos.has(clave)) grupos.set(clave, []);
            grupos.get(clave).push(camion);
        });
        const acciones = new Map();
        const limitesCamiones = [];
        if (!camiones.some(c => c.id === camionSeleccionado)) camionSeleccionado = null;
        const detalleNoDisponible = datos.avisos.includes('No se pudo consultar el detalle de las entregas en traslado.');
        grupos.forEach((grupo, posicion) => {
            const clave = `grupo:${posicion}:${grupo.map(c => c.id).sort().join(',')}`;
            const primero = grupo[0];
            const popup = document.createElement('div');
            popup.className = 'dt-map__popup-flota';
            let selector = null;
            if (grupo.length > 1) {
                const etiqueta = textoElemento('label', `${grupo.length} camiones en esta ubicación`);
                selector = document.createElement('select');
                selector.setAttribute('aria-label', 'Seleccionar camión por patente');
                grupo.forEach(camion => {
                    const opcion = textoElemento('option', camion.patente);
                    opcion.value = camion.id;
                    selector.append(opcion);
                });
                etiqueta.append(selector); popup.append(etiqueta);
            }
            const detalle = document.createElement('div');
            popup.append(detalle);
            function seleccionar(id) {
                const camion = grupo.find(c => c.id === id) || primero;
                if (selector) selector.value = camion.id;
                detalle.replaceChildren(textoElemento('strong', camion.patente));
                if (camion.donaciones.length) camion.donaciones.forEach(d => detalle.append(textoElemento('p', d)));
                else detalle.append(textoElemento('p', detalleNoDisponible
                    ? 'Detalle de entregas no disponible' : 'Sin entregas en traslado'));
                const nombres = datos.destinos.filter(d => camion.entidadIds.includes(d.id)).map(d => d.nombre);
                if (nombres.length) detalle.append(textoElemento('p', `Destinos: ${nombres.join(', ')}`));
                const fecha = fechaPosicion(camion.ultimaActualizacion);
                if (fecha) detalle.append(textoElemento('p', `Última posición: ${fecha}`));
            }
            seleccionar(camionSeleccionado);
            selector?.addEventListener('change', () => {
                camionSeleccionado = selector.value;
                seleccionar(selector.value);
                marcador?.getPopup?.()?.update();
            });
            const marcador = marcar(clave, primero.latitud, primero.longitud, false, popup,
                grupo.map(c => c.patente).join(', '), grupo.length);
            // Enter y Espacio abren tanto marcadores individuales como agrupados.
            const elementoMarcador = marcador?.getElement();
            if (elementoMarcador) elementoMarcador.onkeydown = event => {
                if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault(); event.stopPropagation();
                    mapa.stop(); mapa.invalidateSize({ pan: false }); marcador.openPopup();
                    selector?.focus();
                }
            };
            grupo.forEach(camion => acciones.set(camion.id, () => {
                camionSeleccionado = camion.id;
                seleccionar(camion.id);
                navegacionManual = true;
                mapa.stop();
                mapa.invalidateSize({ pan: false });
                mapa.setView([camion.latitud, camion.longitud], Math.max(mapa.getZoom(), 14), { animate: false });
                marcador.openPopup();
            }));
            visibles.add(clave);
            limitesCamiones.push([primero.latitud, primero.longitud]);
        });
        for (const [clave, marcador] of marcadores) {
            if (!visibles.has(clave)) { marcador.remove(); marcadores.delete(clave); }
        }
        const limites = limitesCamiones.length ? limitesCamiones : limitesDestinos;
        if (mapa && limites.length && !encuadrado && !navegacionManual) {
            mapa.fitBounds(limites, { padding: [24, 24], maxZoom: 14, animate: false });
            encuadrado = true;
        }
        if (listaFlota) {
            listaFlota.replaceChildren();
            camiones.forEach(camion => {
                const item = document.createElement('li');
                item.className = 'dt-map__flota-item';
                const ubicable = coordenadas(camion.latitud, camion.longitud);
                if (ubicable && mapa) {
                    const boton = textoElemento('button', camion.patente, 'dt-map__flota-button');
                    boton.type = 'button';
                    boton.setAttribute('aria-label', `Ver ubicación de ${camion.patente}`);
                    boton.addEventListener('click', acciones.get(camion.id));
                    item.append(boton);
                } else item.append(textoElemento('strong', camion.patente));
                item.append(textoElemento('span', ubicable ? 'Ubicación disponible' : 'Sin ubicación disponible'));
                const fecha = fechaPosicion(camion.ultimaActualizacion);
                if (fecha) item.append(textoElemento('span', `Última posición: ${fecha}`, 'dt-map__flota-time'));
                listaFlota.append(item);
            });
            if (!camiones.length) listaFlota.append(textoElemento('li', datos.logisticaDisponible
                ? 'No hay camiones en ruta.' : 'No se pudo consultar la flota.'));
        }
        const ubicados = camiones.filter(c => coordenadas(c.latitud, c.longitud)).length;
        actividad.textContent = !datos.logisticaDisponible ? 'El seguimiento de camiones no está disponible temporalmente.'
            : `${camiones.length} ${camiones.length === 1 ? 'camión' : 'camiones'} en ruta · ${ubicados} con ubicación · ${camiones.length - ubicados} sin ubicación`;
        if (contadorEnRuta) contadorEnRuta.textContent = datos.logisticaDisponible ? String(camiones.length) : '—';
        avisos.textContent = advertencias.join(' ');
    }
    function fechaPosicion(valor) {
        if (!valor) return null;
        const fecha = new Date(valor);
        return Number.isNaN(fecha.getTime()) ? null : new Intl.DateTimeFormat('es-AR', {
            dateStyle: 'short', timeStyle: 'short', timeZone: 'America/Argentina/Buenos_Aires'
        }).format(fecha);
    }
    function mostrarHistorial(pagina) {
        if (!pagina || !timeline) return;
        timeline.replaceChildren();
        pagina.eventos.forEach(evento => {
            const item = textoElemento('div', '', 'dt-timeline__item');
            const contenido = textoElemento('div', '', 'dt-timeline__content');
            contenido.append(textoElemento('span', evento.hora, 'dt-timeline__time'),
                textoElemento('p', evento.descripcion, 'dt-timeline__text'));
            item.append(textoElemento('div', '', 'dt-timeline__dot'), contenido);
            timeline.append(item);
        });
        vacio.hidden = pagina.eventos.length !== 0;
        siguientes(pagina);
    }
    function siguientes(pagina) {
        siguienteCursor = pagina.siguienteCursor;
        anteriores.hidden = !pagina.hayMas;
        recientes.hidden = !historialAntiguo;
    }
    async function obtenerJSON(url, signal) {
        const respuesta = await fetch(url, { signal, headers: { Accept: 'application/json' }, cache: 'no-store' });
        if (!respuesta.ok) throw new Error('No se pudo consultar el seguimiento');
        return respuesta.json();
    }
    function programar() {
        clearTimeout(temporizador);
        if (!cerrado && !document.hidden) temporizador = setTimeout(actualizar, Math.min(60000, 10000 * 2 ** fallos));
    }
    async function actualizar() {
        if (cerrado || document.hidden || consulta) return;
        const controlador = new AbortController();
        consulta = controlador;
        const version = versionHistorial;
        try {
            const datos = await obtenerJSON(`${baseUrl}/datos?incluirEventos=${!esAdmin && !historialAntiguo}`, controlador.signal);
            mostrarMapa(datos);
            if (!historialAntiguo && version === versionHistorial) mostrarHistorial(datos.historial);
            fallos = 0;
        } catch (error) {
            if (error.name !== 'AbortError') {
                fallos = Math.min(fallos + 1, 3);
                actividad.textContent = 'Seguimiento sin actualizar. Se conserva la última información disponible.';
                avisos.textContent = 'No se pudo actualizar el seguimiento. Se reintentará automáticamente.';
            }
        } finally {
            if (consulta === controlador) consulta = null;
            programar();
        }
    }
    async function cambiarPagina(cursor) {
        if (consultaHistorial || cerrado) return;
        versionHistorial++;
        const controlador = new AbortController();
        consultaHistorial = controlador;
        anteriores.disabled = recientes.disabled = true;
        historialError.textContent = '';
        try {
            const pagina = await obtenerJSON(`${baseUrl}/eventos`
                + (cursor ? `?cursor=${encodeURIComponent(cursor)}` : ''), controlador.signal);
            historialAntiguo = Boolean(cursor);
            mostrarHistorial(pagina);
        } catch (error) {
            if (error.name !== 'AbortError') historialError.textContent = 'No se pudo cargar esa página del historial.';
        } finally {
            if (consultaHistorial === controlador) consultaHistorial = null;
            anteriores.disabled = recientes.disabled = false;
        }
    }
    anteriores?.addEventListener('click', () => cambiarPagina(siguienteCursor));
    recientes?.addEventListener('click', () => cambiarPagina(null));
    document.addEventListener('visibilitychange', () => {
        clearTimeout(temporizador);
        if (document.hidden) { consulta?.abort(); consultaHistorial?.abort(); }
        else if (!consulta) actualizar();
    });
    window.addEventListener('pagehide', () => {
        cerrado = true;
        clearTimeout(temporizador);
        consulta?.abort(); consultaHistorial?.abort();
    });
    window.addEventListener('pageshow', event => {
        if (event.persisted) { cerrado = false; actualizar(); }
    });
    if (window.donaTrackSeguimiento) {
        mostrarMapa(window.donaTrackSeguimiento);
        mostrarHistorial(window.donaTrackSeguimiento.historial);
    }
    programar();
})();
