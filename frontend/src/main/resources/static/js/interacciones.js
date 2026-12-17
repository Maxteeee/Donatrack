// Confirmación de cierre de sesión y antireenvío del logout.
//
// Delegación en document: la sidebar se renderiza dos veces (escritorio y offcanvas mobile), así
// que un listener por botón duplicaría el handler, y hay dos forms de logout en el DOM.
(function () {
    var modal = document.getElementById('dtLogoutModal');
    var botonAceptar = document.querySelector('[data-confirmar-logout-aceptar]');

    if (!modal || !botonAceptar) {
        return;
    }

    var dialogo = bootstrap.Modal.getOrCreateInstance(modal);
    var titulo = document.getElementById('dtLogoutModalLabel');

    // Cuál de los dos forms se clickeó. El modal es uno solo, pero los forms son dos.
    var formPendiente = null;

    document.addEventListener('click', function (evento) {
        var boton = evento.target.closest('[data-confirmar-logout]');
        if (!boton) {
            return;
        }
        evento.preventDefault();

        formPendiente = boton.closest('form');

        // La pregunta vive en el atributo del botón, así el modal no duplica la copia.
        if (titulo && boton.dataset.confirmarLogout) {
            titulo.textContent = boton.dataset.confirmarLogout;
        }

        // En mobile el logout vive dentro del offcanvas: si no se cierra, el modal queda apilado
        // sobre dos backdrops. Se espera a que termine de cerrarse para mostrarlo.
        var offcanvas = boton.closest('.offcanvas');
        if (offcanvas) {
            var instancia = bootstrap.Offcanvas.getInstance(offcanvas);
            offcanvas.addEventListener(
                'hidden.bs.offcanvas',
                function alCerrar() {
                    dialogo.show();
                },
                { once: true });
            if (instancia) {
                instancia.hide();
            } else {
                dialogo.show();
            }
        } else {
            dialogo.show();
        }
    });

    botonAceptar.addEventListener('click', function () {
        if (formPendiente) {
            formPendiente.requestSubmit();
        }
    });

    // Antireenvío: una vez confirmado, el logout se está ejecutando y el botón se deshabilita.
    document.addEventListener('submit', function (evento) {
        var form = evento.target.closest('[data-confirmar-logout]');
        if (!form) {
            return;
        }
        var boton = form.querySelector('button');
        if (boton) {
            boton.disabled = true;
        }
    });
})();

// Estado visual de las cards expandibles de donaciones.
(function () {
    document.querySelectorAll('.dt-donacion-card__detalle').forEach(function (detalle) {
        var boton = document.querySelector(
            '[data-bs-target="#' + detalle.id + '"].dt-donacion-card__toggle');
        if (!boton) {
            return;
        }

        var texto = boton.querySelector('span');

        function cambiarTexto(nuevoTexto) {
            if (!texto || texto.textContent === nuevoTexto) {
                return;
            }
            if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
                texto.textContent = nuevoTexto;
                return;
            }
            texto.animate(
                [
                    { opacity: 1, transform: 'translateY(0)' },
                    { opacity: 0, transform: 'translateY(-4px)' }
                ],
                { duration: 100, easing: 'ease-out', fill: 'forwards' })
                .finished
                .then(function () {
                    texto.textContent = nuevoTexto;
                    texto.animate(
                        [
                            { opacity: 0, transform: 'translateY(4px)' },
                            { opacity: 1, transform: 'translateY(0)' }
                        ],
                        { duration: 160, easing: 'ease-out', fill: 'forwards' });
                });
        }

        detalle.addEventListener('show.bs.collapse', function () {
            boton.setAttribute('aria-expanded', 'true');
            boton.classList.add('is-open');
            cambiarTexto('Ocultar detalle');
        });

        detalle.addEventListener('hide.bs.collapse', function () {
            boton.setAttribute('aria-expanded', 'false');
            boton.classList.remove('is-open');
            cambiarTexto('Ver detalle');
        });
    });
})();

