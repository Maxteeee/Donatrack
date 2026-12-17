document.addEventListener('DOMContentLoaded', () => {
    const buscador = document.getElementById('buscador-entidad');
    const filtroCategoria = document.getElementById('filtro-categoria');
    const grid = document.getElementById('entidades-grid');
    const sinResultados = document.getElementById('entidades-sin-resultados');

    if (!buscador || !filtroCategoria || !grid) {
        return;
    }

    const cards = Array.from(grid.querySelectorAll('.dt-entidad-card'));

    function aplicarFiltros() {
        const texto = buscador.value.trim().toLowerCase();
        const categoria = filtroCategoria.value;
        let visibles = 0;

        cards.forEach((card) => {
            const coincideTexto = card.dataset.nombre.toLowerCase().includes(texto);
            const categorias = (card.dataset.categorias || '').split('|');
            const coincideCategoria = !categoria || categorias.includes(categoria);
            const mostrar = coincideTexto && coincideCategoria;

            card.style.display = mostrar ? '' : 'none';
            if (mostrar) visibles++;
        });

        if (sinResultados) {
            sinResultados.hidden = visibles > 0 || cards.length === 0;
        }
    }

    buscador.addEventListener('input', aplicarFiltros);
    filtroCategoria.addEventListener('change', aplicarFiltros);
});
