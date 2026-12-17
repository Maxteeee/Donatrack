const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');
const script = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/mapa-seguimiento.js'), 'utf8');

class Elemento {
    constructor() { this.children = []; this.listeners = {}; this.hidden = false; }
    append(...children) { this.children.push(...children); }
    replaceChildren(...children) { this.children = children; }
    addEventListener(name, fn) { this.listeners[name] = fn; }
    setAttribute(name, value) { this[name] = value; }
    focus() { this.focused = true; }
}
function datos(camiones = ['a', 'b']) {
    return {
        camiones: camiones.map(id => ({ id, patente: id, donaciones: ['Donación propia'], entidadIds: [1],
            latitud: -34.6, longitud: -58.4, ultimaActualizacion: '2026-01-01T00:00:00Z' })),
        destinos: camiones.length ? [{ id: 1, nombre: 'Comedor', direccion: 'Calle', latitud: -34.7, longitud: -58.5 }] : [],
        entregasActivas: camiones.length, logisticaDisponible: true, avisos: [],
        historial: { eventos: [{ hora: '09/10/2026 22:00', descripcion: 'Entrega confirmada' }], hayMas: true, siguienteCursor: 'anterior' }
    };
}
function entorno(inicial = datos(), conMapa = true, modo = 'donante') {
    const ids = ['mapa', 'actividad', 'avisos', 'timeline', 'historial-vacio', 'historial-error', 'anteriores', 'recientes', 'flota', 'contador-en-ruta'];
    const elementos = Object.fromEntries(ids.map(id => ['seguimiento-' + id, new Elemento()]));
    elementos['seguimiento-mapa'].dataset = { modo, baseUrl: modo === 'admin' ? '/admin/logistica/mapa' : '/donante/mapa-seguimiento' };
    const docListeners = {}, windowListeners = {}, timers = new Map(), markers = [];
    let timerId = 0;
    const cola = [], llamadas = [];
    const document = { hidden: false, getElementById: id => elementos[id], createElement: () => new Elemento(),
        addEventListener: (name, fn) => { docListeners[name] = fn; } };
    const window = { donaTrackSeguimiento: inicial, addEventListener: (name, fn) => { windowListeners[name] = fn; } };
    const mapa = { stop() {}, invalidateSize() {}, setView(posicion) { this.posicion = posicion; return this; }, fitBounds(limites) { this.limites = limites; }, on(name, fn) { this[name] = fn; }, getZoom: () => 11 };
    const L = { map: () => mapa, tileLayer: () => ({ addTo() {} }), divIcon: value => value,
        marker: (latlng, options) => {
            const elemento = new Elemento();
            const marker = { getElement: () => elemento, latlng, options, removed: false, addTo() { return this; },
                setLatLng(value) { this.latlng = value; }, bindPopup(value) { this.popup = value; },
                remove() { this.removed = true; }, openPopup() { this.abierto = true; } };
            markers.push(marker); return marker;
        } };
    const context = { document, window, AbortController, Intl, Date, Map, Set, console,
        setTimeout: (fn, delay) => { const id = ++timerId; timers.set(id, { fn, delay }); return id; },
        clearTimeout: id => timers.delete(id),
        fetch: (url, options) => {
            llamadas.push({ url, signal: options.signal });
            const siguiente = cola.shift();
            assert.ok(siguiente, 'Toda consulta debe estar prevista por la prueba');
            return siguiente(options.signal);
        } };
    if (conMapa) context.L = L;
    vm.runInNewContext(script, context);
    return { mapa, document, elementos, cola, llamadas, markers, timers, docListeners, windowListeners,
        activos: () => markers.filter(m => !m.removed),
        responder: body => cola.push(() => Promise.resolve({ ok: true, json: async () => body })),
        fallar: () => cola.push(() => Promise.resolve({ ok: false })),
        refrescar: async () => { const [id, timer] = timers.entries().next().value; timers.delete(id); await timer.fn(); },
        click: nombre => elementos['seguimiento-' + nombre].listeners.click() };
}

