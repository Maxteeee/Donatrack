const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');

const scripts = ['auth.js', 'ingresos-donacion.js'].map(name =>
    fs.readFileSync(path.join(__dirname, '../../main/resources/static/js', name), 'utf8'));

// DOM mínimo para ejecutar los scripts de la página sin dependencias adicionales.
class Elemento {
    constructor(tag = 'div', attrs = {}) {
        this.tagName = tag.toUpperCase();
        this.attrs = {};
        this.dataset = {};
        this.children = [];
        this.listeners = [];
        this.value = '';
        this.type = tag === 'input' ? 'text' : '';
        const clases = new Set();
        this.classList = {
            add: (...names) => names.forEach(name => clases.add(name)),
            remove: (...names) => names.forEach(name => clases.delete(name)),
            contains: name => clases.has(name),
            toggle: (name, enabled) => enabled ? clases.add(name) : clases.delete(name)
        };
        Object.entries(attrs).forEach(([name, value]) => this.setAttribute(name, value));
    }
    setAttribute(name, value) {
        this.attrs[name] = String(value);
        if (name === 'class') String(value).split(' ').filter(Boolean).forEach(c => this.classList.add(c));
        if (name.startsWith('data-')) this.dataset[name.slice(5).replace(/-([a-z])/g, (_, c) => c.toUpperCase())] = String(value);
        if (['id', 'name', 'type', 'placeholder'].includes(name)) this[name] = String(value);
        if (name === 'hidden') this.hidden = true;
    }
    getAttribute(name) { return this.attrs[name] ?? null; }
    hasAttribute(name) { return Object.hasOwn(this.attrs, name); }
    removeAttribute(name) { delete this.attrs[name]; }
    matches(selector) {
        return selector.split(',').some(part => {
            part = part.trim();
            const attrs = [...part.matchAll(/\[([^=\]]+)(?:="([^"]*)")?\]/g)];
            const simple = part.replace(/\[[^\]]+\]/g, '');
            if (simple.startsWith('.') && !this.classList.contains(simple.slice(1))) return false;
            if (simple && !simple.startsWith('.') && simple.toUpperCase() !== this.tagName) return false;
            return attrs.every(([, name, value]) => name === 'hidden' ? this.hidden
                : this.hasAttribute(name) && (value === undefined || this.getAttribute(name) === value));
        });
    }
    append(...items) { items.forEach(item => { item.parent = this; this.children.push(item); }); }
    querySelectorAll(selector) {
        return this.children.flatMap(child => [child, ...child.descendientes()]).filter(child => child.matches(selector));
    }
    descendientes() { return this.children.flatMap(child => [child, ...child.descendientes()]); }
    querySelector(selector) { return this.querySelectorAll(selector)[0] ?? null; }
    closest(selector) { return this.matches(selector) ? this : this.parent?.closest(selector) ?? null; }
    addEventListener(name, fn, capture = false) { this.listeners.push({ name, fn, capture }); }
    getClientRects() { return this.closest('[hidden]') ? [] : [{}]; }
    focus() { this.focused = true; }
    scrollIntoView(options) { this.scroll = options; }
}

