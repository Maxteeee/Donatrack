(() => {
    let timer;
    let enCurso = false;
    const panel = () => document.getElementById('seguimientoImportaciones');
    const activo = () => panel()?.dataset.activa === 'true';
    function programar() {
        clearTimeout(timer);
        if (!document.hidden && activo() && !enCurso) timer = setTimeout(actualizar, 3000);
    }
    async function actualizar() {
        if (document.hidden || !activo() || enCurso) return;
        enCurso = true;
        try {
            const respuesta = await fetch(panel().dataset.url, {
                headers: { 'X-Requested-With': 'XMLHttpRequest' }, cache: 'no-store',
                signal: AbortSignal.timeout(15000)
            });
            if (!respuesta.ok || respuesta.redirected) throw new Error('Seguimiento no disponible');
            const documento = new DOMParser().parseFromString(await respuesta.text(), 'text/html');
            const nuevo = documento.getElementById('seguimientoImportaciones');
            if (!nuevo) throw new Error('Respuesta inválida');
            panel().replaceWith(nuevo);
            document.getElementById('errorSeguimiento').hidden = true;
        } catch (_) {
            document.getElementById('errorSeguimiento').hidden = false;
        } finally {
            enCurso = false;
            programar();
        }
    }
    document.addEventListener('visibilitychange', programar);
    window.addEventListener('pagehide', () => clearTimeout(timer));
    window.addEventListener('pageshow', programar);
    programar();
})();