test('varios camiones comparten destino y se retiran al entregar sin borrar el historial', async () => {
    const e = entorno();
    assert.equal(e.activos().length, 3);
    e.responder(datos(['b'])); await e.refrescar();
    assert.equal(e.activos().length, 2);
    e.responder(datos([])); await e.refrescar();
    assert.equal(e.activos().length, 0);
    assert.match(e.elementos['seguimiento-actividad'].textContent, /No tenés entregas activas/);
    assert.equal(e.elementos['seguimiento-timeline'].children.length, 1);
});

test('sin GPS mantiene actividad y destino, sin inventar una posición de camión', () => {
    const inicial = datos(['a']); inicial.camiones[0].latitud = null;
    const e = entorno(inicial);
    assert.equal(e.activos().length, 1);
    assert.match(e.elementos['seguimiento-avisos'].textContent, /todavía no tiene ubicación disponible/);
    assert.doesNotMatch(e.elementos['seguimiento-actividad'].textContent, /No tenés/);
});

test('el historial anterior permanece mientras el mapa se actualiza y puede volver a recientes', async () => {
    const e = entorno();
    e.responder({ eventos: [{ hora: 'Anterior', descripcion: 'Inicio anterior' }], hayMas: false, siguienteCursor: null });
    await e.click('anteriores');
    assert.equal(e.elementos['seguimiento-recientes'].hidden, false);
    e.responder({ ...datos(['b']), historial: null }); await e.refrescar();
    assert.match(e.llamadas.at(-1).url, /incluirEventos=false/);
    assert.equal(e.elementos['seguimiento-timeline'].children[0].children[1].children[1].textContent, 'Inicio anterior');
    e.responder(datos().historial); await e.click('recientes');
    assert.equal(e.elementos['seguimiento-recientes'].hidden, true);
});

test('error HTTP conserva último dato rotulado y recupera el intervalo normal tras éxito', async () => {
    const e = entorno();
    e.fallar(); await e.refrescar();
    assert.equal(e.activos().length, 3);
    assert.match(e.elementos['seguimiento-actividad'].textContent, /sin actualizar/);
    assert.equal([...e.timers.values()][0].delay, 20000);
    e.responder(datos(['a'])); await e.refrescar();
    assert.equal([...e.timers.values()][0].delay, 10000);
    e.responder({ ...datos([]), logisticaDisponible: false, avisos: ['Logística no disponible'] });
    await e.refrescar();
    assert.equal(e.activos().length, 0);
    assert.match(e.elementos['seguimiento-actividad'].textContent, /no está disponible/);
});

test('no superpone consultas, aborta al ocultar la pestaña y deja de consultar al salir', async () => {
    const e = entorno();
    e.cola.push(signal => new Promise((resolve, reject) => {
        signal.addEventListener('abort', () => reject(Object.assign(new Error(), { name: 'AbortError' })));
    }));
    const fn = [...e.timers.values()][0].fn;
    const pendiente = fn(); await fn();
    assert.equal(e.llamadas.length, 1);
    e.document.hidden = true; e.docListeners.visibilitychange(); await pendiente;
    assert.equal(e.llamadas[0].signal.aborted, true);
    assert.equal(e.timers.size, 0);
    e.document.hidden = false; e.responder(datos()); e.docListeners.visibilitychange();
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(e.llamadas.length, 2);
    e.windowListeners.pagehide();
    assert.equal(e.timers.size, 0);
});

test('si Leaflet no carga informa el problema y conserva el historial', () => {
    const e = entorno(datos(), false);
    assert.match(e.elementos['seguimiento-avisos'].textContent, /No se pudo cargar el mapa/);
    assert.equal(e.elementos['seguimiento-timeline'].children.length, 1);
});

function contenido(nodo) { return (nodo.textContent || '') + nodo.children.map(contenido).join(' '); }
function admin(camiones = ['a', 'b', 'c', 'd']) { const d = datos(camiones); d.entregasActivas = 0; return d; }