function entorno({ errores = false, invalido, tipo = 'PERECEDERO', general = false } = {}) {
    const document = new Elemento('document');
    document.createElement = tag => new Elemento(tag);
    const form = new Elemento('form', { 'data-con-errores': errores });
    function agregarCampo(parent, campo) {
        const grupo = new Elemento('div', { class: 'dt-form-group' });
        grupo.append(campo);
        parent.append(grupo);
        return campo;
    }
    const combo = new Elemento('div', { class: 'dt-combobox' });
    const buscar = new Elemento('input', { id: 'donante-buscar' });
    const lista = new Elemento('ul', { id: 'donantes-lista' });
    combo.append(buscar, lista);
    const donanteId = new Elemento('input', { id: 'donanteId', type: 'hidden' });
    donanteId.value = '1';
    const donanteTexto = new Elemento('input', { id: 'donanteTexto', type: 'hidden' });
    donanteTexto.value = 'Donante seleccionado';
    form.append(combo, donanteId, donanteTexto, new Elemento('span', { 'data-donante-feedback': '' }));
    const descripcionGeneral = agregarCampo(form, new Elemento('input', {
        name: 'descripcion', 'data-obligatorio': 'La descripción de la donación es obligatoria'
    }));
    descripcionGeneral.value = 'Campaña de útiles';
    const container = new Elemento('div', { 'data-bienes-container': '' });
    const cards = [0, 1].map(i => {
        const card = new Elemento('div', { 'data-bien': '' });
        const select = new Elemento('select', { 'data-subcategoria': '', 'data-obligatorio': 'Seleccioná una subcategoría' });
        select.value = '2';
        select.selectedOptions = [new Elemento('option', { 'data-tipo': tipo })];
        const nombre = new Elemento('input', { name: `bienes[${i}].nombre`, 'data-obligatorio': 'El nombre del bien es obligatorio' });
        nombre.value = 'Caja de útiles';
        const descripcion = new Elemento('input', { name: `bienes[${i}].descripcion`, 'data-obligatorio': 'La descripción es obligatoria' });
        descripcion.value = 'Lápices y cuadernos';
        function numero(nombre, mensaje) {
            const campo = new Elemento('input', { name: `bienes[${i}].${nombre}`, type: 'number',
                'data-numero-libre': '', 'data-obligatorio': mensaje });
            campo.value = '1';
            return campo;
        }
        const cantidad = numero('cantidad', 'La cantidad es obligatoria');
        const peso = numero('pesoKg', 'El peso es obligatorio');
        const volumen = numero('volumenM3', 'El volumen es obligatorio');
        const foto = new Elemento('button');
        const grupoFecha = new Elemento('div', { class: 'dt-form-group', 'data-campo': 'vencimiento', hidden: '' });
        const fecha = new Elemento('input', { name: `bienes[${i}].fechaVencimiento`, placeholder: 'dd/mm/aaaa',
            'data-fecha-libre': '', 'data-obligatorio': 'Indicá la fecha de vencimiento del bien' });
        fecha.value = '05/02/2040';
        grupoFecha.append(fecha);
        const grupoUsado = new Elemento('div', { 'data-campo': 'usado', hidden: '' });
        grupoUsado.append(new Elemento('input', { type: 'checkbox' }));
        card.append(foto);
        [nombre, descripcion, select, cantidad, peso, volumen].forEach(campo => agregarCampo(card, campo));
        card.append(grupoFecha, grupoUsado);
        container.append(card);
        return { card, fecha, peso, cantidad, volumen, nombre, descripcion, select, foto };
    });
    form.append(container);
    const resumen = new Elemento('div', { 'data-error-bien': '', tabindex: '-1' });
    if (invalido && invalido !== 'donante') cards[1].card.append(resumen);
    const aviso = new Elemento('div', { 'data-error-general': '', tabindex: '-1' });
    if (general) form.append(aviso);
    if (invalido === 'donante') buscar.classList.add('is-invalid');
    else if (invalido) cards[1][invalido].classList.add('is-invalid');
    document.append(form);
    document.getElementById = id => document.descendientes().find(el => el.id === id);
    const context = { document, setTimeout, clearTimeout, console };
    scripts.forEach(script => vm.runInNewContext(script, context));

    function disparar(target, name) {
        const ancestors = [];
        for (let el = target; el; el = el.parent) ancestors.push(el);
        const event = { target, prevented: false, preventDefault() { this.prevented = true; }, stopPropagation() {} };
        for (const capture of [true, false]) {
            const recorrido = capture ? [...ancestors].reverse() : ancestors;
            recorrido.forEach(el => el.listeners.filter(l => l.name === name && l.capture === capture)
                .forEach(l => l.fn(event)));
        }
        return event;
    }
    return { document, form, cards, buscar, donanteId, descripcionGeneral, resumen, aviso, disparar };
}

test('el formulario nuevo conserva el foco sin desplazamientos automáticos', () => {
    const e = entorno();
    assert.equal(e.document.descendientes().some(el => el.focused), false);
});

test('al volver con error enfoca y desplaza al campo del segundo bien', () => {
    const e = entorno({ errores: true, invalido: 'peso' });
    assert.equal(e.cards[1].peso.focused, true);
    assert.equal(e.cards[1].peso.scroll.block, 'center');
    assert.equal(e.cards[0].peso.focused, undefined);
});

