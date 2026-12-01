// Iconos propios GIDS (rejilla 24, trazo 2, esquinas rectas). Inserta un sprite <symbol> en el documento.
(function () {
  var P = {
    leer: '<path d="M3 5h7a2 2 0 0 1 2 2v13a2 2 0 0 0-2-2H3z"/><path d="M21 5h-7a2 2 0 0 0-2 2v13a2 2 0 0 1 2-2h7z"/>',
    jugar: '<path d="M9 3h6v6h6v6h-6v6H9v-6H3V9h6z"/>',
    saber: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c4 3.5 4 14.500 0 18M12 3c-4 3.500-4 14.500 0 18"/>',
    oir: '<path d="M4 10v4M8 6v12M12 3v18M16 8v8M20 11v2"/>',
    ia: '<circle cx="6" cy="6" r="2.500"/><circle cx="18" cy="7" r="2.500"/><circle cx="12" cy="18" r="2.500"/><path d="M8.200 7l7.500.5M7 8.300l4 7.500M16.800 9.200l-3.600 6.800"/>',
    lab: '<path d="M9 3h6M10 3v6L4 19a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2l-6-10V3"/><path d="M7.500 15h9"/>',
    tools: '<path d="M3.500 18a9 9 0 1 1 17 0"/><path d="M12 18l4-6"/><circle cx="12" cy="18" r="1"/>',
    sistema: '<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>',
    buscar: '<circle cx="10" cy="10" r="6"/><path d="M15 15l5 5"/>',
    inicio: '<path d="M3 11l9-8 9 8M5 10v11h14V10"/>',
    atras: '<path d="M15 5l-7 7 7 7"/>',
    mas: '<path d="M12 4v16M4 12h16"/>',
    enviar: '<path d="M3 12h15M12 5l7 7-7 7"/>',
    copiar: '<path d="M8 8h12v13H8z"/><path d="M4 16V3h12"/>',
    nota: '<path d="M5 3h14v18H5z"/><path d="M8 8h8M8 12h8M8 16h4"/>',
    parar: '<path d="M6 6h12v12H6z"/>',
    bat: '<path d="M3 8h15v8H3zM18 11h3v2h-3z"/>',
    temp: '<path d="M10 14V4h4v10a4 4 0 1 1-4 0z"/>',
    ram: '<path d="M3 8h18v8H3zM7 8v8M11 8v8M15 8v8M19 8v8"/>',
    disco: '<path d="M4 6h16v12H4z"/><path d="M4 14h16"/><circle cx="17" cy="16" r=".8"/>',
    abajo: '<path d="M6 9l6 6 6-6"/>',
    derecha: '<path d="M9 5l7 7-7 7"/>',
    play: '<path d="M7 4l13 8-13 8z"/>',
    estrella: '<path d="M12 3l2.800 5.800 6.200.8-4.500 4.300 1.100 6.100L12 17.200 6.400 20l1.100-6.100L3 9.600l6.200-.8z"/>'
  };
  var s = '<svg xmlns="http://www.w3.org/2000/svg" style="display:none">';
  for (var k in P) s += '<symbol id="i-' + k + '" viewBox="0 0 24 24">' + P[k] + '</symbol>';
  s += '</svg>';
  document.addEventListener('DOMContentLoaded', function () { document.body.insertAdjacentHTML('afterbegin', s); });
  window.ic = function (n) { return '<svg class="i"><use href="#i-' + n + '"/></svg>'; };
})();
