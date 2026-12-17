// Solo las necesidades recurrentes se repiten: al elegir "Extraordinaria" se ocultan
// los campos de periodo y quedan deshabilitados, así no se envían. Los valores se
// conservan por si el usuario vuelve a elegir "Recurrente".
(function () {
    var tipo = document.getElementById('nec-tipo');
    if (!tipo) { return; }

    function actualizar() {
        var extraordinaria = tipo.value === 'EXTRAORDINARIA';
        document.querySelectorAll('[data-solo-recurrentes]').forEach(function (grupo) {
            grupo.hidden = extraordinaria;
        });
        document.querySelectorAll('[data-solo-recurrentes] input, [data-solo-recurrentes] select')
            .forEach(function (control) {
                control.disabled = extraordinaria;
            });
    }

    tipo.addEventListener('change', actualizar);
    actualizar();

    var formulario = document.getElementById('nec-registro');
    var modalElemento = document.getElementById('nec-confirmacion');
    var mensaje = document.getElementById('nec-confirmacion-mensaje');
    var confirmar = document.getElementById('nec-confirmar');
    if (!formulario || !modalElemento || !mensaje || !confirmar) { return; }

    var botonRegistro = formulario.querySelector('[type="submit"]');
    var confirmado = false;
    var enviando = false;
    var modal = window.bootstrap ? bootstrap.Modal.getOrCreateInstance(modalElemento) : null;

    formulario.addEventListener('submit', function (evento) {
        if (enviando) {
            evento.preventDefault();
            return;
        }
        if (!formulario.reportValidity()) {
            evento.preventDefault();
            return;
        }
        if (!confirmado) {
            mensaje.textContent = tipo.value === 'RECURRENTE'
                ? 'La cantidad indicada será el objetivo de cada período. Si la modificás después, el cambio se aplicará a partir del próximo período; el objetivo del período actual se mantendrá.'
                : 'La cantidad quedará fija al crear esta necesidad. Podrás editar la descripción, pero para solicitar una cantidad diferente tendrás que crear una nueva necesidad.';
            if (modal) {
                evento.preventDefault();
                modal.show();
                return;
            }
            if (!window.confirm('¿Confirmás la creación de esta necesidad?\n\n' + mensaje.textContent)) {
                evento.preventDefault();
                return;
            }
        }
        enviando = true;
        botonRegistro.disabled = true;
        confirmar.disabled = true;
    });

    confirmar.addEventListener('click', function () {
        if (enviando) { return; }
        confirmado = true;
        modal.hide();
        formulario.requestSubmit();
        confirmado = false;
    });
    modalElemento.addEventListener('shown.bs.modal', function () {
        modalElemento.querySelector('[data-bs-dismiss="modal"]').focus();
    });
    modalElemento.addEventListener('hidden.bs.modal', function () {
        if (!enviando) { botonRegistro.focus(); }
    });
})();
