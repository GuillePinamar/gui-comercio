const API = {
    productos: "/api/productos",
    categorias: "/api/categorias",
    sesion: "/api/auth/sesion",
    login: "/api/auth/login",
    registro: "/api/auth/registro",
    logout: "/api/auth/logout",
    perfil: "/api/auth/perfil",
    compras: "/api/compras"
};

const CARRITO_KEY = "gui_comercio_carrito";
const SIN_IMAGEN_SVG = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='400' height='220' viewBox='0 0 400 220'%3E%3Crect width='400' height='220' fill='%23eef1f4'/%3E%3Ctext x='50%25' y='50%25' dominant-baseline='middle' text-anchor='middle' fill='%236c757d' font-family='sans-serif' font-size='16'%3ESin imagen%3C/text%3E%3C/svg%3E";

const DATOS_TRANSFERENCIA = {
    titular: "Carlos Guillermo Sosa",
    banco: "Banco Provincia",
    alias: "SAL.COLOR.BALDE",
    cbu: "0140430603690408709783",
    whatsappNumero: "5492254416588",
    whatsappVisible: "+54 9 2254 416588",
    email: "kambun@gmail.com"
};

function escaparHtml(valor) {
    return String(valor ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function htmlDatosTransferencia(idCompra = null) {
    const refCompra = idCompra
        ? ` indicando <strong>Compra #${escaparHtml(idCompra)}</strong>`
        : " indicando tu número de compra";

    const textoWa = idCompra
        ? `Hola! Envío el comprobante de transferencia de la Compra #${idCompra}.`
        : "Hola! Envío el comprobante de transferencia de mi compra en Gui-Comercio.";
    const urlWa = `https://wa.me/${DATOS_TRANSFERENCIA.whatsappNumero}?text=${encodeURIComponent(textoWa)}`;

    const asuntoMail = idCompra
        ? `Comprobante de pago - Compra #${idCompra}`
        : "Comprobante de pago - Gui-Comercio";
    const urlMail = `mailto:${DATOS_TRANSFERENCIA.email}?subject=${encodeURIComponent(asuntoMail)}`;

    return `
        <div class="alert alert-light border mt-2 mb-0 small">
            <div class="fw-semibold mb-1">
                <i class="bi bi-bank2 me-1 text-primary" aria-hidden="true"></i>Datos para realizar la transferencia
            </div>
            <ul class="list-unstyled mb-2">
                <li><strong>Titular:</strong> ${escaparHtml(DATOS_TRANSFERENCIA.titular)}</li>
                <li><strong>Banco / Billetera:</strong> ${escaparHtml(DATOS_TRANSFERENCIA.banco)}</li>
                <li><strong>Alias:</strong> <span class="user-select-all fw-semibold">${escaparHtml(DATOS_TRANSFERENCIA.alias)}</span></li>
                <li><strong>CBU / CVU:</strong> <span class="user-select-all">${escaparHtml(DATOS_TRANSFERENCIA.cbu)}</span></li>
            </ul>
            <div class="text-muted mb-2">
                Enviá el comprobante${refCompra} por WhatsApp o email para que podamos aprobar el pago y despachar el pedido:
            </div>
            <div class="d-flex flex-wrap gap-2">
                <a href="${urlWa}" target="_blank" rel="noopener" class="btn btn-sm btn-success">
                    <i class="bi bi-whatsapp me-1" aria-hidden="true"></i>Enviar por WhatsApp (${escaparHtml(DATOS_TRANSFERENCIA.whatsappVisible)})
                </a>
                <a href="${urlMail}" class="btn btn-sm btn-outline-secondary">
                    <i class="bi bi-envelope me-1" aria-hidden="true"></i>${escaparHtml(DATOS_TRANSFERENCIA.email)}
                </a>
            </div>
        </div>
    `;
}

function renderizarInfoTransferencia() {
    const cont = document.getElementById("infoTransferencia");
    if (!cont) return;
    cont.innerHTML = htmlDatosTransferencia(null);
}

const estado = {
    usuario: null,
    productos: [],
    categorias: [],
    carrito: cargarCarrito()
};

const modalCarrito = new bootstrap.Modal(document.getElementById("modalCarrito"));
const modalAuth = new bootstrap.Modal(document.getElementById("modalAuth"));
const modalEditarProducto = new bootstrap.Modal(document.getElementById("modalEditarProducto"));

let timerAlertaGlobal = null;
let timerAlertaAuth = null;
let avatarBorrador = null;

function esAdmin() {
    return String(estado.usuario?.rol || "").toUpperCase() === "ADMIN";
}

function cargarCarrito() {
    try {
        const crudo = JSON.parse(localStorage.getItem(CARRITO_KEY)) || [];
        if (!Array.isArray(crudo)) return [];
        return crudo.map((item) => ({
            ...item,
            idProducto: Number(item.idProducto),
            precio: Number(item.precio),
            cantidad: Math.max(1, Number(item.cantidad) || 1)
        }));
    } catch {
        return [];
    }
}

function guardarCarrito() {
    localStorage.setItem(CARRITO_KEY, JSON.stringify(estado.carrito));
    actualizarBadgeCarrito();
}

function actualizarBadgeCarrito() {
    const el = document.getElementById("contadorCarrito");
    if (!el) return;
    const totalUnidades = estado.carrito.reduce((acc, item) => acc + (Number(item.cantidad) || 0), 0);
    el.textContent = totalUnidades;
}

function mostrarAlerta(mensaje, tipo = "info", ms = 4000) {
    const alerta = document.getElementById("alertaGlobal");
    if (!alerta) return;

    if (timerAlertaGlobal) {
        clearTimeout(timerAlertaGlobal);
        timerAlertaGlobal = null;
    }

    alerta.className = `alert alert-${tipo}`;
    alerta.textContent = mensaje;
    alerta.classList.remove("d-none");

    if (ms > 0) {
        timerAlertaGlobal = setTimeout(() => ocultarAlerta(), ms);
    }
}

function ocultarAlerta() {
    if (timerAlertaGlobal) {
        clearTimeout(timerAlertaGlobal);
        timerAlertaGlobal = null;
    }
    document.getElementById("alertaGlobal")?.classList.add("d-none");
}

function mostrarAlertaAuth(mensaje, tipo = "danger", ms = 4500) {
    const alertaAuth = document.getElementById("alertaAuth");
    if (!alertaAuth) {
        mostrarAlerta(mensaje, tipo, ms);
        return;
    }

    if (timerAlertaAuth) {
        clearTimeout(timerAlertaAuth);
        timerAlertaAuth = null;
    }

    alertaAuth.className = `alert alert-${tipo} py-2 small`;
    alertaAuth.textContent = mensaje;
    alertaAuth.classList.remove("d-none");

    if (ms > 0) {
        timerAlertaAuth = setTimeout(() => ocultarAlertaAuth(), ms);
    }
}

function ocultarAlertaAuth() {
    if (timerAlertaAuth) {
        clearTimeout(timerAlertaAuth);
        timerAlertaAuth = null;
    }
    const alertaAuth = document.getElementById("alertaAuth");
    if (alertaAuth) {
        alertaAuth.classList.add("d-none");
        alertaAuth.textContent = "";
    }
}

function extraerMensajeError(data, texto, status) {
    if (data && typeof data === "object") {
        if (data.message) return data.message;
        if (data.mensaje) return data.mensaje;
        if (data.error && typeof data.error === "string") return data.error;
        if (data.mensajes && typeof data.mensajes === "object") {
            return Object.values(data.mensajes).join(" · ");
        }
        if (Array.isArray(data.errors) && data.errors.length) {
            return data.errors.map((e) => e.defaultMessage || e.message || e).join(" · ");
        }
    }
    if (typeof data === "string" && data.trim()) return data.trim();
    if (texto && texto.trim()) return texto.trim();
    return `No se pudo completar la operación (código ${status}).`;
}

async function peticion(url, opciones = {}) {
    const esFormData = opciones.body instanceof FormData;
    const headers = { ...(opciones.headers || {}) };

    if (esFormData) {
        delete headers["Content-Type"];
    } else if (!headers["Content-Type"] && opciones.body) {
        headers["Content-Type"] = "application/json";
    }

    const resp = await fetch(url, {
        credentials: "include",
        ...opciones,
        headers
    });

    if (resp.status === 204) return null;

    const texto = await resp.text();
    let data = null;
    try {
        data = texto ? JSON.parse(texto) : null;
    } catch {
        data = texto;
    }

    if (!resp.ok) {
        throw new Error(extraerMensajeError(data, texto, resp.status));
    }
    return data;
}

function cambiarVista(vista) {
    if (!estado.usuario || (vista === "admin" && !esAdmin())) {
        vista = "catalogo";
    }

    document.querySelectorAll("[data-vista]").forEach((el) => {
        el.classList.toggle("active", el.dataset.vista === vista);
    });

    document.getElementById("vistaCatalogo")?.classList.toggle("d-none", vista !== "catalogo");
    document.getElementById("vistaAdmin")?.classList.toggle("d-none", vista !== "admin");
    document.getElementById("vistaHistorial")?.classList.toggle("d-none", vista !== "historial");
    document.getElementById("vistaPerfil")?.classList.toggle("d-none", vista !== "perfil");

    if (vista === "admin" && esAdmin()) {
        cargarVentasVendedor();
    } else if (vista === "historial") {
        cargarHistorial();
    } else if (vista === "perfil") {
        cargarFormularioPerfil();
    }
}

function renderizarUsuario() {
    const invitado = document.getElementById("navUsuarioInvitado");
    const logueado = document.getElementById("navUsuarioLogueado");
    const nombreSpan = document.getElementById("nombreUsuarioLogueado");
    const avatarImg = document.getElementById("avatarUsuarioLogueado");
    const sidebar = document.getElementById("sidebarMenu");
    const btnCarrito = document.getElementById("btnAbrirCarrito");
    const linkAdmin = document.querySelector('[data-vista="admin"]');
    const linkPerfil = document.querySelector('[data-vista="perfil"]');

    const estaLogueado = Boolean(estado.usuario);
    document.body.classList.toggle("sin-sesion", !estaLogueado);

    sidebar?.classList.toggle("d-none", !estaLogueado);
    btnCarrito?.classList.toggle("d-none", !estaLogueado);

    if (estaLogueado) {
        invitado?.classList.add("d-none");
        logueado?.classList.remove("d-none");
        logueado?.classList.add("d-flex");
        if (nombreSpan) nombreSpan.textContent = estado.usuario.nombre || "";
        if (avatarImg) avatarImg.src = obtenerAvatarEfectivo(estado.usuario);
    } else {
        invitado?.classList.remove("d-none");
        logueado?.classList.add("d-none");
        logueado?.classList.remove("d-flex");
        if (nombreSpan) nombreSpan.textContent = "";
        if (avatarImg) avatarImg.src = "";
    }

    linkAdmin?.classList.toggle("d-none", !estaLogueado || !esAdmin());
    linkPerfil?.classList.toggle("d-none", !estaLogueado);

    const vistaActual = document.querySelector("[data-vista].active")?.dataset.vista || "catalogo";
    if (!estaLogueado || (vistaActual === "admin" && !esAdmin())) {
        cambiarVista("catalogo");
    } else if (vistaActual === "admin" && esAdmin()) {
        cargarVentasVendedor();
    }

    renderizarCatalogo();
    renderizarTablaAdmin();
}

function obtenerInicialesUsuario(nombre = "", apellido = "") {
    const n = String(nombre || "").trim();
    const a = String(apellido || "").trim();
    const combinadas = `${n ? n[0].toUpperCase() : ""}${a ? a[0].toUpperCase() : ""}`;
    return combinadas || (n.slice(0, 2).toUpperCase() || "US");
}

function generarAvatarSvgDataUrl(iniciales, colorFondo = "#0d6efd") {
    const svg = `
        <svg xmlns="http://www.w3.org/2000/svg" width="160" height="160" viewBox="0 0 160 160">
            <rect width="160" height="160" rx="80" fill="${colorFondo}" />
            <text x="50%" y="52%" dominant-baseline="middle" text-anchor="middle"
                  fill="#ffffff" font-family="Arial, sans-serif" font-size="56" font-weight="700">
                ${escaparHtml(iniciales)}
            </text>
        </svg>
    `.trim();
    return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`;
}

function obtenerAvatarEfectivo(usuario) {
    if (usuario?.avatar) return usuario.avatar;
    return generarAvatarSvgDataUrl(obtenerInicialesUsuario(usuario?.nombre, usuario?.apellido), "#495057");
}

function comprimirImagenADataUrl(file, maxSize = 200) {
    return new Promise((resolve, reject) => {
        const lector = new FileReader();
        lector.onload = () => {
            const img = new Image();
            img.onload = () => {
                const canvas = document.createElement("canvas");
                canvas.width = maxSize;
                canvas.height = maxSize;
                const ctx = canvas.getContext("2d");

                const ladoMenor = Math.min(img.width, img.height);
                const sx = (img.width - ladoMenor) / 2;
                const sy = (img.height - ladoMenor) / 2;

                ctx.drawImage(img, sx, sy, ladoMenor, ladoMenor, 0, 0, maxSize, maxSize);
                resolve(canvas.toDataURL("image/jpeg", 0.85));
            };
            img.onerror = () => reject(new Error("No se pudo leer la imagen seleccionada."));
            img.src = lector.result;
        };
        lector.onerror = () => reject(new Error("Error al cargar el archivo."));
        lector.readAsDataURL(file);
    });
}

function setValorCampo(id, valor) {
    const el = document.getElementById(id);
    if (el) el.value = valor ?? "";
}

function cargarFormularioPerfil() {
    if (!estado.usuario) return;
    setValorCampo("perfilEmail", estado.usuario.email);
    setValorCampo("perfilNombre", estado.usuario.nombre);
    setValorCampo("perfilApellido", estado.usuario.apellido);
    setValorCampo("perfilDireccion", estado.usuario.direccion);
    setValorCampo("perfilTelefono", estado.usuario.telefono);
    setValorCampo("perfilCiudad", estado.usuario.ciudad);
    setValorCampo("perfilProvincia", estado.usuario.provincia);
    setValorCampo("perfilCodigoPostal", estado.usuario.codigoPostal);
    setValorCampo("perfilPasswordActual", "");
    setValorCampo("perfilNuevaPassword", "");

    const archivoInput = document.getElementById("perfilAvatarArchivo");
    if (archivoInput) archivoInput.value = "";

    avatarBorrador = estado.usuario.avatar || null;
    const preview = document.getElementById("perfilAvatarPreview");
    if (preview) preview.src = avatarBorrador || obtenerAvatarEfectivo(estado.usuario);
}

document.getElementById("perfilAvatarArchivo")?.addEventListener("change", async (e) => {
    const archivo = e.target.files?.[0];
    if (!archivo) return;
    try {
        avatarBorrador = await comprimirImagenADataUrl(archivo, 200);
        document.getElementById("perfilAvatarPreview").src = avatarBorrador;
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
});

document.getElementById("btnGenerarAvatarIniciales")?.addEventListener("click", () => {
    const nombre = document.getElementById("perfilNombre").value || estado.usuario?.nombre;
    const apellido = document.getElementById("perfilApellido").value || estado.usuario?.apellido;
    const color = document.getElementById("perfilAvatarColor").value || "#0d6efd";
    avatarBorrador = generarAvatarSvgDataUrl(obtenerInicialesUsuario(nombre, apellido), color);
    document.getElementById("perfilAvatarPreview").src = avatarBorrador;
});

document.getElementById("btnRestaurarAvatar")?.addEventListener("click", () => {
    avatarBorrador = "";
    const archivoInput = document.getElementById("perfilAvatarArchivo");
    if (archivoInput) archivoInput.value = "";
    document.getElementById("perfilAvatarPreview").src = obtenerAvatarEfectivo({
        ...estado.usuario,
        avatar: null
    });
});

document.getElementById("formPerfil")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const leerTrim = (id) => document.getElementById(id)?.value.trim() || "";
    const passwordActual = document.getElementById("perfilPasswordActual").value;
    const nuevaPassword = document.getElementById("perfilNuevaPassword").value;

    const payload = {
        nombre: leerTrim("perfilNombre"),
        apellido: leerTrim("perfilApellido"),
        avatar: avatarBorrador,
        direccion: leerTrim("perfilDireccion") || null,
        telefono: leerTrim("perfilTelefono") || null,
        ciudad: leerTrim("perfilCiudad") || null,
        provincia: leerTrim("perfilProvincia") || null,
        codigoPostal: leerTrim("perfilCodigoPostal") || null,
        passwordActual: passwordActual || null,
        nuevaPassword: nuevaPassword || null
    };

    try {
        const actualizado = await peticion(API.perfil, {
            method: "PUT",
            body: JSON.stringify(payload)
        });
        estado.usuario = { ...estado.usuario, ...actualizado };
        renderizarUsuario();
        cargarFormularioPerfil();
        mostrarAlerta("Perfil y datos de envío actualizados.", "success");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
});

async function verificarSesion() {
    try {
        estado.usuario = await peticion(API.sesion);
    } catch {
        estado.usuario = null;
    }
    renderizarUsuario();
}

async function cargarCategorias() {
    estado.categorias = await peticion(API.categorias);
    const filtroSelect = document.getElementById("filtroCategoria");
    const prodSelect = document.getElementById("prodCategoria");
    const editProdSelect = document.getElementById("editProdCategoria");

    if (filtroSelect) filtroSelect.innerHTML = `<option value="">Todas</option>`;
    if (prodSelect) prodSelect.innerHTML = `<option value="">Sin categoría</option>`;
    if (editProdSelect) editProdSelect.innerHTML = `<option value="">Sin categoría</option>`;

    (estado.categorias || []).forEach((cat) => {
        const opt = `<option value="${escaparHtml(cat.idCategoria)}">${escaparHtml(cat.nombreCategoria)}</option>`;
        filtroSelect?.insertAdjacentHTML("beforeend", opt);
        prodSelect?.insertAdjacentHTML("beforeend", opt);
        editProdSelect?.insertAdjacentHTML("beforeend", opt);
    });
}

async function cargarProductos() {
    const params = new URLSearchParams();
    const nombre = document.getElementById("filtroNombre")?.value.trim();
    const categoriaId = document.getElementById("filtroCategoria")?.value;
    const precioMin = document.getElementById("filtroPrecioMin")?.value;
    const precioMax = document.getElementById("filtroPrecioMax")?.value;

    if (nombre) params.set("nombre", nombre);
    if (categoriaId) params.set("categoriaId", categoriaId);
    if (precioMin) params.set("precioMin", precioMin);
    if (precioMax) params.set("precioMax", precioMax);

    const qs = params.toString();
    estado.productos = await peticion(qs ? `${API.productos}?${qs}` : API.productos);
    renderizarCatalogo();
    renderizarTablaAdmin();
}

function renderizarCatalogo() {
    const grilla = document.getElementById("grillaProductos");
    if (!grilla) return;

    if (!estado.productos.length) {
        grilla.innerHTML = `<div class="col-12"><p class="text-muted">No hay productos para mostrar.</p></div>`;
        return;
    }

    const estaLogueado = Boolean(estado.usuario);

    grilla.innerHTML = estado.productos.map((p) => {
        const stockActual = Number(p.stock ?? p.cantidad ?? 0);
        const img = escaparHtml(p.imagenUrl || SIN_IMAGEN_SVG);
        const sinStock = stockActual <= 0;

        let textoBoton = "Agregar al carrito";
        let accionBoton = `agregarAlCarrito(${Number(p.idProducto)})`;

        if (sinStock) {
            textoBoton = "Sin stock";
            accionBoton = "";
        } else if (!estaLogueado) {
            textoBoton = "Iniciar sesión para comprar";
            accionBoton = "modalAuth.show()";
        }

        return `
            <div class="col-sm-6 col-md-4 col-lg-3">
                <div class="card h-100 shadow-sm">
                    <div class="producto-img-wrapper">
                        <img src="${img}"
                             class="producto-img"
                             alt="${escaparHtml(p.nombre)}"
                             onerror="this.onerror=null; this.src='${SIN_IMAGEN_SVG}';">
                    </div>
                    <div class="card-body d-flex flex-column">
                        <span class="badge bg-light text-dark border align-self-start mb-2">${escaparHtml(p.nombreCategoria || "General")}</span>
                        <h5 class="card-title h6">${escaparHtml(p.nombre)}</h5>
                        <p class="card-text small text-muted flex-grow-1">${escaparHtml(p.descripcion)}</p>
                        <div class="d-flex justify-content-between align-items-center mt-2">
                            <strong>$${Number(p.precio).toFixed(2)}</strong>
                            <small class="text-muted">Stock: ${stockActual}</small>
                        </div>
                        <button type="button"
                                class="btn btn-primary btn-sm mt-3"
                                ${sinStock ? "disabled" : ""}
                                ${accionBoton ? `onclick="${accionBoton}"` : ""}>
                            ${escaparHtml(textoBoton)}
                        </button>
                    </div>
                </div>
            </div>
        `;
    }).join("");
}

function renderizarTablaAdmin() {
    const tbody = document.getElementById("tablaAdminProductos");
    if (!tbody) return;

    const admin = esAdmin();
    tbody.innerHTML = estado.productos.map((p) => {
        const stockActual = Number(p.stock ?? p.cantidad ?? 0);
        const idProd = Number(p.idProducto);
        const accionesHtml = admin
            ? `
                <button type="button" class="btn btn-outline-primary btn-sm me-1" onclick="abrirModalEditarProducto(${idProd})">Modificar</button>
                <button type="button" class="btn btn-outline-danger btn-sm" onclick="eliminarProducto(${idProd})">Eliminar</button>
              `
            : `<span class="text-muted small">Solo lectura</span>`;

        return `
            <tr>
                <td>${escaparHtml(p.nombre)}</td>
                <td>${escaparHtml(p.nombreCategoria || "-")}</td>
                <td>$${Number(p.precio).toFixed(2)}</td>
                <td>${stockActual}</td>
                <td class="text-end text-nowrap">${accionesHtml}</td>
            </tr>
        `;
    }).join("");
}

function formatearDomicilioComprador(venta) {
    const partes = [
        venta.direccionComprador,
        venta.codigoPostalComprador ? `(CP ${venta.codigoPostalComprador})` : "",
        venta.ciudadComprador,
        venta.provinciaComprador
    ].filter((p) => p && String(p).trim() !== "");

    if (!partes.length && !venta.telefonoComprador) {
        return `<span class="text-warning">Sin domicilio cargado en el perfil</span>`;
    }

    const direccionTexto = partes.length ? partes.join(", ") : "Domicilio incompleto";
    const telTexto = venta.telefonoComprador ? ` · Tel: ${venta.telefonoComprador}` : "";
    return escaparHtml(`${direccionTexto}${telTexto}`);
}

const estadoVentasAdmin = {
    ventas: [],
    paginaActual: 1,
    porPagina: 5
};

async function marcarPedidoComoEnviado(compraId, boton) {
    if (!compraId) return;
    if (boton) boton.disabled = true;

    const paginaPrevia = estadoVentasAdmin.paginaActual;
    try {
        await peticion(`${API.compras}/admin/${compraId}/envio?estadoEnvio=ENVIADO`, {
            method: "PATCH"
        });
        mostrarAlerta(`Compra #${compraId} marcada como ENVIADA.`, "success");
        await cargarVentasVendedor({ conservarPagina: paginaPrevia });
    } catch (err) {
        mostrarAlerta(err.message, "danger");
        if (boton) boton.disabled = false;
    }
}

function renderizarVentasVendedorPaginadas() {
    const contenedor = document.getElementById("contenedorVentasAdmin");
    const navPaginacion = document.getElementById("paginacionVentasAdmin");
    const resumen = document.getElementById("resumenVentasAdmin");
    if (!contenedor) return;

    const termino = (document.getElementById("buscadorVentasAdmin")?.value || "").trim().toLowerCase();

    const filtradas = estadoVentasAdmin.ventas.filter((v) => {
        if (!termino) return true;
        const nro = String(numeroOrdenVisible(v) || "").toLowerCase();
        const comprador = `${v.nombreComprador || ""} ${v.apellidoComprador || ""} ${v.emailComprador || ""}`.toLowerCase();
        const coincideProd = (v.items || []).some((item) =>
            String(item.nombreProducto || "").toLowerCase().includes(termino)
        );
        return nro.includes(termino) || `#${nro}`.includes(termino) || comprador.includes(termino) || coincideProd;
    });

    if (resumen) {
        const total = estadoVentasAdmin.ventas.length;
        const pendientesEnvio = estadoVentasAdmin.ventas.filter((v) =>
            String(v.estado || "").toUpperCase() === "APROBADO"
            && String(v.estadoEnvio || "PENDIENTE_ENVIO").toUpperCase() !== "ENVIADO"
        ).length;
        resumen.textContent = total
            ? `${total} pedido(s) en este filtro · ${pendientesEnvio} pendiente(s) de despacho`
            : "Revisá compras aprobadas, domicilio de entrega y marcá los envíos realizados.";
    }

    if (!filtradas.length) {
        contenedor.innerHTML = `<div class="alert alert-secondary mb-0">No hay pedidos para mostrar con este filtro.</div>`;
        if (navPaginacion) navPaginacion.innerHTML = "";
        return;
    }

    const totalPaginas = Math.ceil(filtradas.length / estadoVentasAdmin.porPagina);
    estadoVentasAdmin.paginaActual = Math.min(Math.max(1, estadoVentasAdmin.paginaActual), totalPaginas);

    const inicio = (estadoVentasAdmin.paginaActual - 1) * estadoVentasAdmin.porPagina;
    const paginaItems = filtradas.slice(inicio, inicio + estadoVentasAdmin.porPagina);

    contenedor.innerHTML = paginaItems.map((v) => {
        const nroOrden = numeroOrdenVisible(v);
        const idCompra = Number(v.idCompra);
        const metodoPago = String(v.metodoPago || "MERCADO_PAGO").toUpperCase();
        const esTransferencia = metodoPago === "TRANSFERENCIA";
        const etiquetaMetodo = esTransferencia ? "Transferencia bancaria" : "Mercado Pago";
        const badgeMetodo = esTransferencia ? "bg-dark" : "bg-primary";
        const esTransferenciaPendiente = String(v.estado || "").toUpperCase() === "PENDIENTE" && esTransferencia;

        const estadoEnvio = String(v.estadoEnvio || "PENDIENTE_ENVIO").toUpperCase();
        const yaEnviado = estadoEnvio === "ENVIADO";
        const badgeEnvio = yaEnviado ? "bg-success" : "bg-info text-dark";
        const textoEnvio = yaEnviado ? "ENVIADO" : "PENDIENTE ENVÍO";
        const puedeMarcarEnviado = String(v.estado || "").toUpperCase() === "APROBADO" && !yaEnviado;

        return `
            <div class="card p-3 shadow-sm">
                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
                    <div>
                        <strong>Compra #${escaparHtml(nroOrden)}</strong>
                        <span class="badge ${badgeEstadoCompra(v.estado)} ms-1">${escaparHtml(v.estado)}</span>
                        <span class="badge ${badgeMetodo} ms-1">${escaparHtml(etiquetaMetodo)}</span>
                        <span class="badge ${badgeEnvio} ms-1">${escaparHtml(textoEnvio)}</span>
                    </div>
                    <div class="small text-muted">
                        ${escaparHtml(v.fechaCreacion || "")} · Total: <strong>$${Number(v.total || 0).toFixed(2)}</strong>
                        ${v.mpPaymentId ? ` · Pago MP #${escaparHtml(v.mpPaymentId)}` : ""}
                    </div>
                </div>

                <div class="small mb-2">
                    <div><strong>Comprador:</strong> ${escaparHtml(v.nombreComprador || "")} ${escaparHtml(v.apellidoComprador || "")} (${escaparHtml(v.emailComprador || "")})</div>
                    <div><strong>Envío:</strong> ${formatearDomicilioComprador(v)}</div>
                </div>

                <ul class="list-group list-group-flush mb-3">
                    ${(v.items || []).map((item) => `
                        <li class="list-group-item px-0 py-1 d-flex justify-content-between small">
                            <span><strong>${escaparHtml(item.nombreProducto)}</strong> × ${Number(item.cantidad)}</span>
                            <span>$${Number(item.subtotal || 0).toFixed(2)}</span>
                        </li>
                    `).join("")}
                </ul>

                ${(esTransferenciaPendiente || puedeMarcarEnviado) ? `
                    <div class="d-flex flex-wrap justify-content-end gap-2">
                        ${esTransferenciaPendiente ? `
                            <button type="button"
                                    class="btn btn-sm btn-outline-danger"
                                    onclick="gestionarPagoTransferencia(${idCompra}, 'RECHAZADO')">
                                Rechazar
                            </button>
                            <button type="button"
                                    class="btn btn-sm btn-primary"
                                    onclick="gestionarPagoTransferencia(${idCompra}, 'APROBADO')">
                                Aprobar pago
                            </button>
                        ` : ""}
                        ${puedeMarcarEnviado ? `
                            <button type="button"
                                    class="btn btn-sm btn-success btn-marcar-enviado"
                                    data-compra-id="${idCompra}">
                                Marcar como enviado
                            </button>
                        ` : ""}
                    </div>
                ` : ""}
            </div>
        `;
    }).join("");

    contenedor.querySelectorAll(".btn-marcar-enviado").forEach((btn) => {
        btn.addEventListener("click", () => marcarPedidoComoEnviado(btn.dataset.compraId, btn));
    });

    if (!navPaginacion) return;
    if (totalPaginas <= 1) {
        navPaginacion.innerHTML = "";
        return;
    }

    let botonesPaginas = "";
    for (let i = 1; i <= totalPaginas; i++) {
        botonesPaginas += `
            <li class="page-item ${i === estadoVentasAdmin.paginaActual ? "active" : ""}">
                <button type="button" class="page-link" data-pagina="${i}">${i}</button>
            </li>
        `;
    }

    navPaginacion.innerHTML = `
        <ul class="pagination pagination-sm mb-0">
            <li class="page-item ${estadoVentasAdmin.paginaActual === 1 ? "disabled" : ""}">
                <button type="button" class="page-link" data-pagina="${estadoVentasAdmin.paginaActual - 1}">Anterior</button>
            </li>
            ${botonesPaginas}
            <li class="page-item ${estadoVentasAdmin.paginaActual === totalPaginas ? "disabled" : ""}">
                <button type="button" class="page-link" data-pagina="${estadoVentasAdmin.paginaActual + 1}">Siguiente</button>
            </li>
        </ul>
    `;

    navPaginacion.querySelectorAll("[data-pagina]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const nueva = Number(btn.dataset.pagina);
            if (nueva >= 1 && nueva <= totalPaginas) {
                estadoVentasAdmin.paginaActual = nueva;
                renderizarVentasVendedorPaginadas();
                document.getElementById("seccionPedidosAdmin")?.scrollIntoView({ behavior: "smooth", block: "start" });
            }
        });
    });
}

async function cargarVentasVendedor(opciones = {}) {
    const seccion = document.getElementById("seccionPedidosAdmin");
    const contenedor = document.getElementById("contenedorVentasAdmin");
    const navPaginacion = document.getElementById("paginacionVentasAdmin");
    if (!seccion || !contenedor) return;

    if (!estado.usuario || !esAdmin()) {
        seccion.classList.add("d-none");
        contenedor.innerHTML = "";
        if (navPaginacion) navPaginacion.innerHTML = "";
        return;
    }

    seccion.classList.remove("d-none");
    const estadoFiltro = document.getElementById("filtroEstadoVentasAdmin")?.value || "APROBADO";
    contenedor.innerHTML = `<p class="text-muted small mb-0">Cargando pedidos...</p>`;

    try {
        const ventas = await peticion(`${API.compras}/admin?estado=${encodeURIComponent(estadoFiltro)}`);
        estadoVentasAdmin.ventas = Array.isArray(ventas) ? ventas : [];
        estadoVentasAdmin.paginaActual = typeof opciones?.conservarPagina === "number" ? opciones.conservarPagina : 1;
        renderizarVentasVendedorPaginadas();
    } catch (err) {
        contenedor.innerHTML = `<div class="alert alert-danger mb-0">${escaparHtml(err.message)}</div>`;
        if (navPaginacion) navPaginacion.innerHTML = "";
    }
}

async function subirImagenProducto(archivo) {
    const formData = new FormData();
    formData.append("archivo", archivo);

    const resp = await peticion(`${API.productos}/imagen`, {
        method: "POST",
        body: formData
    });

    if (typeof resp === "string") return resp;
    return resp?.imagenUrl || resp?.url || null;
}

function abrirModalEditarProducto(idProducto) {
    if (!esAdmin()) return;
    const idNum = Number(idProducto);
    const prod = estado.productos.find((p) => Number(p.idProducto) === idNum);
    if (!prod) return;

    const stockActual = prod.stock ?? prod.cantidad ?? 0;
    document.getElementById("editProdId").value = prod.idProducto;
    document.getElementById("editProdNombre").value = prod.nombre || "";
    document.getElementById("editProdDescripcion").value = prod.descripcion || "";
    document.getElementById("editProdPrecio").value = prod.precio ?? "";
    document.getElementById("editProdCantidad").value = stockActual;
    document.getElementById("editProdCategoria").value = prod.idCategoria ?? "";

    const archivoEditInput = document.getElementById("editProdImagenArchivo");
    if (archivoEditInput) archivoEditInput.value = "";

    modalEditarProducto.show();
}

function agregarAlCarrito(idProducto) {
    const idNum = Number(idProducto);
    const prod = estado.productos.find((p) => Number(p.idProducto) === idNum);
    const stockMax = prod ? Number(prod.stock ?? prod.cantidad ?? 0) : 0;
    if (!prod || stockMax <= 0) return;

    const existente = estado.carrito.find((i) => Number(i.idProducto) === idNum);
    if (existente) {
        if (existente.cantidad + 1 > stockMax) {
            mostrarAlerta(`Stock máximo disponible para ${prod.nombre}: ${stockMax}`, "warning");
            return;
        }
        existente.cantidad += 1;
    } else {
        estado.carrito.push({
            idProducto: Number(prod.idProducto),
            nombre: prod.nombre,
            precio: Number(prod.precio),
            cantidad: 1
        });
    }
    guardarCarrito();
    mostrarAlerta(`"${prod.nombre}" agregado al carrito.`, "success");
}

function cambiarCantidadCarrito(idProducto, delta) {
    const idNum = Number(idProducto);
    const item = estado.carrito.find((i) => Number(i.idProducto) === idNum);
    if (!item) return;

    const producto = estado.productos.find((p) => Number(p.idProducto) === idNum);
    const stockMax = producto ? Number(producto.stock ?? producto.cantidad ?? Infinity) : Infinity;
    const nuevaCantidad = (Number(item.cantidad) || 1) + Number(delta);

    if (nuevaCantidad < 1) return;
    if (nuevaCantidad > stockMax) {
        mostrarAlerta(`Solo hay ${stockMax} unidades disponibles de "${item.nombre}".`, "warning");
        return;
    }

    item.cantidad = nuevaCantidad;
    guardarCarrito();
    renderizarCarrito();
}

function renderizarCarrito() {
    const bloquePago = document.getElementById("bloqueMetodoPago");
    const cuerpo = document.getElementById("cuerpoCarrito");
    const totalSpan = document.getElementById("totalCarrito");

    if (!estado.carrito.length) {
        bloquePago?.classList.add("d-none");
        cuerpo.innerHTML = `<p class="text-muted mb-0">El carrito está vacío.</p>`;
        totalSpan.textContent = "0.00";
        return;
    }

    bloquePago?.classList.remove("d-none");

    let total = 0;
    cuerpo.innerHTML = `
        <table class="table align-middle mb-0">
            <thead>
                <tr>
                    <th>Producto</th>
                    <th>Precio</th>
                    <th>Cantidad</th>
                    <th>Subtotal</th>
                    <th></th>
                </tr>
            </thead>
            <tbody>
                ${estado.carrito.map((item, idx) => {
                    const cantNum = Number(item.cantidad) || 1;
                    const precioNum = Number(item.precio) || 0;
                    const sub = precioNum * cantNum;
                    total += sub;
                    return `
                        <tr>
                            <td>${escaparHtml(item.nombre)}</td>
                            <td>$${precioNum.toFixed(2)}</td>
                            <td>
                                <div class="d-inline-flex align-items-center gap-1">
                                    <button type="button" class="btn btn-sm btn-outline-secondary px-2 py-0"
                                            ${cantNum <= 1 ? "disabled" : ""}
                                            onclick="cambiarCantidadCarrito(${Number(item.idProducto)}, -1)">-</button>
                                    <span class="px-1 fw-semibold">${cantNum}</span>
                                    <button type="button" class="btn btn-sm btn-outline-secondary px-2 py-0"
                                            onclick="cambiarCantidadCarrito(${Number(item.idProducto)}, 1)">+</button>
                                </div>
                            </td>
                            <td>$${sub.toFixed(2)}</td>
                            <td class="text-end">
                                <button type="button" class="btn btn-sm btn-outline-danger" onclick="quitarItemCarrito(${idx})">✕</button>
                            </td>
                        </tr>
                    `;
                }).join("")}
            </tbody>
        </table>
    `;
    totalSpan.textContent = total.toFixed(2);
}

function quitarItemCarrito(indice) {
    estado.carrito.splice(indice, 1);
    guardarCarrito();
    renderizarCarrito();
}

async function finalizarCompra() {
    if (!estado.usuario) {
        modalCarrito.hide();
        ocultarAlertaAuth();
        modalAuth.show();
        mostrarAlerta("Iniciá sesión para finalizar la compra.", "warning");
        return;
    }
    if (!estado.carrito.length) return;

    const metodoPago = document.querySelector('input[name="metodoPago"]:checked')?.value || "MERCADO_PAGO";
    const payload = {
        metodoPago,
        items: estado.carrito.map((i) => ({
            idProducto: Number(i.idProducto),
            cantidad: Number(i.cantidad)
        }))
    };

    try {
        const compra = await peticion(API.compras, {
            method: "POST",
            body: JSON.stringify(payload)
        });
        estado.carrito = [];
        guardarCarrito();
        modalCarrito.hide();
        await cargarProductos();

        if (metodoPago === "MERCADO_PAGO" && compra.urlPago) {
            window.location.href = compra.urlPago;
        } else {
            const nroOrden = numeroOrdenVisible(compra);
            const msgExtra = metodoPago === "TRANSFERENCIA"
                ? " Recordá enviar el comprobante por WhatsApp o email para aprobar el envío."
                : "";
            mostrarAlerta(`Compra #${nroOrden} registrada (${compra.estado}).${msgExtra}`, "success", 7000);
            cambiarVista("historial");
        }
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
}

async function reintentarPago(compraId, boton) {
    const textoOriginal = boton.textContent;
    boton.disabled = true;
    boton.textContent = "Redirigiendo...";

    try {
        const data = await peticion(`${API.compras}/${compraId}/reintentar-pago`, { method: "POST" });
        if (data && data.urlPago) {
            window.location.href = data.urlPago;
            return;
        }
        throw new Error("No se recibió una URL de pago válida.");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
        boton.disabled = false;
        boton.textContent = textoOriginal;
    }
}

function numeroOrdenVisible(compra) {
    return compra?.numeroOrden ?? compra?.idCompra;
}

function badgeEstadoCompra(estadoCompra) {
    const est = String(estadoCompra || "").toUpperCase();
    if (est === "APROBADO") return "bg-success";
    if (est === "RECHAZADO") return "bg-danger";
    return "bg-warning text-dark";
}

const estadoHistorial = {
    compras: [],
    paginaActual: 1,
    porPagina: 5
};

function bordeEstadoCompra(estadoCompra) {
    const est = String(estadoCompra || "").toUpperCase();
    if (est === "APROBADO") return "border-success";
    if (est === "RECHAZADO") return "border-danger";
    return "border-warning";
}

function renderizarHistorialPaginado() {
    const contenedor = document.getElementById("contenedorHistorial");
    const navPaginacion = document.getElementById("paginacionHistorial");
    const resumen = document.getElementById("resumenHistorial");
    if (!contenedor) return;

    const estadoFiltro = document.getElementById("filtroEstadoHistorial")?.value || "TODOS";
    const termino = (document.getElementById("buscadorHistorial")?.value || "").trim().toLowerCase();

    const filtradas = estadoHistorial.compras.filter((c) => {
        const coincideEstado = estadoFiltro === "TODOS" || String(c.estado || "").toUpperCase() === estadoFiltro;
        if (!coincideEstado) return false;
        if (!termino) return true;

        const nro = String(numeroOrdenVisible(c) || "").toLowerCase();
        const coincideNro = nro.includes(termino) || `#${nro}`.includes(termino);
        const coincideProd = (c.items || []).some((d) =>
            String(d.nombreProducto || "").toLowerCase().includes(termino)
        );
        return coincideNro || coincideProd;
    });

    if (resumen) {
        const total = estadoHistorial.compras.length;
        const aprobadas = estadoHistorial.compras.filter((c) => String(c.estado).toUpperCase() === "APROBADO").length;
        const pendientes = estadoHistorial.compras.filter((c) => String(c.estado).toUpperCase() === "PENDIENTE").length;
        resumen.textContent = total
            ? `${total} compra(s) en total · ${aprobadas} aprobada(s) · ${pendientes} pendiente(s)`
            : "Todavía no realizaste compras.";
    }

    if (!filtradas.length) {
        contenedor.innerHTML = `<div class="alert alert-secondary mb-0">No se encontraron compras con los filtros seleccionados.</div>`;
        if (navPaginacion) navPaginacion.innerHTML = "";
        return;
    }

    const totalPaginas = Math.ceil(filtradas.length / estadoHistorial.porPagina);
    estadoHistorial.paginaActual = Math.min(Math.max(1, estadoHistorial.paginaActual), totalPaginas);

    const inicio = (estadoHistorial.paginaActual - 1) * estadoHistorial.porPagina;
    const paginaItems = filtradas.slice(inicio, inicio + estadoHistorial.porPagina);

    contenedor.innerHTML = paginaItems.map((c) => {
        const nroOrden = numeroOrdenVisible(c);
        const metodoPago = String(c.metodoPago || "MERCADO_PAGO").toUpperCase();
        const esTransferencia = metodoPago === "TRANSFERENCIA";
        const etiquetaMetodo = esTransferencia ? "Transferencia bancaria" : "Mercado Pago";
        const badgeMetodo = esTransferencia ? "bg-dark" : "bg-primary";
        const esPendiente = String(c.estado || "").toUpperCase() === "PENDIENTE";

        return `
            <div class="card shadow-sm border-start border-4 ${bordeEstadoCompra(c.estado)}">
                <div class="card-header bg-body-tertiary d-flex flex-wrap justify-content-between align-items-center gap-2 py-2">
                    <div class="d-flex flex-wrap align-items-center gap-2">
                        <span class="fw-bold">Compra #${escaparHtml(nroOrden)}</span>
                        <span class="badge ${badgeMetodo}">${escaparHtml(etiquetaMetodo)}</span>
                        <span class="small text-muted"><i class="bi bi-calendar3 me-1" aria-hidden="true"></i>${escaparHtml(c.fechaCreacion)}</span>
                    </div>
                    <span class="badge ${badgeEstadoCompra(c.estado)}">${escaparHtml(c.estado)}</span>
                </div>

                <div class="card-body py-2">
                    <ul class="list-group list-group-flush">
                        ${(c.items || []).map((d) => `
                            <li class="list-group-item px-0 py-1 d-flex justify-content-between align-items-center small">
                                <span>
                                    <strong>${escaparHtml(d.nombreProducto)}</strong>
                                    <span class="text-muted">× ${Number(d.cantidad)}</span>
                                </span>
                                <span class="fw-semibold">$${Number(d.subtotal).toFixed(2)}</span>
                            </li>
                        `).join("")}
                    </ul>

                    ${esPendiente && esTransferencia ? htmlDatosTransferencia(c.idCompra) : ""}
                </div>

                <div class="card-footer bg-white d-flex flex-wrap justify-content-between align-items-center gap-2 py-2">
                    <div class="fs-6">
                        <span class="text-muted small">Total:</span>
                        <strong>$${Number(c.total).toFixed(2)}</strong>
                    </div>
                    ${esPendiente && !esTransferencia ? `
                        <button type="button"
                                class="btn btn-sm btn-primary btn-reintentar-pago"
                                data-compra-id="${Number(c.idCompra)}">
                            <i class="bi bi-arrow-repeat me-1" aria-hidden="true"></i>Reintentar pago
                        </button>
                    ` : ""}
                </div>
            </div>
        `;
    }).join("");

    contenedor.querySelectorAll(".btn-reintentar-pago").forEach((btn) => {
        btn.addEventListener("click", () => reintentarPago(btn.dataset.compraId, btn));
    });

    if (!navPaginacion) return;
    if (totalPaginas <= 1) {
        navPaginacion.innerHTML = "";
        return;
    }

    let botonesPaginas = "";
    for (let i = 1; i <= totalPaginas; i++) {
        botonesPaginas += `
            <li class="page-item ${i === estadoHistorial.paginaActual ? "active" : ""}">
                <button type="button" class="page-link" data-pagina="${i}">${i}</button>
            </li>
        `;
    }

    navPaginacion.innerHTML = `
        <ul class="pagination pagination-sm mb-0">
            <li class="page-item ${estadoHistorial.paginaActual === 1 ? "disabled" : ""}">
                <button type="button" class="page-link" data-pagina="${estadoHistorial.paginaActual - 1}">Anterior</button>
            </li>
            ${botonesPaginas}
            <li class="page-item ${estadoHistorial.paginaActual === totalPaginas ? "disabled" : ""}">
                <button type="button" class="page-link" data-pagina="${estadoHistorial.paginaActual + 1}">Siguiente</button>
            </li>
        </ul>
    `;

    navPaginacion.querySelectorAll("[data-pagina]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const nueva = Number(btn.dataset.pagina);
            if (nueva >= 1 && nueva <= totalPaginas) {
                estadoHistorial.paginaActual = nueva;
                renderizarHistorialPaginado();
                document.getElementById("vistaHistorial")?.scrollIntoView({ behavior: "smooth", block: "start" });
            }
        });
    });
}

