// Boton "agregar" de las cards: lee id, precio y stock que escribe Thymeleaf en el boton
document.addEventListener('click', function (e) {
  const boton = e.target.closest('.js-agregar');
  if (!boton) return;
  agregarAlCarrito(boton.dataset.nombre, parseFloat(boton.dataset.precio), parseInt(boton.dataset.id, 10), boton.dataset.stock);
});

// Al abrir el catalogo se actualiza el stock de lo que ya esta en el carrito
document.addEventListener('DOMContentLoaded', function () {
  document.querySelectorAll('.js-agregar[data-id]').forEach(function (boton) {
    const limite = limiteDeStock(boton.dataset.stock);
    carrito.forEach(function (item) {
      if (item.idProducto === parseInt(boton.dataset.id, 10) && !item.configurable) {
        item.stock = limite;
        if (limite !== null && item.cantidad > limite) item.cantidad = limite;
      }
    });
  });
  carrito = carrito.filter(function (item) {
    return item.stock === undefined || item.stock === null || item.stock > 0;
  });
  guardarCarrito();
  actualizarCarritoUI();
});