test('muestra la fecha condicional antes de enfocarla', () => {
    const e = entorno({ errores: true, invalido: 'fecha' });
    assert.equal(e.cards[1].fecha.closest('[hidden]'), null);
    assert.equal(e.cards[1].fecha.focused, true);
});

test('los errores de donante y foto enfocan sus controles visibles', () => {
    assert.equal(entorno({ errores: true, invalido: 'donante' }).buscar.focused, true);
    assert.equal(entorno({ errores: true, invalido: 'foto' }).cards[1].foto.focused, true);
});

test('si el campo está oculto enfoca el resumen del bien y para un error general enfoca el aviso', () => {
    const oculto = entorno({ errores: true, invalido: 'fecha', tipo: 'SIMPLE' });
    assert.equal(oculto.cards[1].fecha.focused, undefined);
    assert.equal(oculto.resumen.focused, true);
    assert.equal(entorno({ errores: true, general: true }).aviso.focused, true);
});

test('permite borrar la fecha por completo sin reinsertar separadores', () => {
    const e = entorno();
    const fecha = e.cards[0].fecha;
    for (const value of ['05/02/2040', '05/02/204', '05/02/20', '05/02/2', '05/02/',
        '05/02', '05/0', '05/', '05', '0', '']) {
        fecha.value = value;
        e.disparar(fecha, 'input');
        assert.equal(fecha.value, value);
    }
});

test('respeta entradas incompletas y la posición del cursor durante la edición', () => {
    const e = entorno();
    const fecha = e.cards[1].fecha;
    for (const value of ['5/', '5/2/', '12/04/2040']) {
        fecha.value = value;
        fecha.selectionStart = 2;
        fecha.selectionEnd = 2;
        e.disparar(fecha, 'input');
        assert.equal(fecha.value, value);
        assert.equal(fecha.selectionStart, 2);
        assert.equal(fecha.selectionEnd, 2);
    }
});

test('las fechas de los demás formularios conservan su máscara', () => {
    const e = entorno();
    const nacimiento = new Elemento('input', { name: 'fechaNacimiento' });
    e.document.append(nacimiento);
    nacimiento.value = '05022000';
    e.disparar(nacimiento, 'input');
    assert.equal(nacimiento.value, '05/02/2000');
});

test('la exclusión también se aplica a nuevas fechas agregadas dinámicamente', () => {
    const e = entorno();
    const fecha = new Elemento('input', { name: 'bienes[2].fechaVencimiento', 'data-fecha-libre': '' });
    e.form.append(fecha);
    fecha.value = '5/';
    e.disparar(fecha, 'input');
    assert.equal(fecha.value, '5/');
});

test('normaliza días y meses de un dígito al salir, incluyendo el pegado de una fecha', () => {
    const e = entorno();
    for (const [value, esperado] of [['5/2/2040', '05/02/2040'], ['05/2/2040', '05/02/2040'],
        ['5/02/2040', '05/02/2040'], [' 5/2/2040 ', '05/02/2040'], ['29/2/2000', '29/02/2000']]) {
        const fecha = e.cards[1].fecha;
        fecha.value = value;
        e.disparar(fecha, 'blur');
        assert.equal(fecha.value, esperado);
    }
});

test('no convierte fechas inexistentes o incompletas en fechas diferentes', () => {
    const e = entorno();
    for (const value of ['02/20/2030', '31/2/2030', '29/2/1900', '0/2/2030', '5/', '', 'fecha']) {
        const fecha = e.cards[0].fecha;
        fecha.value = value;
        e.disparar(fecha, 'blur');
        e.disparar(e.form, 'submit');
        assert.equal(fecha.value, value);
    }
});

test('normaliza todos los bienes al enviar aunque el campo no haya perdido el foco', () => {
    const e = entorno();
    e.cards[0].fecha.value = '5/2/2040';
    e.cards[1].fecha.value = '6/3/2041';
    const evento = e.disparar(e.form, 'submit');
    assert.equal(evento.prevented, false);
    assert.equal(e.cards[0].fecha.value, '05/02/2040');
    assert.equal(e.cards[1].fecha.value, '06/03/2041');
});