async function cargarHistorial() {
    const contenedor = document.getElementById("contenedorHistorial");
    const navPaginacion = document.getElementById("paginacionHistorial");
    if (!estado.usuario) {
        contenedor.innerHTML = `<div class="alert alert-warning">Iniciá sesión para ver tus compras.</div>`;
        if (navPaginacion) navPaginacion.innerHTML = "";
        return;
    }
    contenedor.innerHTML = `<p class="text-muted small mb-0">Cargando historial...</p>`;
    try {
        const compras = await peticion(API.compras);
        estadoHistorial.compras = Array.isArray(compras) ? compras : [];
        estadoHistorial.paginaActual = 1;
        renderizarHistorialPaginado();
    } catch (err) {
        contenedor.innerHTML = `<div class="alert alert-danger">${escaparHtml(err.message)}</div>`;
        if (navPaginacion) navPaginacion.innerHTML = "";
    }
}

async function eliminarProducto(id) {
    if (!esAdmin()) return;
    try {
        await peticion(`${API.productos}/${id}`, { method: "DELETE" });
        await cargarProductos();
        mostrarAlerta("Producto eliminado.", "info");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
}

async function manejarRetornoMercadoPago() {
    const params = new URLSearchParams(window.location.search);
    const estadoRetorno = params.get("pago");
    const compraId = params.get("compraId");

    if (!estadoRetorno) return;

    window.history.replaceState({}, document.title, window.location.pathname);

    const refCompra = compraId ? ` #${compraId}` : "";
    const normalizado = estadoRetorno.toLowerCase();

    await cargarProductos();
    if (estado.usuario) cambiarVista("historial");

    if (normalizado === "exitoso" || normalizado === "exito") {
        mostrarAlerta(`Pago de la compra${refCompra} procesado. Si sigue pendiente, se actualizará en breve.`, "success", 6000);
    } else if (normalizado === "pendiente") {
        mostrarAlerta(`El pago de la compra${refCompra} quedó pendiente de acreditación.`, "warning", 6000);
    } else if (normalizado === "fallo" || normalizado === "fallido") {
        mostrarAlerta(`El pago de la compra${refCompra} no se completó o fue rechazado.`, "danger", 6000);
    }
}

async function gestionarPagoTransferencia(idCompra, nuevoEstado) {
    const paginaPrevia = estadoVentasAdmin.paginaActual;
    try {
        await peticion(`${API.compras}/admin/${idCompra}/pago?estado=${encodeURIComponent(nuevoEstado)}`, {
            method: "PATCH"
        });
        mostrarAlerta(
            nuevoEstado === "APROBADO"
                ? `Pago de compra #${idCompra} aprobado. Ya podés despacharla.`
                : `Compra #${idCompra} rechazada y stock restaurado.`,
            "success"
        );
        await cargarVentasVendedor({ conservarPagina: paginaPrevia });
    } catch (e) {
        mostrarAlerta(e.message, "danger");
    }
}

document.querySelectorAll("[data-vista]").forEach((link) => {
    link.addEventListener("click", (e) => {
        e.preventDefault();
        ocultarAlerta();
        cambiarVista(link.dataset.vista);
    });
});

document.getElementById("modalAuth")?.addEventListener("show.bs.modal", ocultarAlertaAuth);
document.getElementById("btnFiltrar")?.addEventListener("click", () => cargarProductos());

document.getElementById("btnLimpiarFiltros")?.addEventListener("click", async () => {
    ["filtroNombre", "filtroCategoria", "filtroPrecioMin", "filtroPrecioMax"].forEach((id) => {
        const el = document.getElementById(id);
        if (el) el.value = "";
    });
    await cargarProductos();
});

document.getElementById("btnAbrirCarrito")?.addEventListener("click", () => {
    renderizarCarrito();
    modalCarrito.show();
});
document.getElementById("btnVaciarCarrito")?.addEventListener("click", () => {
    estado.carrito = [];
    guardarCarrito();
    renderizarCarrito();
});
document.getElementById("btnFinalizarCompra")?.addEventListener("click", finalizarCompra);

document.getElementById("filtroEstadoVentasAdmin")?.addEventListener("change", () => cargarVentasVendedor());
document.getElementById("btnRefrescarVentasAdmin")?.addEventListener("click", () => cargarVentasVendedor());
document.getElementById("buscadorVentasAdmin")?.addEventListener("input", () => {
    estadoVentasAdmin.paginaActual = 1;
    renderizarVentasVendedorPaginadas();
});

document.getElementById("filtroEstadoHistorial")?.addEventListener("change", () => {
    estadoHistorial.paginaActual = 1;
    renderizarHistorialPaginado();
});
document.getElementById("buscadorHistorial")?.addEventListener("input", () => {
    estadoHistorial.paginaActual = 1;
    renderizarHistorialPaginado();
});

document.getElementById("formCategoria")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const input = document.getElementById("nombreCategoria");
    try {
        await peticion(API.categorias, {
            method: "POST",
            body: JSON.stringify({ nombreCategoria: input.value.trim() })
        });
        input.value = "";
        await cargarCategorias();
        mostrarAlerta("Categoría creada.", "success");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
});

