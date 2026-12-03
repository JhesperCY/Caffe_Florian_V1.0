let cotizacionActual = null;
let enviandoCompra = false;
const claveCompraPendiente = 'compraPendiente:' + usuarioCarrito;
const claveTarjeta = 'tarjetaTerminacion:' + usuarioCarrito;
let reemplazandoTarjeta = false;

function formatMoney(valor) {
  return 'S/ ' + Number(valor).toFixed(2);
}

function modalCompra(id) {
  return bootstrap.Modal.getOrCreateInstance(document.getElementById(id));
}

function abrirDespuesDeCerrar(elemento, instancia, siguiente, evento) {
  if (!elemento.classList.contains('show') || !instancia) {
    siguiente();
    return;
  }
  elemento.addEventListener(evento, siguiente, { once: true });
  instancia.hide();
}

function itemsCheckout() {
  return carrito.map(({ idProducto, cantidad, plan, personas, preferencias }) =>
    ({ idProducto, cantidad, plan, personas, preferencias }));
}

function compraPendiente() {
  try {
    return JSON.parse(sessionStorage.getItem(claveCompraPendiente));
  } catch {
    return null;
  }
}

function mostrarCotizacion(cotizacion) {
  cotizacionActual = cotizacion;
  const resumen = document.getElementById('resumenItems');
  resumen.replaceChildren();
  for (const item of cotizacion.items) {
    const fila = document.createElement('div');
    fila.className = 'd-flex justify-content-between gap-3 mb-2';
    const nombre = document.createElement('span');
    nombre.textContent = item.nombre + ' × ' + item.cantidad;
    if (item.personalizacion) {
      const detalle = document.createElement('small');
      detalle.className = 'text-muted d-block';
      detalle.textContent = item.personalizacion;
      nombre.append(detalle);
    }
    const importe = document.createElement('span');
    importe.className = 'text-nowrap';
    importe.textContent = formatMoney(item.subtotal);
    fila.append(nombre, importe);
    resumen.append(fila);
  }
  document.getElementById('resumenTotal').textContent = formatMoney(cotizacion.total);
  document.getElementById('confirmarTotal').textContent = formatMoney(cotizacion.total);
}

async function solicitarCompra(ruta, datos) {
  const token = document.querySelector('meta[name="_csrf"]').content;
  const cabecera = document.querySelector('meta[name="_csrf_header"]').content;
  const respuesta = await fetch(ruta, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [cabecera]: token },
    body: JSON.stringify(datos),
    signal: AbortSignal.timeout(20000)
  });
  if (respuesta.redirected || respuesta.status === 401 || respuesta.status === 403) {
    window.location.href = '/login?requiereLogin';
    throw new Error('Inicia sesión para continuar.');
  }
  const resultado = await respuesta.json();
  if (!respuesta.ok) {
    const error = new Error(resultado.mensaje || 'No se pudo procesar la compra.');
    error.rechazado = respuesta.status >= 400 && respuesta.status < 500;
    error.cotizacion = resultado.cotizacion;
    throw error;
  }
  return resultado;
}

async function abrirResumenCompra() {
  if (!usuarioCarrito) {
    window.location.href = '/login?requiereLogin';
    return;
  }
  if (enviandoCompra) return;
  const pendiente = compraPendiente();
  if (!pendiente && carrito.length === 0) return;

  enviandoCompra = true;
  try {
    mostrarCotizacion(pendiente?.cotizacion ?? await solicitarCompra('/api/pedidos/cotizacion', itemsCheckout()));
    const panel = document.getElementById('carritoOffcanvas');
    abrirDespuesDeCerrar(panel, bootstrap.Offcanvas.getInstance(panel), () => {
      if (pendiente) {
        prepararConfirmacion(pendiente);
        modalCompra('modalConfirmarCompra').show();
      } else {
        modalCompra('modalResumenCompra').show();
      }
    }, 'hidden.bs.offcanvas');
  } catch (error) {
    alert(error.rechazado ? error.message : 'No se pudo cotizar el carrito. Intenta de nuevo.');
  } finally {
    enviandoCompra = false;
  }
}

function estadoConfirmacion(mensaje = '') {
  const aviso = document.getElementById('avisoCompra');
  aviso.textContent = mensaje;
  aviso.hidden = !mensaje;
}

function leerTarjeta() {
  const valor = localStorage.getItem(claveTarjeta);
  return /^[0-9]{4}$/.test(valor) ? valor : null;
}

function limpiarCamposTarjeta() {
  for (const id of ['tarjetaNumero', 'tarjetaVence', 'tarjetaCodigo']) {
    document.getElementById(id).value = '';
  }
}

