// Permite agregar o sacar bienes
// Muestra los campos segun la subcategoria q se elija

(function () {
    var container = document.querySelector('[data-bienes-container]');
    if (!container) { return; }
    var formulario = container.closest('form');

    function validarObligatorio(control) {
        var vacio = !control.disabled && control.value.trim() === '';
        var grupo = control.closest('.dt-form-group');
        var mensaje = grupo.querySelector('[data-error-obligatorio]');
        if (vacio) {
            if (!mensaje) {
                mensaje = document.createElement('span');
                mensaje.classList.add('dt-form-error');
                mensaje.setAttribute('data-error-obligatorio', '');
                mensaje.setAttribute('role', 'alert');
                grupo.append(mensaje);
            }
            mensaje.textContent = control.dataset.obligatorio;
            mensaje.hidden = false;
            control.setAttribute('data-error-cliente', '');
            control.setAttribute('aria-invalid', 'true');
            control.classList.add('is-invalid');
        } else if (control.hasAttribute('data-error-cliente')) {
            if (mensaje) { mensaje.hidden = true; }
            control.removeAttribute('data-error-cliente');
            control.removeAttribute('aria-invalid');
            control.classList.remove('is-invalid');
        }
        return !vacio;
    }

    function normalizarFecha(input) {
        var partes = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(input.value.trim());
        if (!partes) { return; }
        var dia = Number(partes[1]);
        var mes = Number(partes[2]);
        var anio = Number(partes[3]);
        var bisiesto = anio % 4 === 0 && (anio % 100 !== 0 || anio % 400 === 0);
        var diasDelMes = [31, bisiesto ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
        // Una fecha imposible queda intacta para que el servidor explique el error.
        if (anio < 1 || mes < 1 || mes > 12 || dia < 1 || dia > diasDelMes[mes - 1]) { return; }
        input.value = partes[1].padStart(2, '0') + '/' + partes[2].padStart(2, '0') + '/' + partes[3];
    }

    function focusearPrimerError() {
        if (formulario.dataset.conErrores !== 'true') { return; }
        var controles = Array.prototype.slice.call(formulario.querySelectorAll('.is-invalid'));
        var primero = controles.find(function (control) {
            return !control.disabled && control.type !== 'hidden' && control.getClientRects().length > 0;
        });
        if (!primero) {
            primero = formulario.querySelector('[data-error-general], [data-error-bien]');
        }
        if (!primero) { return; }
        primero.focus({ preventScroll: true });
        primero.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    function tarjetas() {
        return Array.prototype.slice.call(container.querySelectorAll('[data-bien]'));
    }

    function actualizarCampos(card) {
        var select = card.querySelector('[data-subcategoria]');
        var opcion = select && select.selectedOptions[0];
        var tipo = opcion ? opcion.getAttribute('data-tipo') : null;

        alternar(card.querySelector('[data-campo="vencimiento"]'), tipo === 'PERECEDERO');
        alternar(card.querySelector('[data-campo="usado"]'), tipo === 'CON_ESTADO');
    }

    function alternar(grupo, visible) {
        if (!grupo) { return; }
        grupo.hidden = !visible;
        grupo.querySelectorAll('input').forEach(function (input) {
            input.disabled = !visible;
            if (!visible && input.matches('[data-obligatorio]')) { validarObligatorio(input); }
        });
    }

    function reindexar() {
        tarjetas().forEach(function (card, i) {
            card.querySelectorAll('[name], [id], [for]').forEach(function (el) {
                ['name', 'id', 'for'].forEach(function (attr) {
                    var valor = el.getAttribute(attr);
                    if (valor) {
                        el.setAttribute(attr, valor
                            .replace(/bienes\[\d+\]/, 'bienes[' + i + ']')
                            .replace(/bienes\d+\./, 'bienes' + i + '.'));
                    }
                });
            });
            var titulo = card.querySelector('[data-bien-titulo]');
            if (titulo) { titulo.textContent = 'Bien ' + (i + 1); }
        });
    }

    function agregarBien() {
        var cards = tarjetas();
        var clon = cards[cards.length - 1].cloneNode(true);

        clon.querySelectorAll('.dt-form-error').forEach(function (error) { error.remove(); });
        clon.querySelectorAll('.is-invalid').forEach(function (el) { el.classList.remove('is-invalid'); });
        clon.querySelectorAll('[aria-invalid]').forEach(function (el) { el.removeAttribute('aria-invalid'); });
        clon.querySelectorAll('[data-error-cliente]').forEach(function (el) { el.removeAttribute('data-error-cliente'); });
        clon.querySelectorAll('input').forEach(function (input) {
            if (input.type === 'checkbox') {
                input.checked = false;
            } else if (input.type !== 'hidden') {
                input.value = '';
            }
        });
        clon.querySelectorAll('select').forEach(function (select) { select.selectedIndex = 0; });
        clon.querySelector('[data-foto-nombre]').textContent = 'Sin foto seleccionada';

        cards[cards.length - 1].after(clon);
        reindexar();
        actualizarCampos(clon);
    }

    function quitarBien(card) {
        if (tarjetas().length <= 1) { return; }
        card.remove();
        reindexar();
    }

    document.addEventListener('click', function (e) {
        if (e.target.closest('[data-agregar-bien]')) {
            e.preventDefault();
            agregarBien();
            return;
        }
        var quitar = e.target.closest('[data-quitar-bien]');
        if (quitar) {
            e.preventDefault();
            quitarBien(quitar.closest('[data-bien]'));
        }
    });

    container.addEventListener('change', function (e) {
        if (e.target.matches('[data-foto-bien]')) {
            var foto = e.target.files[0];
            e.target.closest('[data-bien]').querySelector('[data-foto-nombre]').textContent =
                foto ? foto.name : 'Sin foto seleccionada';
        }
        if (e.target.matches('[data-subcategoria]')) {
            actualizarCampos(e.target.closest('[data-bien]'));
        }
    });

    formulario.addEventListener('blur', function (e) {
        if (e.target.matches('[data-fecha-libre]')) { normalizarFecha(e.target); }
        if (e.target.matches('[data-obligatorio]')) { validarObligatorio(e.target); }
    }, true);

    formulario.addEventListener('input', function (e) {
        if (e.target.matches('[data-error-cliente]')) { validarObligatorio(e.target); }
    });

    formulario.addEventListener('change', function (e) {
        if (e.target.matches('[data-obligatorio]')) { validarObligatorio(e.target); }
    });

    tarjetas().forEach(actualizarCampos);

    // buscador de donante (combobox con lista desplegable)
    var buscador = document.getElementById('donante-buscar');
    var donanteId = document.getElementById('donanteId');
    var donanteTexto = document.getElementById('donanteTexto');
    var lista = document.getElementById('donantes-lista');
    var feedback = document.querySelector('[data-donante-feedback]');
    var combobox = buscador.closest('.dt-combobox');
    var espera;
    var secuencia = 0;
    var resaltado = -1;

    function etiqueta(d) {
        return d.nombre + ' · ' + d.tipoDocumento + ' ' + d.documento;
    }

    function opciones() {
        return Array.prototype.slice.call(lista.querySelectorAll('[role="option"]'));
    }

    function mostrarFeedback(texto) {
        if (feedback) { feedback.textContent = texto; }
        buscador.classList.add('is-invalid');
        buscador.setAttribute('aria-invalid', 'true');
    }

    function limpiarFeedback() {
        if (feedback) { feedback.textContent = ''; }
        buscador.classList.remove('is-invalid');
        buscador.removeAttribute('aria-invalid');
    }

    function cerrar() {
        secuencia++;
        lista.hidden = true;
        lista.innerHTML = '';
        buscador.setAttribute('aria-expanded', 'false');
        buscador.removeAttribute('aria-activedescendant');
        resaltado = -1;
    }

    function pintarEstado(texto) {
        lista.innerHTML = '';
        var estado = document.createElement('li');
        estado.className = 'dt-combobox__estado';
        estado.setAttribute('role', 'presentation');
        estado.textContent = texto;
        lista.appendChild(estado);
        lista.hidden = false;
        buscador.setAttribute('aria-expanded', 'true');
    }

    function pintarResultados(donantes) {
        lista.innerHTML = '';
        resaltado = -1;
        donantes.forEach(function (d) {
            var item = document.createElement('li');
            item.className = 'dt-combobox__opcion';
            item.id = 'donante-op-' + d.id;
            item.setAttribute('role', 'option');
            item.setAttribute('aria-selected', 'false');
            item.dataset.id = d.id;
            item.dataset.texto = etiqueta(d);

            var nombre = document.createElement('span');
            nombre.className = 'dt-combobox__nombre';
            nombre.textContent = d.nombre;

            var doc = document.createElement('span');
            doc.className = 'dt-combobox__doc';
            doc.textContent = d.tipoDocumento + ' ' + d.documento;

            item.appendChild(nombre);
            item.appendChild(doc);
            lista.appendChild(item);
        });
        if (donantes.length >= 20) {
            var hint = document.createElement('li');
            hint.className = 'dt-combobox__estado';
            hint.setAttribute('role', 'presentation');
            hint.textContent = 'Mostrando los primeros 20. Acotá la búsqueda.';
            lista.appendChild(hint);
        }
        lista.hidden = false;
        buscador.setAttribute('aria-expanded', 'true');
    }

    function buscar() {
        var texto = buscador.value.trim();
        limpiarFeedback();
        clearTimeout(espera);
        var miSecuencia = ++secuencia;
        if (!texto) { cerrar(); return; }
        espera = setTimeout(function () {
            if (miSecuencia !== secuencia) { return; }
            pintarEstado('Buscando…');
            fetch('/admin/ingresos/donantes/buscar?q=' + encodeURIComponent(texto))
                .then(function (respuesta) {
                    return respuesta.ok ? respuesta.json() : Promise.reject();
                })
                .then(function (donantes) {
                    if (miSecuencia !== secuencia) { return; }
                    if (!donantes.length) {
                        pintarEstado('Sin resultados para «' + texto + '»');
                        return;
                    }
                    pintarResultados(donantes);
                })
                .catch(function () {
                    if (miSecuencia !== secuencia) { return; }
                    pintarEstado('No se pudo buscar. Volvé a escribir para reintentar.');
                });
        }, 250);
    }

    function resaltar(indice) {
        var ops = opciones();
        if (!ops.length) { return; }
        if (indice < 0) { indice = ops.length - 1; }
        if (indice >= ops.length) { indice = 0; }
        ops.forEach(function (op, i) {
            var activa = i === indice;
            op.classList.toggle('dt-combobox__opcion--activa', activa);
            op.setAttribute('aria-selected', activa ? 'true' : 'false');
            if (activa) {
                op.scrollIntoView({ block: 'nearest' });
                buscador.setAttribute('aria-activedescendant', op.id);
            }
        });
        resaltado = indice;
    }

    function seleccionar(item) {
        donanteId.value = item.dataset.id;
        donanteTexto.value = item.dataset.texto;
        buscador.value = item.dataset.texto;
        limpiarFeedback();
        cerrar();
    }

    if (donanteTexto.value) {
        buscador.value = donanteTexto.value;
    }

    buscador.addEventListener('input', function () {
        if (buscador.value !== donanteTexto.value) {
            donanteId.value = '';
            donanteTexto.value = '';
        }
        buscar();
    });

    buscador.addEventListener('keydown', function (e) {
        if (e.key === 'ArrowDown') {
            e.preventDefault();
            if (lista.hidden) { buscar(); } else { resaltar(resaltado + 1); }
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            if (!lista.hidden) { resaltar(resaltado - 1); }
        } else if (e.key === 'Enter') {
            var op = opciones()[resaltado];
            if (op) {
                e.preventDefault();
                seleccionar(op);
            } else if (!lista.hidden) {
                e.preventDefault();
            }
        } else if (e.key === 'Escape') {
            cerrar();
        }
    });

    lista.addEventListener('mousedown', function (e) {
        e.preventDefault();
    });

    lista.addEventListener('click', function (e) {
        var item = e.target.closest('[role="option"]');
        if (item) { seleccionar(item); }
    });

    lista.addEventListener('mouseover', function (e) {
        var item = e.target.closest('[role="option"]');
        if (!item) { return; }
        resaltar(opciones().indexOf(item));
    });

    combobox.addEventListener('focusout', function (e) {
        if (!combobox.contains(e.relatedTarget)) { cerrar(); }
    });

    document.addEventListener('click', function (e) {
        if (!e.target.closest('.dt-combobox')) { cerrar(); }
    });

    formulario.addEventListener('submit', function (e) {
        formulario.querySelectorAll('[data-fecha-libre]').forEach(function (input) {
            if (!input.disabled) { normalizarFecha(input); }
        });
        var incompleto = false;
        formulario.querySelectorAll('[data-obligatorio]').forEach(function (control) {
            if (!validarObligatorio(control)) { incompleto = true; }
        });
        if (!donanteId.value) {
            mostrarFeedback('Seleccioná un donante de la lista.');
            incompleto = true;
        }
        if (incompleto) {
            e.preventDefault();
            formulario.dataset.conErrores = 'true';
            focusearPrimerError();
        }
    });

    // Los campos condicionales y el texto del donante ya están restaurados.
    focusearPrimerError();
})();