document.getElementById("formProducto")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const catVal = document.getElementById("prodCategoria").value;
    const archivo = document.getElementById("prodImagenArchivo")?.files?.[0];

    try {
        const imagenUrl = archivo ? await subirImagenProducto(archivo) : null;
        const payload = {
            nombre: document.getElementById("prodNombre").value.trim(),
            descripcion: document.getElementById("prodDescripcion").value.trim(),
            precio: Number(document.getElementById("prodPrecio").value),
            stock: Number(document.getElementById("prodCantidad").value),
            imagenUrl,
            idCategoria: catVal ? Number(catVal) : null
        };

        await peticion(API.productos, {
            method: "POST",
            body: JSON.stringify(payload)
        });
        e.target.reset();
        await cargarProductos();
        mostrarAlerta("Producto guardado.", "success");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
});

document.getElementById("formEditarProducto")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = Number(document.getElementById("editProdId").value);
    const catVal = document.getElementById("editProdCategoria").value;
    const prodActual = estado.productos.find((p) => Number(p.idProducto) === id);
    const archivo = document.getElementById("editProdImagenArchivo")?.files?.[0];

    try {
        const imagenUrl = archivo ? await subirImagenProducto(archivo) : (prodActual?.imagenUrl || null);
        const payload = {
            nombre: document.getElementById("editProdNombre").value.trim(),
            descripcion: document.getElementById("editProdDescripcion").value.trim(),
            precio: Number(document.getElementById("editProdPrecio").value),
            stock: Number(document.getElementById("editProdCantidad").value),
            imagenUrl,
            idCategoria: catVal ? Number(catVal) : null
        };

        await peticion(`${API.productos}/${id}`, {
            method: "PUT",
            body: JSON.stringify(payload)
        });
        const archivoEditInput = document.getElementById("editProdImagenArchivo");
        if (archivoEditInput) archivoEditInput.value = "";
        modalEditarProducto.hide();
        await cargarProductos();
        mostrarAlerta("Producto actualizado.", "success");
    } catch (err) {
        mostrarAlerta(err.message, "danger");
    }
});