test('admin muestra cuatro camiones en ruta aunque no haya entregas y agrupa ubicaciones exactas', () => {
    const inicial = admin(); inicial.camiones[2].latitud = -35; inicial.camiones[3].latitud = null;
    inicial.camiones.forEach(c => { c.donaciones = []; });
    const e = entorno(inicial, true, 'admin');
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '4');
    assert.match(e.elementos['seguimiento-actividad'].textContent, /4 camiones en ruta · 3 con ubicación · 1 sin ubicación/);
    assert.equal(e.elementos['seguimiento-flota'].children.length, 4);
    assert.match(contenido(e.elementos['seguimiento-flota'].children[3]), /Sin ubicación disponible/);
    assert.equal(e.activos().length, 3); // dos puntos de camiones y un destino
    const grupo = e.activos().find(m => m.options.title === 'a, b');
    assert.match(grupo.options.icon.html, /marker-count.*2/);
    const selector = grupo.popup.children[0].children[0];
    selector.value = 'b'; selector.listeners.change();
    assert.equal(grupo.popup.children[1].children[0].textContent, 'b');
    assert.match(contenido(grupo.popup), /Sin entregas en traslado/);
    e.elementos['seguimiento-flota'].children[1].children[0].listeners.click();
    assert.equal(grupo.abierto, true);
    assert.deepEqual(Array.from(e.mapa.posicion), [-34.6, -58.4]);
    grupo.getElement().onkeydown({ key: 'Enter', preventDefault() {}, stopPropagation() {} });
    assert.equal(selector.focused, true);
    assert.equal(e.mapa.limites.length, 2); // encuadre de camiones, sin incluir destinos
});

test('admin refresca grupos, lista y contador cuando se asignan o quitan rutas', async () => {
    const e = entorno(admin(), true, 'admin');
    e.responder(admin(['b'])); await e.refrescar();
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '1');
    assert.equal(e.elementos['seguimiento-flota'].children.length, 1);
    assert.equal(e.activos().length, 2);
    assert.equal(e.activos().some(m => m.options.title === 'a, b, c, d'), false);
    e.responder(admin(['b', 'e'])); await e.refrescar();
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '2');
    e.responder(admin([])); await e.refrescar();
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '0');
    assert.equal(e.activos().length, 0);
    assert.match(contenido(e.elementos['seguimiento-flota']), /No hay camiones en ruta/);
});

test('admin valida coordenadas, usa destinos de respaldo y respeta navegación manual', async () => {
    const inicial = admin(['a', 'b']); inicial.camiones[0].latitud = 91; inicial.camiones[1].longitud = Infinity;
    const e = entorno(inicial, true, 'admin');
    assert.equal(e.activos().length, 1);
    assert.match(e.elementos['seguimiento-actividad'].textContent, /0 con ubicación · 2 sin ubicación/);
    assert.deepEqual(Array.from(e.mapa.limites[0]), [-34.7, -58.5]);
    const sinPuntos = admin(['a']); sinPuntos.camiones[0].latitud = null; sinPuntos.destinos = [];
    const manual = entorno(sinPuntos, true, 'admin'); manual.mapa.dragstart();
    manual.responder(admin(['a'])); await manual.refrescar();
    assert.equal(manual.mapa.limites, undefined);
});

test('admin conserva datos en error HTTP y diferencia errores de detalle y flota', async () => {
    const inicial = admin(['a']); inicial.camiones[0].donaciones = [];
    inicial.avisos = ['No se pudo consultar el detalle de las entregas en traslado.'];
    const e = entorno(inicial, true, 'admin');
    const camion = e.activos().find(m => m.options.title === 'a');
    assert.match(contenido(camion.popup), /Detalle de entregas no disponible/);
    e.fallar(); await e.refrescar();
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '1');
    assert.match(e.elementos['seguimiento-actividad'].textContent, /sin actualizar/);
    e.responder({ ...admin([]), logisticaDisponible: false }); await e.refrescar();
    assert.equal(e.elementos['seguimiento-contador-en-ruta'].textContent, '—');
    assert.match(contenido(e.elementos['seguimiento-flota']), /No se pudo consultar la flota/);
});

test('admin conserva lista y fecha de última posición si Leaflet no carga', () => {
    const e = entorno(admin(['a']), false, 'admin');
    assert.equal(e.elementos['seguimiento-flota'].children.length, 1);
    assert.match(contenido(e.elementos['seguimiento-flota']), /Ubicación disponible/);
    assert.match(contenido(e.elementos['seguimiento-flota']), /Última posición:/);
    assert.match(e.elementos['seguimiento-avisos'].textContent, /No se pudo cargar el mapa/);
});
