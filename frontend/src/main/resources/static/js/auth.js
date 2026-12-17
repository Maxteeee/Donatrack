(function () {
    'use strict';

    var OUTER_INDEX_RE = /^(representantes\[)\d+(\])/;

    function authForms() {
        return Array.prototype.slice.call(document.querySelectorAll('form'))
            .filter(function (form) {
                return form && !form.hasAttribute('data-no-ux') && !!form.closest('.dt-auth-card');
            });
    }

    /* ---------- Helpers UX ---------- */

    function soloDigitos(str) {
        return (str || '').replace(/\D/g, '');
    }

    function aplicarMascaraFecha(input) {
        var v = soloDigitos(input.value).slice(0, 8);
        var out = '';
        if (v.length > 0) out += v.substring(0, 2);
        if (v.length >= 3) out += '/' + v.substring(2, 4);
        else if (v.length == 2) out += '/';
        if (v.length >= 5) out += '/' + v.substring(4, 8);
        else if (v.length == 4) out += '/';
        input.value = out;
    }

    function aplicarMascaraTelefono(input) {
        var v = soloDigitos(input.value);
        if (v.length === 0) { input.value = ''; return; }
        if (v.startsWith('54')) {
            v = v.slice(2);
        }
        v = v.slice(0, 11);
        var out = '+54';
        if (v.length === 0) { input.value = out; return; }
        out += ' 9';
        if (v.length > 1) {
            var a = v.slice(1, 3);
            out += ' ' + a;
            if (v.length > 3) {
                var b = v.slice(3, 7);
                out += ' ' + b;
                if (v.length > 7) {
                    var c = v.slice(7, 11);
                    out += ' ' + c;
                }
            }
        }
        input.value = out;
    }

    function normalizarTelefono(input) {
        var v = (input.value || '').trim();
        if (v === '') return;
        input.value = v.replace(/\s+/g, ' ');
    }

    function soloNumerosInput(input) {
        input.value = soloDigitos(input.value);
    }

    function normalizarEmail(input) {
        if (!input.value) return;
        input.value = input.value.trim().toLowerCase();
    }

    function esFechaInput(input) {
        if (!input || input.matches('[data-fecha-libre]')) return false;
        var id = (input.name || input.id || '').toLowerCase();
        return input.matches('[data-mask-fecha]')
            || id.includes('fecha')
            || (input.placeholder || '').includes('dd/mm/aaaa');
    }

    function esTelefonoInput(input) {
        if (!input) return false;
        var id = (input.name || input.id || '').toLowerCase();
        return input.matches('[data-mask-telefono]')
            || input.type === 'tel'
            || id.includes('telefono');
    }

    function esNumeroDocumentoInput(input) {
        if (!input || input.matches('[data-numero-libre]')) return false;
        var id = (input.name || input.id || '').toLowerCase();
        return input.matches('[data-solo-numeros]')
            || input.type === 'number'
            || id.includes('documento')
            || id.includes('altura');
    }

    function esNombreInput(input) {
        if (!input) return false;
        var id = (input.name || input.id || '').toLowerCase();
        return input.matches('[data-capitalize]')
            || /nombre|apellido|calle|ciudad|provincia|razon|rubro/.test(id);
    }

    function capitalizarNombre(input) {
        if (!input.value) return;
        var v = input.value.trim().replace(/\s+/g, ' ');
        if (v === '') { input.value = v; return; }
        input.value = v.toLowerCase().replace(/(^|\s)\S/g, function (t) { return t.toUpperCase(); });
    }

    function togglePassword(btn) {
        var input = btn.previousElementSibling;
        if (!input || input.tagName !== 'INPUT') {
            var parent = btn.parentElement;
            if (parent) {
                input = parent.querySelector('input[type="password"], input[type="text"]');
            }
        }
        if (!input || input.tagName !== 'INPUT') return;
        var icon = btn.querySelector('i');
        if (input.type === 'password') {
            input.type = 'text';
            btn.setAttribute('aria-pressed', 'true');
            btn.setAttribute('aria-label', 'Ocultar contraseña');
            btn.setAttribute('title', 'Ocultar contraseña');
            if (icon) {
                icon.classList.remove('bi-eye');
                icon.classList.add('bi-eye-slash');
            }
        } else {
            input.type = 'password';
            btn.setAttribute('aria-pressed', 'false');
            btn.setAttribute('aria-label', 'Mostrar contraseña');
            btn.setAttribute('title', 'Mostrar/Ocultar contraseña');
            if (icon) {
                icon.classList.remove('bi-eye-slash');
                icon.classList.add('bi-eye');
            }
        }
    }

    function focusearPrimerError(form) {
        var first = form.querySelector('.is-invalid, :invalid');
        if (!first) return;
        try { first.focus({ preventScroll: false }); } catch (e) { first.focus(); }
        first.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    function prevenirDobleSubmit(form) {
        if (form.dataset.submitting === 'true') return true;
        form.dataset.submitting = 'true';
        var btn = form.querySelector('button[type="submit"]');
        if (btn) {
            btn.disabled = true;
            btn.dataset.originalText = btn.dataset.originalText || btn.textContent;
            btn.textContent = 'Enviando...';
        }
        return false;
    }

    /* ---------- Validación ---------- */

    function aplicarValidezDinamica(form) {
        form.querySelectorAll('[data-confirm-password]').forEach(function (confirmar) {
            confirmar.setCustomValidity('');
            var clave = form.querySelector('[data-password]');
            if (clave && confirmar.value !== clave.value) {
                confirmar.setCustomValidity('Las contraseñas no coinciden');
            }
        });

        form.querySelectorAll('[data-representante]').forEach(function (card) {
            var email = card.querySelector('[data-rep-email]');
            if (!email) { return; }
            email.setCustomValidity('');
            var telefono = card.querySelector('[data-rep-telefono]');
            var hayEmail = email.value.trim() !== '';
            var hayTelefono = telefono && telefono.value.trim() !== '';
            if (!hayEmail && !hayTelefono) {
                email.setCustomValidity('Agregá un correo o un teléfono para el representante');
            }
        });
    }

    function onSubmit(e) {
        e.preventDefault();
        e.stopPropagation();
        var form = e.target;
        aplicarValidezDinamica(form);
        if (!form.checkValidity()) {
            form.reportValidity();
            focusearPrimerError(form);
            return;
        }
        if (prevenirDobleSubmit(form)) {
            return;
        }
        form.submit();
    }

    /* ---------- Renumerado de índices ---------- */

    function reindexarRepresentantes(container) {
        var cards = Array.prototype.slice.call(container.querySelectorAll('[data-representante]'));
        cards.forEach(function (card, i) {
            card.querySelectorAll('[name]').forEach(function (el) {
                el.name = el.name.replace(OUTER_INDEX_RE, '$1' + i + '$2');
            });
        });
        cards.forEach(function (card) {
            var btn = card.querySelector('[data-remove-representante]');
            if (btn) { btn.disabled = cards.length === 1; }
        });
    }

    /* ---------- Alta / baja de representantes ---------- */

    function limpiarClon(root) {
        root.removeAttribute('id');
        root.querySelectorAll('input').forEach(function (el) {
            el.value = '';
            el.removeAttribute('id');
            el.setCustomValidity('');
        });
        root.querySelectorAll('.dt-auth-error').forEach(function (el) {
            el.textContent = '';
        });
    }

    function agregarRepresentante() {
        var container = document.querySelector('[data-representantes-container]');
        if (!container) { return; }
        var cards = container.querySelectorAll('[data-representante]');
        if (cards.length === 0) { return; }
        var ultimo = cards[cards.length - 1];
        var clon = ultimo.cloneNode(true);
        limpiarClon(clon);
        ultimo.after(clon);
        reindexarRepresentantes(container);
    }

    function quitarRepresentante(boton) {
        var card = boton.closest('[data-representante]');
        if (!card) { return; }
        var container = document.querySelector('[data-representantes-container]');
        if (!container || container.querySelectorAll('[data-representante]').length <= 1) { return; }
        card.remove();
        reindexarRepresentantes(container);
    }

    /* ---------- Init ---------- */

    document.addEventListener('click', function (e) {
        var target = e.target;

        var btnAddRep = target.closest('[data-add-representante], [data-agregar-representante]');
        if (btnAddRep && btnAddRep.closest('.dt-auth-card')) {
            e.preventDefault();
            agregarRepresentante();
            return;
        }

        var btnRemoveRep = target.closest('[data-remove-representante], [data-quitar-representante]');
        if (btnRemoveRep && btnRemoveRep.closest('.dt-auth-card') && !btnRemoveRep.disabled) {
            e.preventDefault();
            quitarRepresentante(btnRemoveRep);
            return;
        }

        var btnToggle = target.closest('[data-toggle-password]');
        if (btnToggle && btnToggle.closest('.dt-auth-card')) {
            e.preventDefault();
            togglePassword(btnToggle);
        }
    });

    document.addEventListener('input', function (e) {
        var target = e.target;
        if (!target || !target.matches('input')) return;

        if (esFechaInput(target)) {
            aplicarMascaraFecha(target);
            return;
        }

        if (esTelefonoInput(target)) {
            aplicarMascaraTelefono(target);
            return;
        }

        if (esNumeroDocumentoInput(target)) {
            var start = target.selectionStart;
            var end = target.selectionEnd;
            soloNumerosInput(target);
            try { target.setSelectionRange(start, end); } catch (ex) {}
        }
    });

    document.addEventListener('blur', function (e) {
        var target = e.target;
        if (!target || !target.matches('input')) return;

        if (esTelefonoInput(target)) {
            normalizarTelefono(target);
            return;
        }

        if (target.matches('[type="email"]')) {
            normalizarEmail(target);
            return;
        }

        if (esNombreInput(target)) {
            capitalizarNombre(target);
        }
    }, true);

    document.addEventListener('DOMContentLoaded', function () {
        authForms().forEach(function (form) {
            form.addEventListener('submit', onSubmit);
        });

        document.querySelectorAll('[data-representantes-container]').forEach(reindexarRepresentantes);

        document.querySelectorAll('input[autocomplete]').forEach(function (input) {
            // keep existing
        });
    });
})();