document.getElementById("formLogin")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    ocultarAlertaAuth();
    try {
        estado.usuario = await peticion(API.login, {
            method: "POST",
            body: JSON.stringify({
                email: document.getElementById("loginEmail").value.trim(),
                password: document.getElementById("loginPassword").value
            })
        });
        renderizarUsuario();
        modalAuth.hide();
        e.target.reset();
        mostrarAlerta(`Bienvenido, ${estado.usuario.nombre}.`, "success");
    } catch (err) {
        mostrarAlertaAuth(err.message, "danger");
    }
});

document.getElementById("formRegistro")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    ocultarAlertaAuth();
    try {
        estado.usuario = await peticion(API.registro, {
            method: "POST",
            body: JSON.stringify({
                apellido: document.getElementById("regApellido").value.trim(),
                nombre: document.getElementById("regNombre").value.trim(),
                email: document.getElementById("regEmail").value.trim(),
                password: document.getElementById("regPassword").value
            })
        });
        renderizarUsuario();
        modalAuth.hide();
        e.target.reset();
        mostrarAlerta(`Cuenta creada para ${estado.usuario.nombre}.`, "success");
    } catch (err) {
        mostrarAlertaAuth(err.message, "danger");
    }
});

document.getElementById("btnLogout")?.addEventListener("click", async () => {
    await peticion(API.logout, { method: "POST" });
    estado.usuario = null;
    renderizarUsuario();
    cambiarVista("catalogo");
    mostrarAlerta("Sesión cerrada.", "info");
});

document.querySelectorAll('input[name="metodoPago"]').forEach((radio) => {
    radio.addEventListener("change", () => {
        const esTransf = document.getElementById("pagoTransferencia")?.checked;
        document.getElementById("infoTransferencia")?.classList.toggle("d-none", !esTransf);
    });
});

(async function init() {
    actualizarBadgeCarrito();
    renderizarInfoTransferencia();
    await verificarSesion();
    await cargarCategorias();
    await cargarProductos();
    await manejarRetornoMercadoPago();
})();