test('los campos deshabilitados por la subcategoría no se normalizan al enviar', () => {
    const e = entorno({ tipo: 'SIMPLE' });
    e.cards[0].fecha.value = '5/2/2040';
    e.disparar(e.form, 'submit');
    assert.equal(e.cards[0].fecha.value, '5/2/2040');
});

test('cada campo obligatorio vacío bloquea el envío e identifica el control correcto', () => {
    for (const key of ['nombre', 'descripcion', 'select', 'cantidad', 'peso', 'volumen', 'fecha', 'descripcionGeneral']) {
        const e = entorno();
        const campo = key === 'descripcionGeneral' ? e.descripcionGeneral : e.cards[1][key];
        campo.value = '';
        assert.equal(e.disparar(e.form, 'submit').prevented, true, key);
        assert.equal(campo.classList.contains('is-invalid'), true, key);
        assert.equal(campo.focused, true, key);
        assert.equal(campo.closest('.dt-form-group').querySelector('[data-error-obligatorio]').textContent,
            campo.dataset.obligatorio, key);
    }
});

test('avisa al salir del campo vacío y retira el error cuando se completa', () => {
    const e = entorno();
    const campo = e.cards[0].cantidad;
    campo.value = '';
    e.disparar(campo, 'blur');
    assert.equal(campo.getAttribute('aria-invalid'), 'true');
    campo.value = '-5.25';
    e.disparar(campo, 'input');
    assert.equal(campo.value, '-5.25');
    assert.equal(campo.classList.contains('is-invalid'), false);
    assert.equal(campo.closest('.dt-form-group').querySelector('[data-error-obligatorio]').hidden, true);
    assert.equal(e.disparar(e.form, 'submit').prevented, false);
});

test('números negativos, cero y decimales se conservan y llegan al servidor', () => {
    const e = entorno();
    for (const key of ['cantidad', 'peso', 'volumen']) {
        for (const valor of ['-5', '0', '1.5', '-0.25']) {
            const campo = e.cards[1][key];
            campo.value = valor;
            e.disparar(campo, 'input');
            e.disparar(campo, 'blur');
            assert.equal(campo.value, valor, `${key}: ${valor}`);
            assert.equal(e.disparar(e.form, 'submit').prevented, false, `${key}: ${valor}`);
        }
    }
});

test('los textos libres admiten espacios; solamente espacios cuentan como campo vacío', () => {
    const e = entorno();
    e.cards[0].nombre.value = 'Caja de libros usados';
    e.cards[0].descripcion.value = 'Libros  para lectura';
    e.descripcionGeneral.value = '  Materiales para la escuela  ';
    assert.equal(e.disparar(e.form, 'submit').prevented, false);
    assert.equal(e.cards[0].nombre.value, 'Caja de libros usados');
    assert.equal(e.cards[0].descripcion.value, 'Libros  para lectura');
    assert.equal(e.descripcionGeneral.value, '  Materiales para la escuela  ');
    e.cards[0].descripcion.value = '   ';
    assert.equal(e.disparar(e.form, 'submit').prevented, true);
});

test('las fechas completas pero inválidas o vencidas se envían para validarlas en el servidor', () => {
    const e = entorno();
    for (const fecha of ['02/20/2030', '31/2/2030', '05/02/2000']) {
        e.cards[0].fecha.value = fecha;
        assert.equal(e.disparar(e.form, 'submit').prevented, false);
    }
});

test('el vencimiento vacío se ignora cuando la subcategoría no es perecedera', () => {
    const e = entorno({ tipo: 'SIMPLE' });
    e.cards[0].fecha.value = '';
    assert.equal(e.disparar(e.form, 'submit').prevented, false);
});

test('los errores de reglas recibidos del servidor se conservan si el campo tiene valor', () => {
    const e = entorno({ errores: true, invalido: 'peso' });
    e.cards[1].peso.value = '-5';
    e.disparar(e.cards[1].peso, 'blur');
    assert.equal(e.cards[1].peso.classList.contains('is-invalid'), true);
    assert.equal(e.disparar(e.form, 'submit').prevented, false);
});

test('seleccionar un donante sigue siendo obligatorio', () => {
    const e = entorno();
    e.donanteId.value = '';
    assert.equal(e.disparar(e.form, 'submit').prevented, true);
    assert.equal(e.buscar.focused, true);
});
