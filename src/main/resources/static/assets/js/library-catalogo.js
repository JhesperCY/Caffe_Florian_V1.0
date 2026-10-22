let carrito = JSON.parse(localStorage.getItem('carrito')) || [];

function limiteDeStock(stock) {
  if (stock === undefined || stock === null || stock === '') return null;
  const n = parseInt(stock, 10);
  return isNaN(n) ? null : n;
}

function llegoAlLimite(item) {
  return item.stock !== undefined && item.stock !== null && item.cantidad >= item.stock;
}

function guardarCarrito() {
  localStorage.setItem('carrito', JSON.stringify(carrito));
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
    carritoItems.innerHTML += `
    <div class="d-flex justify-content-between align-items-center mb-2 p-2 border-bottom">
      <div>
        <h6 class="mb-0">${item.nombre}</h6>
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
  });

  totalAmount.textContent = `S/ ${total.toFixed(2)}`;
  carritoTotal.classList.remove('d-none');
  cartCount.textContent = carrito.reduce((sum, item) => sum + item.cantidad, 0);
  cartCount.style.display = 'inline-block';
}

// idProducto y stock son opcionales: stock vacio = producto sin control de stock (catering, suscripciones)
function agregarAlCarrito(nombre, precio, idProducto, stock) {
  const limite = limiteDeStock(stock);
  const existingItem = carrito.find(item => item.nombre === nombre);

  if (existingItem) {
    if (limite !== null) existingItem.stock = limite;
    if (llegoAlLimite(existingItem)) {
      alert('Solo hay ' + existingItem.stock + ' unidad(es) disponible(s) de "' + nombre + '".');
      return;
    }
    existingItem.cantidad++;
  } else {
    if (limite !== null && limite < 1) {
      alert('"' + nombre + '" esta agotado.');
      return;
    }
    carrito.push({ nombre, precio, cantidad: 1, idProducto: idProducto || null, stock: limite });
  }
  guardarCarrito();
  actualizarCarritoUI();

  const offcanvas = new bootstrap.Offcanvas(document.getElementById('carritoOffcanvas'));
  offcanvas.show();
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
