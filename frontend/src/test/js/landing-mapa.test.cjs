const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
class Elemento {
    constructor(tag = 'div') { this.tag = tag; this.children = []; this.listeners = {}; this.textContent = ''; this.classList = { add() {}, remove() {} }; }
    append(...nodes) { this.children.push(...nodes); }
    replaceChildren(...nodes) { this.children = nodes; }
    replaceWith(node) { this.replacement = node; }
    addEventListener(name, fn) { this.listeners[name] = fn; }
    focus() { this.focused = true; }
}
function texto(nodo) { return nodo.textContent + nodo.children.map(texto).join(' '); }
function buscar(nodo, tag) { return [...(nodo.tag === tag ? [nodo] : []), ...nodo.children.flatMap(n => buscar(n, tag))]; }
function destino(id = 7, latitud = -34) {
    return { entidadId: id, entidad: `Entidad <${id}>`, direccion: 'Calle <script>', latitud, longitud: -58,
        entregas: [{ id: '1', cantidadDonaciones: 1, detalleDisponible: true, fotos: ['https://example.test/foto.jpg', 'javascript:alert(1)'],
            donaciones: [{ id: 10, bienes: [{ nombre: '<img onerror=alert(1)>', descripcion: 'Arroz & integral', cantidad: 2.5, unidad: 'KILOGRAMOS' }] }] }] };
}
function entorno(datos, conLeaflet = true) {
    const panel = new Elemento(), estado = new Elemento(), mapa = new Elemento();
    const elements = { 'dt-mapa-panel': panel, 'dt-mapa-estado': estado, 'dt-landing-map': mapa };
    const markers = []; let bounds;
    const L = { map: () => ({ fitBounds(value) { bounds = value; } }), tileLayer: () => ({ addTo() {} }),
        marker: (pos, options) => {
            const element = new Elemento();
            const marker = { pos, options, listeners: {}, addTo() { markers.push(this); return this; },
                on(name, fn) { this.listeners[name] = fn; }, getElement: () => element, setOpacity(value) { this.opacity = value; } };
            return marker;
        } };
    const context = { document: { getElementById: id => elements[id], createElement: tag => new Elemento(tag), addEventListener() {} },
        window: { donaTrackEntregasMapa: datos, location: { href: 'https://example.test/' } }, Intl, URL, Map };
    if (conLeaflet) context.L = L;
    vm.createContext(context);
    vm.runInContext(fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/landing.js'), 'utf8'), context);
    context.initMapaEntregas();
    return { panel, estado, markers, bounds };
}
test('selección, bienes, unidades, fotos seguras, fallo de foto y cierre con retorno de foco', () => {
    const e = entorno({ disponible: true, sinUbicacion: 0, destinos: [destino()] });
    assert.equal(e.markers.length, 1);
    assert.equal(e.markers[0].options.keyboard, true);
    e.markers[0].getElement().listeners.keydown({ key: 'Enter', preventDefault() {}, stopPropagation() {} });
    assert.match(texto(e.panel), /Entidad <7>/);
    assert.match(texto(e.panel), /<img onerror=alert\(1\)>/);
    assert.match(texto(e.panel), /2,5 kg/);
    assert.ok(e.panel.focused);
    const fotos = buscar(e.panel, 'img');
    assert.equal(fotos.length, 1); assert.match(fotos[0].alt, /Entrega #1/);
    fotos[0].listeners.error(); assert.equal(fotos[0].replacement.textContent, 'Foto no disponible');
    buscar(e.panel, 'button')[0].listeners.click();
    assert.match(texto(e.panel), /Seleccioná un marcador/);
    assert.equal(e.markers[0].opacity, 1);
    assert.ok(e.markers[0].getElement().focused);
});
test('entidades en el mismo punto se pueden seleccionar', () => {
    const e = entorno({ disponible: true, sinUbicacion: 0, destinos: [destino(7), destino(8)] });
    assert.equal(e.markers.length, 1); e.markers[0].listeners.click();
    const selector = buscar(e.panel, 'select')[0];
    assert.equal(selector.children.length, 2);
    selector.value = '1'; selector.listeners.change();
    assert.match(texto(e.panel), /Entidad <8>/);
});
test('sin detalles se conservan entrega y fotos; otros destinos siguen accesibles', () => {
    const d = destino(); d.entregas[0].detalleDisponible = false; d.entregas[0].donaciones = [];
    const e = entorno({ disponible: true, sinUbicacion: 2, destinos: [d, destino(8, -35)] });
    assert.equal(e.markers.length, 2); assert.equal(e.bounds.length, 2);
    assert.match(e.estado.textContent, /2 entregas no pudieron ubicarse/);
    e.markers[0].listeners.click(); assert.match(texto(e.panel), /Detalle de donaciones no disponible/);
});
test('estados vacío, error de logística y Leaflet ausente', () => {
    assert.match(entorno({ disponible: true, sinUbicacion: 0, destinos: [] }).estado.textContent, /Todavía no hay/);
    assert.match(entorno({ disponible: false, sinUbicacion: 0, destinos: [] }).estado.textContent, /No pudimos cargar/);
    assert.match(entorno({ disponible: true, sinUbicacion: 0, destinos: [] }, false).estado.textContent, /No se pudo cargar el mapa/);
});
