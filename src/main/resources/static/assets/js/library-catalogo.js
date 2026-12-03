const usuarioCarrito = document.querySelector('meta[name="usuario-id"]')?.content;
const claveCarrito = 'carrito:' + (usuarioCarrito || 'visitante');
let carrito = leerCarrito(claveCarrito);

function leerCarrito(clave) {
  try {
    const datos = JSON.parse(localStorage.getItem(clave));
    return Array.isArray(datos) ? datos.filter(item =>
      item && typeof item.nombre === 'string' && Number.isFinite(item.precio)
      && Number.isInteger(item.idProducto) && Number.isInteger(item.cantidad) && item.cantidad > 0
    ) : [];
  } catch {
    return [];
  }
}

if (usuarioCarrito) {
  const pendientes = leerCarrito('carrito:visitante');
  for (const item of pendientes) {
    const existente = carrito.find(linea => mismaLinea(linea, item));
    if (existente) {
      existente.stock = item.stock;
      existente.precio = item.precio;
      existente.cantidad = Math.min(existente.cantidad + item.cantidad, item.stock ?? Infinity);
    } else {
      carrito.push(item);
    }
  }
  if (pendientes.length) {
    guardarCarrito();
    localStorage.removeItem('carrito:visitante');
  }
}

// Las claves anteriores mezclaban los datos de todas las cuentas.
for (const clave of ['carrito', 'tarjetaGuardada', 'ultimaBoleta']) {
  localStorage.removeItem(clave);
}

function mismaLinea(a, b) {
  return a.idProducto === b.idProducto && a.plan === b.plan && a.personas === b.personas
    && a.preferencias === b.preferencias;
}

function limiteDeStock(stock) {
  if (stock === undefined || stock === null || stock === '') return null;
  const n = parseInt(stock, 10);
  return isNaN(n) ? null : n;
}

function llegoAlLimite(item) {
  return item.stock !== undefined && item.stock !== null && item.cantidad >= item.stock;
}

function guardarCarrito() {
  localStorage.setItem(claveCarrito, JSON.stringify(carrito));
}

function actualizarCarritoUI() {
  const carritoItems = document.getElementById('carritoItems');
  const carritoTotal = document.getElementById('carritoTotal');
  const cartCount = document.getElementById('cartCount');
  const totalAmount = document.getElementById('totalAmount');

  if (carrito.length === 0) {
    carritoItems.innerHTML = '<p class="text-center text-muted">El carrito esta vacio</p>';
    carritoTotal.classList.add('d-none');
    cartCount.style.display = 'none';
    return;
  }

  carritoItems.innerHTML = '';
  let total = 0;

  carrito.forEach((item, index) => {
    const subtotal = item.precio * item.cantidad;
    total += subtotal;
    const sinMas = llegoAlLimite(item);
    const fila = document.createElement('div');
    fila.innerHTML = `
    <div class="d-flex justify-content-between align-items-center mb-2 p-2 border-bottom">
      <div>
        <h6 class="mb-0"></h6>
        <small class="text-muted">S/ ${item.precio.toFixed(2)} c/u</small>
        ${sinMas ? '<br><small class="text-danger">Stock maximo alcanzado</small>' : ''}
      </div>
      <div class="d-flex align-items-center gap-2">
        <button class="btn btn-sm btn-outline-secondary" onclick="cambiarCantidad(${index}, -1)">-</button>
        <span>${item.cantidad}</span>
        <button class="btn btn-sm btn-outline-secondary" onclick="cambiarCantidad(${index}, 1)" ${sinMas ? 'disabled' : ''}>+</button>
        <button class="btn btn-sm btn-outline-danger" onclick="eliminarDelCarrito(${index})">
          <i class="fa-solid fa-trash"></i>
        </button>
      </div>
    </div>
  `;
    fila.querySelector('h6').textContent = item.nombre;
    carritoItems.append(fila.firstElementChild);
  });

  totalAmount.textContent = `S/ ${total.toFixed(2)}`;
  carritoTotal.classList.remove('d-none');
  cartCount.textContent = carrito.reduce((sum, item) => sum + item.cantidad, 0);
  cartCount.style.display = 'inline-block';
}

function agregarAlCarrito(nombre, precio, idProducto, stock, configuracion = {}) {
  if (!Number.isInteger(idProducto) || !Number.isFinite(precio)) return false;
  const limite = limiteDeStock(stock);
  const linea = { nombre, precio, cantidad: 1, idProducto, stock: limite, ...configuracion };
  const existingItem = carrito.find(item => mismaLinea(item, linea));

  if (existingItem) {
    if (limite !== null) existingItem.stock = limite;
    if (llegoAlLimite(existingItem)) {
      alert('Solo hay ' + existingItem.stock + ' unidad(es) disponible(s) de "' + nombre + '".');
      return;
    }
    existingItem.precio = precio;
    existingItem.nombre = nombre;
    existingItem.cantidad++;
  } else {
    if (limite !== null && limite < 1) {
      alert('"' + nombre + '" esta agotado.');
      return;
    }
    carrito.push(linea);
  }
  guardarCarrito();
  actualizarCarritoUI();

  const offcanvas = new bootstrap.Offcanvas(document.getElementById('carritoOffcanvas'));
  offcanvas.show();
  return true;
}

function cambiarCantidad(index, cambio) {
  const item = carrito[index];
  if (cambio > 0 && llegoAlLimite(item)) {
    alert('Solo hay ' + item.stock + ' unidad(es) disponible(s) de "' + item.nombre + '".');
    return;
  }
  item.cantidad += cambio;
  if (item.cantidad <= 0) {
    carrito.splice(index, 1);
  }
  guardarCarrito();
  actualizarCarritoUI();
}

function eliminarDelCarrito(index) {
  carrito.splice(index, 1);
  guardarCarrito();
  actualizarCarritoUI();
}

document.addEventListener('DOMContentLoaded', actualizarCarritoUI);