// Visor ampliado de fotos dentro de las cards de donaciones.
(function () {
    var modalElement = document.getElementById('dtFotoModal');
    if (!modalElement) {
        return;
    }

    var modal = bootstrap.Modal.getOrCreateInstance(modalElement);
    var imagen = document.getElementById('dtFotoModalImagen');
    var titulo = document.getElementById('dtFotoModalTitulo');

    document.addEventListener('click', function (evento) {
        var boton = evento.target.closest('[data-dt-abrir-foto]');
        if (!boton) {
            return;
        }
        evento.preventDefault();

        var fuente = boton.dataset.fotoSrc;
        var textoAlternativo = boton.dataset.fotoAlt || 'Foto ampliada';
        var textoTitulo = boton.dataset.fotoTitulo || 'Foto';

        if (imagen) {
            imagen.src = fuente;
            imagen.alt = textoAlternativo;
        }
        if (titulo) {
            titulo.textContent = textoTitulo;
        }
        modal.show();
    });

    modalElement.addEventListener('hidden.bs.modal', function () {
        if (imagen) {
            imagen.removeAttribute('src');
            imagen.alt = '';
        }
    });
})();

(function () {
    function tamanio(bytes) {
        return bytes >= 1048576
            ? (bytes / 1048576).toFixed(1) + ' MB'
            : Math.max(1, Math.round(bytes / 1024)) + ' KB';
    }

    function mostrar(input) {
        var zona = input.closest('.eb-upload-zone');
        var campo = zona.parentElement;
        var texto = zona.querySelector('.eb-upload-zone__text');
        var anterior = campo.querySelector('.eb-upload-lista');

        if (anterior) {
            anterior.querySelectorAll('img').forEach(function (imagen) {
                URL.revokeObjectURL(imagen.src);
            });
            anterior.remove();
        }

        texto.dataset.original = texto.dataset.original || texto.textContent;
        if (!input.files.length) {
            texto.textContent = texto.dataset.original;
            return;
        }

        var lista = document.createElement('ul');
        lista.className = 'eb-upload-lista';
        lista.setAttribute('aria-label', 'Fotos seleccionadas');
        Array.from(input.files).forEach(function (archivo, indice) {
            var item = document.createElement('li');
            item.className = 'eb-upload-lista__item';

            var imagen = document.createElement('img');
            imagen.className = 'eb-upload-lista__img';
            imagen.alt = '';
            imagen.src = URL.createObjectURL(archivo);

            var nombre = document.createElement('span');
            nombre.className = 'eb-upload-lista__nombre';
            nombre.textContent = archivo.name;

            var peso = document.createElement('span');
            peso.className = 'eb-upload-lista__tamanio';
            peso.textContent = tamanio(archivo.size);

            var quitar = document.createElement('button');
            quitar.type = 'button';
            quitar.className = 'eb-upload-lista__quitar';
            quitar.setAttribute('aria-label', 'Quitar ' + archivo.name);
            quitar.innerHTML = '<i class="bi bi-x-lg" aria-hidden="true"></i>';
            quitar.addEventListener('click', function () {
                var restantes = new DataTransfer();
                Array.from(input.files).forEach(function (otro, posicion) {
                    if (posicion !== indice) {
                        restantes.items.add(otro);
                    }
                });
                input.files = restantes.files;
                mostrar(input);
            });

            item.append(imagen, nombre, peso, quitar);
            lista.append(item);
        });
        campo.append(lista);

        texto.textContent = input.files.length === 1
            ? '1 foto seleccionada · hacé clic para cambiarla'
            : input.files.length + ' fotos seleccionadas · hacé clic para cambiarlas';
    }

    document.addEventListener('change', function (evento) {
        if (evento.target.matches && evento.target.matches('.eb-upload-zone__input')) {
            mostrar(evento.target);
        }
    });

    document.addEventListener('hidden.bs.collapse', function (evento) {
        evento.target.querySelectorAll('.eb-upload-zone__input').forEach(function (input) {
            input.value = '';
            mostrar(input);
        });
    });
})();
