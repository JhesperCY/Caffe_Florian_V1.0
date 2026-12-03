function actualizarTotalCatering(tipo) {
  const seleccionado = document.querySelector(`input[name="servicioCatering_${tipo}"]:checked`);
  const precioUnitario = parseFloat(seleccionado.dataset.precio);
  const campoPersonas = document.getElementById(`cateringPersonas_${tipo}`);
  const personas = Number(campoPersonas.value);
  const total = precioUnitario * personas;
  document.getElementById(`totalCatering_${tipo}`).textContent = 'S/ ' + total.toFixed(2);
}

function obtenerSeleccionados(selectorClase) {
  return Array.from(document.querySelectorAll(selectorClase + ':checked')).map(el => el.dataset.etiqueta);
}

function agregarCateringAlCarrito(tipo, nombreEvento) {
  const seleccionado = document.querySelector(`input[name="servicioCatering_${tipo}"]:checked`);
  const precioUnitario = parseFloat(seleccionado.dataset.precio);
  const campoPersonas = document.getElementById(`cateringPersonas_${tipo}`);
  if (!campoPersonas.reportValidity()) return;
  const personas = campoPersonas.valueAsNumber;
  const total = precioUnitario * personas;

  const postres = obtenerSeleccionados(`.catering-postre-${tipo}`);
  const cafes = obtenerSeleccionados(`.catering-cafe-${tipo}`);
  const preparaciones = obtenerSeleccionados(`.catering-prep-${tipo}`);
  const alergias = obtenerSeleccionados(`.catering-alergia-${tipo}`);

  const nombre = nombreEvento + ' - ' + seleccionado.labels[0].textContent.trim() + ' x' + personas + ' personas';
  const preferencias = [
    postres.length ? 'Postres: ' + postres.join(', ') : '',
    cafes.length ? 'Café: ' + cafes.join(', ') : '',
    preparaciones.length ? 'Preparación: ' + preparaciones.join(', ') : '',
    alergias.length ? 'Restricciones: ' + alergias.join(', ') : ''
  ].filter(Boolean).join(' | ');

  const claveModal = 'modalCatering' + tipo.charAt(0).toUpperCase() + tipo.slice(1);
  const modal = document.getElementById(claveModal);
  const idProducto = parseInt(modal.dataset.productoId, 10);

  if (agregarAlCarrito(nombre, total, idProducto, modal.dataset.stock,
      { plan: seleccionado.value, personas, preferencias })) {
    bootstrap.Modal.getInstance(modal)?.hide();
  }
}


document.querySelectorAll('.modal[id^="modalCatering"]').forEach(modal => {
  modal.addEventListener('show.bs.modal', evento => {
    modal.dataset.productoId = evento.relatedTarget?.dataset.productoId ?? '';
    modal.dataset.stock = evento.relatedTarget?.dataset.stock ?? '';
  });
});
