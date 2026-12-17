const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const source = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/importaciones.js'), 'utf8');
function entorno(activa = true) {
    let current = {dataset: {activa: String(activa), url: '/fragmento'}, replaceWith(n) { current = n; }};
    const listeners = {}, timers = new Map(), error = {hidden: true};
    let serial = 0, pedidos = 0, respuesta;
    const document = {hidden: false, getElementById: id => id === 'seguimientoImportaciones' ? current : error,
        addEventListener: (name, fn) => listeners[name] = fn};
    const ctx = {document, window: {addEventListener: (name, fn) => listeners[name] = fn},
        setTimeout: (fn, ms) => { assert.equal(ms, 3000); timers.set(++serial, fn); return serial; },
        clearTimeout: id => timers.delete(id), AbortSignal,
        fetch: async () => { pedidos++; return respuesta; },
        DOMParser: class {parseFromString(html) { return {getElementById: () => html === 'invalid' ? null :
            {dataset: {activa: html, url: '/fragmento'}, replaceWith(n) {current = n;}}}; }} };
    vm.runInNewContext(source, ctx);
    return {document, listeners, timers, error, pedidos: () => pedidos,
        responder: value => respuesta = value,
        tick: async () => {const [id, fn] = timers.entries().next().value; timers.delete(id); return fn();}};
}
test('sin importaciones activas no consulta', () => {const e = entorno(false); assert.equal(e.timers.size, 0);});
test('detiene el polling al finalizar y pausa al ocultar la pestaña', async () => {
    const e = entorno(); assert.equal(e.timers.size, 1);
    e.document.hidden = true; e.listeners.visibilitychange(); assert.equal(e.timers.size, 0);
    e.document.hidden = false; e.listeners.visibilitychange(); assert.equal(e.timers.size, 1);
    e.responder({ok: true, text: async () => 'false'}); await e.tick();
    assert.equal(e.pedidos(), 1); assert.equal(e.timers.size, 0);
});
test('no superpone peticiones aunque cambie la visibilidad', async () => {
    const e = entorno(); let resolver;
    e.responder(new Promise(r => resolver = r)); const enCurso = e.tick();
    e.listeners.visibilitychange(); assert.equal(e.timers.size, 0); assert.equal(e.pedidos(), 1);
    resolver({ok: true, text: async () => 'true'}); await enCurso; assert.equal(e.timers.size, 1);
});
test('un error de conexión o de sesión conserva el panel y vuelve a intentar', async () => {
    const e = entorno(); e.responder({ok: false}); await e.tick();
    assert.equal(e.error.hidden, false); assert.equal(e.timers.size, 1);
    e.responder({ok: true, redirected: true}); await e.tick(); assert.equal(e.error.hidden, false);
    e.responder({ok: true, text: async () => 'true'}); await e.tick(); assert.equal(e.error.hidden, true);
});
