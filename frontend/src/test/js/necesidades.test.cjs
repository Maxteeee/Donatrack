const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');

const script = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/necesidades.js'), 'utf8');

function pagina({ bootstrapDisponible = true } = {}) {
    function elemento() {
        const listeners = {};
        return {
            value: '', disabled: false,
            addEventListener(nombre, fn) { listeners[nombre] = fn; },
            emitir(nombre) {
                const evento = { defaultPrevented: false, preventDefault() { this.defaultPrevented = true; } };
                listeners[nombre]?.(evento);
                return evento;
            },
            focus() { this.enfocado = true; }
        };
    }
    const tipo = elemento();
    tipo.value = 'EXTRAORDINARIA';
    const formulario = elemento();
    const boton = elemento();
    const cerrar = elemento();
    const modalElemento = elemento();
    const mensaje = elemento();
    const confirmar = elemento();
    const periodo = elemento();
    const grupoPeriodo = elemento();
    let valido = true;
    let envios = 0;
    let aperturas = 0;
    let respuestaConfirmacion = false;
    let avisoNativo = '';
    formulario.reportValidity = () => valido;
    formulario.querySelector = () => boton;
    formulario.requestSubmit = () => {
        // El navegador valida antes de emitir submit.
        if (valido && !formulario.emitir('submit').defaultPrevented) envios++;
    };
    modalElemento.querySelector = () => cerrar;
    const modal = {
        show() { aperturas++; modalElemento.emitir('shown.bs.modal'); },
        hide() { modalElemento.emitir('hidden.bs.modal'); }
    };
    const elementos = {
        'nec-tipo': tipo, 'nec-registro': formulario, 'nec-confirmacion': modalElemento,
        'nec-confirmacion-mensaje': mensaje, 'nec-confirmar': confirmar
    };
    const bootstrap = { Modal: { getOrCreateInstance: () => modal } };
    vm.runInNewContext(script, {
        document: {
            getElementById: id => elementos[id],
            querySelectorAll: selector => selector === '[data-solo-recurrentes]' ? [grupoPeriodo] : [periodo]
        },
        window: {
            bootstrap: bootstrapDisponible ? bootstrap : undefined,
            confirm(texto) { avisoNativo = texto; return respuestaConfirmacion; }
        }, bootstrap
    });
    return {
        tipo, formulario, boton, cerrar, confirmar, mensaje, modalElemento, periodo, grupoPeriodo,
        get envios() { return envios; }, get aperturas() { return aperturas; },
        get avisoNativo() { return avisoNativo; },
        set valido(v) { valido = v; }, set respuestaConfirmacion(v) { respuestaConfirmacion = v; }
    };
}

test('extraordinaria pide confirmación; volver conserva datos y no envía', () => {
    const p = pagina();
    p.formulario.descripcion = 'Jabón para el comedor';
    p.formulario.requestSubmit();
    assert.equal(p.aperturas, 1);
    assert.equal(p.envios, 0);
    assert.match(p.mensaje.textContent, /cantidad quedará fija/);
    assert.match(p.mensaje.textContent, /crear una nueva necesidad/);
    assert.equal(p.cerrar.enfocado, true);
    p.modalElemento.emitir('hidden.bs.modal');
    assert.equal(p.boton.enfocado, true);
    assert.equal(p.formulario.descripcion, 'Jabón para el comedor');
    assert.equal(p.envios, 0);
});

test('el mensaje y el período corresponden al tipo actual al reabrir', () => {
    const p = pagina();
    assert.equal(p.periodo.disabled, true);
    assert.equal(p.grupoPeriodo.hidden, true);
    p.formulario.requestSubmit();
    p.tipo.value = 'RECURRENTE';
    p.tipo.emitir('change');
    p.formulario.requestSubmit();
    assert.equal(p.periodo.disabled, false);
    assert.equal(p.grupoPeriodo.hidden, false);
    assert.match(p.mensaje.textContent, /próximo período/);
    assert.match(p.mensaje.textContent, /período actual se mantendrá/);
});

test('confirmar envía una vez y bloquea envíos repetidos', () => {
    const p = pagina();
    p.formulario.requestSubmit();
    p.confirmar.emitir('click');
    p.confirmar.emitir('click');
    p.formulario.requestSubmit();
    assert.equal(p.envios, 1);
    assert.equal(p.boton.disabled, true);
    assert.equal(p.confirmar.disabled, true);
});

test('un formulario inválido no abre el modal ni se envía', () => {
    const p = pagina();
    p.valido = false;
    assert.equal(p.formulario.emitir('submit').defaultPrevented, true);
    assert.equal(p.aperturas, 0);
    assert.equal(p.envios, 0);
});

test('si Bootstrap no carga, la confirmación nativa permite cancelar o aceptar', () => {
    const p = pagina({ bootstrapDisponible: false });
    p.formulario.requestSubmit();
    assert.equal(p.envios, 0);
    assert.match(p.avisoNativo, /cantidad quedará fija/);
    p.respuestaConfirmacion = true;
    p.formulario.requestSubmit();
    assert.equal(p.envios, 1);
});
