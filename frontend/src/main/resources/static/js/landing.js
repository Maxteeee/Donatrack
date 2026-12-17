function initCarousel(carousel) {
    var track = carousel.querySelector('[data-carousel-track]');
    var prev = carousel.querySelector('[data-carousel-prev]');
    var next = carousel.querySelector('[data-carousel-next]');
    if (!track || !prev || !next) return;

    function paso() {
        var item = track.querySelector('.dt-carousel__item');
        if (!item) return track.clientWidth;
        var gap = parseFloat(getComputedStyle(track).columnGap) || 0;
        // avanza de a una vista completa (cantidad de cards visibles)
        var visibles = Math.max(1, Math.floor((track.clientWidth + gap) / (item.offsetWidth + gap)));
        return visibles * (item.offsetWidth + gap);
    }

    function actualizar() {
        var maximo = track.scrollWidth - track.clientWidth;
        // si todo entra en pantalla no se muestran las flechas
        carousel.classList.toggle('dt-carousel--static', maximo <= 1);
        prev.disabled = track.scrollLeft <= 1;
        next.disabled = track.scrollLeft >= maximo - 1;
    }

    prev.addEventListener('click', function () {
        track.scrollBy({ left: -paso() });
    });
    next.addEventListener('click', function () {
        track.scrollBy({ left: paso() });
    });
    track.addEventListener('scroll', actualizar, { passive: true });
    window.addEventListener('resize', actualizar);
    actualizar();
}

var TABS_LEGALES = {
    terminos: '#tabTerminos',
    privacidad: '#tabPrivacidad',
    donaciones: '#tabDonaciones'
};

function initTabsLegales() {
    var nav = document.querySelector('.dt-landing-legal__nav');
    if (!nav) return;

    function abrirDesdeHash(desplazar) {
        var objetivo = TABS_LEGALES[window.location.hash.replace('#', '')];
        if (!objetivo) return;
        var boton = nav.querySelector('[data-bs-target="' + objetivo + '"]');
        if (!boton) return;
        bootstrap.Tab.getOrCreateInstance(boton).show();
        if (desplazar) {
            document.querySelector('.dt-landing-legal').scrollIntoView();
        }
    }

    nav.querySelectorAll('[data-bs-toggle="tab"]').forEach(function (boton) {
        boton.addEventListener('shown.bs.tab', function () {
            var destino = boton.getAttribute('data-bs-target');
            var clave = Object.keys(TABS_LEGALES).find(function (k) { return TABS_LEGALES[k] === destino; });
            if (clave) history.replaceState(null, '', '#' + clave);
        });
    });

    window.addEventListener('hashchange', function () { abrirDesdeHash(true); });
    abrirDesdeHash(false);
}

document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-carousel]').forEach(initCarousel);
    initTabsLegales();

    initMapaEntregas();
});