function actualizarTarjeta(pendiente = compraPendiente()) {
  const activa = document.getElementById('pagoTarjeta').checked;
  const terminacion = pendiente ? pendiente.pedido.tarjetaTerminacion : leerTarjeta();
  document.getElementById('tarjetaResumen').textContent = terminacion ? '•••• ' + terminacion : '';
  document.getElementById('panelTarjeta').hidden = !activa || Boolean(pendiente);
  const capturar = activa && !pendiente && (!terminacion || reemplazandoTarjeta);
  document.getElementById('datosTarjeta').hidden = !capturar;
  document.getElementById('btnCambiarTarjeta').hidden = !activa || !terminacion || capturar || Boolean(pendiente);
}

function guardarTarjeta() {
  if (!usuarioCarrito || compraPendiente() || !document.getElementById('pagoTarjeta').checked) return;
  const numero = document.getElementById('tarjetaNumero');
  const vence = document.getElementById('tarjetaVence');
  const codigo = document.getElementById('tarjetaCodigo');
  const digitos = numero.value.replace(/\s/g, '');
  if (!/^[0-9]{16}$/.test(digitos)) {
    estadoConfirmacion('Ingresa los 16 dígitos de la tarjeta.');
    numero.focus();
    return;
  }
  if (!/^(0[1-9]|1[0-2])\/[0-9]{2}$/.test(vence.value)) {
    estadoConfirmacion('Ingresa un vencimiento en formato MM/AA.');
    vence.focus();
    return;
  }
  const [mes, anio] = vence.value.split('/').map(Number);
  const hoy = new Date();
  if (new Date(2000 + anio, mes, 1) <= hoy) {
    estadoConfirmacion('La tarjeta está vencida. Usa un vencimiento futuro.');
    vence.focus();
    return;
  }
  if (!/^[0-9]{3}$/.test(codigo.value)) {
    estadoConfirmacion('Ingresa el código de seguridad de tres dígitos.');
    codigo.focus();
    return;
  }
  localStorage.setItem(claveTarjeta, digitos.slice(-4));
  limpiarCamposTarjeta();
  reemplazandoTarjeta = false;
  actualizarTarjeta();
  estadoConfirmacion('Tarjeta guardada.');
  document.getElementById('btnPagarFinalizar').focus();
}

function prepararConfirmacion(pendiente) {
  const direccion = document.getElementById('direccionEntrega');
  direccion.readOnly = Boolean(pendiente);
  direccion.value = pendiente?.pedido.direccion ?? direccion.value;
  document.querySelectorAll('input[name="medioPago"]').forEach(medio => {
    medio.disabled = Boolean(pendiente);
    if (pendiente) medio.checked = medio.value === pendiente.pedido.metodoPago;
  });
  document.getElementById('btnPagarFinalizar').textContent = pendiente
    ? 'Verificar compra anterior' : 'Confirmar compra';
  reemplazandoTarjeta = false;
  limpiarCamposTarjeta();
  actualizarTarjeta(pendiente);
  document.getElementById('btnVerResumenActualizado').hidden = true;
  estadoConfirmacion(pendiente ? 'Hay un intento pendiente de verificación. Puedes retomarlo desde aquí.' : '');
}

function irAConfirmacion() {
  prepararConfirmacion(compraPendiente());
  const resumen = document.getElementById('modalResumenCompra');
  abrirDespuesDeCerrar(resumen, modalCompra(resumen.id), () =>
    modalCompra('modalConfirmarCompra').show(), 'hidden.bs.modal');
}

function quitarLineasCompradas(items) {
  for (const compra of items) {
    const indice = carrito.findIndex(item => mismaLinea(item, compra));
    if (indice >= 0) {
      carrito[indice].cantidad -= compra.cantidad;
      if (carrito[indice].cantidad <= 0) carrito.splice(indice, 1);
    }
  }
  guardarCarrito();
  actualizarCarritoUI();
}

