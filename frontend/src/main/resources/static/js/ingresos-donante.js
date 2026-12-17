// Maneja el switcheo entre donante humano y juridico
// Permite agregar o quitar representantes

// Copia las credenciales generadas en el alta del donante.
(function () {
    var boton = document.querySelector('[data-copiar-credenciales]');
    if (!boton) { return; }

    var ETIQUETA_NORMAL = '<i class="bi bi-clipboard"></i> Copiar credenciales';

    boton.addEventListener('click', function () {
        var credenciales = Array.prototype.slice
            .call(document.querySelectorAll('[data-credencial]'))
            .map(function (input) { return input.value; })
            .join('\n');

        var copiado = navigator.clipboard && navigator.clipboard.writeText
            ? navigator.clipboard.writeText(credenciales)
            : Promise.reject();

        copiado.then(function () {
            boton.innerHTML = '<i class="bi bi-check-lg"></i> Credenciales copiadas';
            setTimeout(function () { boton.innerHTML = ETIQUETA_NORMAL; }, 2500);
        }).catch(function () {
            boton.textContent = 'No se pudo copiar: copiá los datos a mano';
            setTimeout(function () { boton.innerHTML = ETIQUETA_NORMAL; }, 2500);
        });
    });
})();

(function () {
    var selector = document.getElementById('tipoDonante');
    if (!selector) { return; }

    function actualizarPanel() {
        document.querySelectorAll('[data-tipo-panel]').forEach(function (panel) {
            panel.hidden = panel.getAttribute('data-tipo-panel') !== selector.value;
        });
    }

    selector.addEventListener('change', actualizarPanel);
    actualizarPanel();

    var container = document.querySelector('[data-representantes-container]');
    if (!container) { return; }

    function tarjetas() {
        return Array.prototype.slice.call(container.querySelectorAll('[data-representante]'));
    }

    function reindexar() {
        tarjetas().forEach(function (card, i) {
            card.querySelectorAll('[name], [id], [for]').forEach(function (el) {
                ['name', 'id', 'for'].forEach(function (attr) {
                    var valor = el.getAttribute(attr);
                    if (valor) {
                        el.setAttribute(attr, valor
                            .replace(/representantes\[\d+\]/, 'representantes[' + i + ']')
                            .replace(/representantes\d+\./, 'representantes' + i + '.'));
                    }
                });
            });
            var titulo = card.querySelector('[data-representante-titulo]');
            if (titulo) { titulo.textContent = 'Representante ' + (i + 1); }
        });
    }

    function agregarRepresentante() {
        var cards = tarjetas();
        var clon = cards[cards.length - 1].cloneNode(true);

        clon.querySelectorAll('.dt-form-error').forEach(function (error) { error.remove(); });
        clon.querySelectorAll('.is-invalid').forEach(function (el) { el.classList.remove('is-invalid'); });
        clon.querySelectorAll('input').forEach(function (input) { input.value = ''; });

        cards[cards.length - 1].after(clon);
        reindexar();
    }

    function quitarRepresentante(card) {
        if (tarjetas().length <= 1) { return; }
        card.remove();
        reindexar();
    }

    document.addEventListener('click', function (e) {
        if (e.target.closest('[data-agregar-representante]')) {
            e.preventDefault();
            agregarRepresentante();
            return;
        }
        var quitar = e.target.closest('[data-quitar-representante]');
        if (quitar) {
            e.preventDefault();
            quitarRepresentante(quitar.closest('[data-representante]'));
        }
    });
})();