function initMapaEntregas() {
    const contenedor = document.getElementById('dt-landing-map');
    if (!contenedor) return;
    const panel = document.getElementById('dt-mapa-panel');
    const estado = document.getElementById('dt-mapa-estado');
    const datos = window.donaTrackEntregasMapa || { destinos: [], disponible: false, sinUbicacion: 0 };
    function texto(tag, contenido, clase) {
        const nodo = document.createElement(tag);
        nodo.textContent = contenido;
        if (clase) nodo.className = clase;
        return nodo;
    }
    function boton(contenido, accion) {
        const nodo = texto('button', contenido, 'btn btn-outline-secondary btn-sm');
        nodo.type = 'button'; nodo.addEventListener('click', accion); return nodo;
    }
    estado.textContent = !datos.disponible ? 'No pudimos cargar las entregas. Intentá recargar la página.'
        : !datos.destinos.length ? 'Todavía no hay entregas confirmadas con ubicación para mostrar.' : '';
    if (datos.sinUbicacion) estado.textContent += datos.sinUbicacion === 1
        ? ' 1 entrega no pudo ubicarse en el mapa.' : ` ${datos.sinUbicacion} entregas no pudieron ubicarse en el mapa.`;
    if (typeof L === 'undefined') {
        estado.textContent += ' No se pudo cargar el mapa. Intentá recargar la página.';
        return;
    }
    const mapa = L.map(contenedor, { center: [-38.33, -63.61], zoom: 4, scrollWheelZoom: false });
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors'
    }).addTo(mapa);
    let seleccionado = null;
    function seleccionar(marcador) {
        if (seleccionado) {
            seleccionado.setOpacity(1);
            seleccionado.getElement()?.classList.remove('dt-mapa-marcador-seleccionado');
        }
        seleccionado = marcador;
        if (marcador) {
            marcador.setOpacity(0.7);
            marcador.getElement()?.classList.add('dt-mapa-marcador-seleccionado');
        }
    }
    function cerrar() {
        const anterior = seleccionado;
        seleccionar(null);
        panel.replaceChildren(texto('p', 'Seleccioná un marcador para ver las donaciones entregadas'));
        anterior?.getElement()?.focus();
    }
    const unidades = { KILOGRAMOS: 'kg', GRAMOS: 'g', UNIDADES: 'unidades', LITROS: 'litros' };
    function mostrar(destino, marcador, opciones, reenfocarSelector = false) {
        seleccionar(marcador);
        panel.replaceChildren(boton('Cerrar detalle', cerrar));
        if (opciones.length > 1) {
            const etiqueta = texto('label', 'Entidades en esta ubicación');
            etiqueta.htmlFor = 'dt-mapa-entidad';
            const selector = document.createElement('select');
            selector.id = 'dt-mapa-entidad'; selector.className = 'form-select';
            opciones.forEach((opcion, indice) => {
                const item = texto('option', opcion.entidad); item.value = String(indice);
                item.selected = opcion === destino; selector.append(item);
            });
            selector.addEventListener('change', () => mostrar(opciones[Number(selector.value)], marcador, opciones, true));
            panel.append(etiqueta, selector);
        }
        const titulo = texto('h3', destino.entidad); titulo.id = 'dt-mapa-titulo';
        panel.append(titulo, texto('p', destino.direccion || 'Dirección no disponible'));
        const cantidad = destino.entregas.reduce((total, entrega) => total + entrega.cantidadDonaciones, 0);
        panel.append(texto('p', `${destino.entregas.length} ${destino.entregas.length === 1 ? 'entrega' : 'entregas'} · ${cantidad} ${cantidad === 1 ? 'donación' : 'donaciones'}`));
        destino.entregas.forEach(entrega => {
            const seccion = document.createElement('section');
            seccion.className = 'dt-mapa-entrega';
            seccion.append(texto('h4', `Entrega #${entrega.id}`), texto('p', `${entrega.cantidadDonaciones} ${entrega.cantidadDonaciones === 1 ? 'donación' : 'donaciones'}`));
            entrega.donaciones.forEach(donacion => {
                seccion.append(texto('h5', `Donación #${donacion.id}`));
                const lista = document.createElement('ul');
                donacion.bienes.forEach(bien => {
                    const item = document.createElement('li');
                    item.append(texto('strong', bien.nombre), texto('p', bien.descripcion || ''),
                        texto('p', `${bien.cantidad == null ? 'Cantidad no disponible' : new Intl.NumberFormat('es-AR').format(bien.cantidad)} ${unidades[bien.unidad] || bien.unidad || ''}`));
                    lista.append(item);
                });
                seccion.append(lista);
            });
            if (!entrega.detalleDisponible) seccion.append(texto('p', 'Detalle de donaciones no disponible'));
            const fotos = document.createElement('div'); fotos.className = 'dt-mapa-fotos';
            entrega.fotos.forEach((url, indice) => {
                // Admitir URLs de imágenes HTTP(S) y rutas locales al mismo origen.
                let direccion;
                try { direccion = new URL(url, window.location.href); } catch { return; }
                if (!['http:', 'https:'].includes(direccion.protocol)) return;
                const imagen = document.createElement('img');
                imagen.alt = `Entrega #${entrega.id} a ${destino.entidad}, foto ${indice + 1}`;
                imagen.loading = 'lazy';
                imagen.addEventListener('error', () => imagen.replaceWith(texto('span', 'Foto no disponible')));
                imagen.src = direccion.href;
                fotos.append(imagen);
            });
            seccion.append(fotos); panel.append(seccion);
        });
        panel.focus({ preventScroll: true });
        if (reenfocarSelector) document.getElementById('dt-mapa-entidad')?.focus({ preventScroll: true });
    }
    // Un punto puede contener varias entidades; el selector evita ocultar marcadores superpuestos.
    const puntos = new Map();
    datos.destinos.forEach(destino => {
        if (!Number.isFinite(destino.latitud) || !Number.isFinite(destino.longitud)
            || Math.abs(destino.latitud) > 90 || Math.abs(destino.longitud) > 180) return;
        const clave = `${destino.latitud},${destino.longitud}`;
        if (!puntos.has(clave)) puntos.set(clave, []);
        puntos.get(clave).push(destino);
    });
    const limites = [];
    puntos.forEach(opciones => {
        const primero = opciones[0];
        const posicion = [primero.latitud, primero.longitud];
        const marcador = L.marker(posicion, { keyboard: true, title: opciones.map(d => d.entidad).join(', '),
            alt: 'Ver donaciones entregadas en esta ubicación' }).addTo(mapa);
        marcador.on('click', () => mostrar(primero, marcador, opciones));
        marcador.getElement()?.addEventListener('keydown', event => {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                event.stopPropagation();
                mostrar(primero, marcador, opciones);
            }
        });
        limites.push(posicion);
    });
    if (limites.length) mapa.fitBounds(limites, { padding: [24, 24], maxZoom: 14 });
}