async function confirmarPago() {
  const boton = document.getElementById('btnPagarFinalizar');
  if (enviandoCompra || !cotizacionActual) return;

  let pendiente = compraPendiente();
  if (!pendiente) {
    const medio = document.querySelector('input[name="medioPago"]:checked');
    const direccion = document.getElementById('direccionEntrega');
    if (!direccion.value.trim() || !direccion.reportValidity()) {
      estadoConfirmacion('Ingresa la dirección de entrega o del evento.');
      direccion.focus();
      return;
    }
    if (!medio) {
      estadoConfirmacion('Elige un medio de pago.');
      return;
    }
    const tarjetaTerminacion = medio.value === 'TARJETA' ? leerTarjeta() : undefined;
    if (medio.value === 'TARJETA' && (!tarjetaTerminacion || reemplazandoTarjeta)) {
      estadoConfirmacion('Guarda la tarjeta antes de confirmar la compra.');
      document.getElementById('tarjetaNumero').focus();
      return;
    }
    const items = itemsCheckout();
    if (!items.length) return;

    pendiente = {
      pedido: {
        intento: crypto.randomUUID(),
        metodoPago: medio.value,
        tarjetaTerminacion,
        direccion: direccion.value.trim(),
        totalConfirmado: cotizacionActual.total,
        items
      },
      cotizacion: cotizacionActual
    };
    sessionStorage.setItem(claveCompraPendiente, JSON.stringify(pendiente));
  }

  enviandoCompra = true;
  boton.disabled = true;
  estadoConfirmacion('Verificando el pedido…');

  let datos;
  try {
    datos = await solicitarCompra('/api/pedidos', pendiente.pedido);
  } catch (error) {
    if (error.rechazado) {
      sessionStorage.removeItem(claveCompraPendiente);
      prepararConfirmacion(null);
      if (error.cotizacion) {
        mostrarCotizacion(error.cotizacion);
        document.getElementById('btnVerResumenActualizado').hidden = false;
      }
      estadoConfirmacion(error.message);
    } else {
      prepararConfirmacion(pendiente);
      estadoConfirmacion('La respuesta quedó pendiente. Usa «Verificar compra anterior» para consultar el mismo intento.');
    }
    return;
  } finally {
    enviandoCompra = false;
    boton.disabled = false;
  }

  sessionStorage.removeItem(claveCompraPendiente);
  quitarLineasCompradas(pendiente.pedido.items);
  document.getElementById('direccionEntrega').value = '';
  document.querySelectorAll('input[name="medioPago"]').forEach(medio => { medio.checked = false; });
  prepararConfirmacion(null);
  document.getElementById('btnVerResumenActualizado').hidden = true;
  const enlace = document.getElementById('descargarBoleta');
  enlace.href = '/mis-pedidos/' + datos.idPedido + '/boleta.pdf';
  document.getElementById('pedidoConfirmado').textContent = 'Pedido #' + datos.idPedido
    + ' · ' + formatMoney(datos.total);
  const confirmacion = document.getElementById('modalConfirmarCompra');
  abrirDespuesDeCerrar(confirmacion, modalCompra(confirmacion.id), () =>
    modalCompra('modalCompraExitosa').show(), 'hidden.bs.modal');
}

function volverAlResumen() {
  const confirmacion = document.getElementById('modalConfirmarCompra');
  abrirDespuesDeCerrar(confirmacion, modalCompra(confirmacion.id), () =>
    modalCompra('modalResumenCompra').show(), 'hidden.bs.modal');
}

document.getElementById('modalConfirmarCompra')?.addEventListener('hide.bs.modal', evento => {
  if (enviandoCompra) evento.preventDefault();
  else limpiarCamposTarjeta();
});
document.getElementById('modalCompraExitosa')?.addEventListener('hidden.bs.modal', () => {
  if (document.getElementById('listaProductos')) location.reload();
});

document.querySelectorAll('input[name="medioPago"]').forEach(medio => {
  medio.addEventListener('change', () => {
    reemplazandoTarjeta = false;
    limpiarCamposTarjeta();
    actualizarTarjeta();
    estadoConfirmacion();
  });
});
document.getElementById('btnCambiarTarjeta')?.addEventListener('click', () => {
  reemplazandoTarjeta = true;
  actualizarTarjeta();
  document.getElementById('tarjetaNumero').focus();
});
document.getElementById('btnGuardarTarjeta')?.addEventListener('click', guardarTarjeta);
document.getElementById('tarjetaNumero')?.addEventListener('input', evento => {
  const digitos = evento.target.value.replace(/\D/g, '').slice(0, 16);
  evento.target.value = (digitos.match(/.{1,4}/g) ?? []).join(' ');
});
document.getElementById('tarjetaVence')?.addEventListener('input', evento => {
  const digitos = evento.target.value.replace(/\D/g, '').slice(0, 4);
  evento.target.value = digitos.length > 2 ? digitos.slice(0, 2) + '/' + digitos.slice(2) : digitos;
});
document.getElementById('tarjetaCodigo')?.addEventListener('input', evento => {
  evento.target.value = evento.target.value.replace(/\D/g, '').slice(0, 3);
});
