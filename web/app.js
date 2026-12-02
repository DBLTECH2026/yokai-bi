// Yo-kai BI — cliente. Pide los datos a la API Spring Boot con fetch y dibuja el dashboard con Chart.js.
// Los filtros son múltiples, se combinan entre sí y viajan en la URL (?juegos=…&tribus=…&rangos=…).
(() => {
  "use strict";

  const API = window.YOKAI_CONFIG.API_BASE;
  const $ = (s) => document.querySelector(s);
  const $$ = (s) => [...document.querySelectorAll(s)];
  const NUM = new Intl.NumberFormat("es");
  const DEC = new Intl.NumberFormat("es", { maximumFractionDigits: 1 });
  const JUEGOS = { YW1: "Yo-kai Watch 1", YW3: "Yo-kai Watch 3" };
  const RANGOS = ["E", "D", "C", "B", "A", "S"];
  const COLOR = { rojo: "#dc2626", suave: "#f2b8b8", negro: "#0a0a0a", yw1: "#ec6a6a", yw3: "#991b1b",
    grilla: "#eef0f3", texto: "#5a5a60" };
  const CLAVES = ["juegos", "tribus", "rangos", "elementos", "comidas"];
  const NOMBRE_FILTRO = { juegos: "Juego", tribus: "Tribu", rangos: "Rango", elementos: "Elemento", comidas: "Comida" };
  const ICONO_METODO = { "Fusión": "merge", "Código QR": "qr-code", "Evolución": "trending-up", "Crank-a-kai": "gift",
    "Misión": "scroll-text", "Medallium": "book-open", "Historia": "book-marked", "Intercambio": "repeat" };

  // Filtros rápidos («inteligentes»): los marcados con `desde` se calculan con los datos
  const RAPIDOS = [
    { id: "tribu-YW1", etiqueta: "Tribu más fuerte de YW1", icono: "shield", desde: "tribu-YW1", base: { juegos: ["YW1"] } },
    { id: "fuerte-YW1", etiqueta: "Los S de YW1", icono: "swords", f: { juegos: ["YW1"], rangos: ["S"] } },
    { id: "comida", etiqueta: "Comida más aceptada", icono: "utensils", desde: "comida" },
    { id: "rango-s", etiqueta: "Solo rango S (los dos juegos)", icono: "crown", f: { rangos: ["S"] } },
    { id: "yw1", etiqueta: "Solo Yo-kai Watch 1", icono: "gamepad-2", f: { juegos: ["YW1"] } },
    { id: "yw3", etiqueta: "Solo Yo-kai Watch 3", icono: "gamepad-2", f: { juegos: ["YW3"] } },
    { id: "elemento", etiqueta: "Elemento más común", icono: "flame", desde: "elemento" },
  ];

  const vacio = () => ({ juegos: [], tribus: [], rangos: [], elementos: [], comidas: [] });
  const estado = { f: vacio(), pestana: "resumen", galeria: { pagina: 1, q: "" }, opciones: null, destacados: [] };
  const graficos = {};

  const esc = (t) => String(t ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const iconos = () => lucide.createIcons();

  // ---------- Filtros: estado, URL y API ----------
  function qs(f = estado.f, extra = {}) {
    const p = new URLSearchParams();
    CLAVES.forEach((k) => { if (f[k].length) p.set(k, f[k].join(",")); });
    Object.entries(extra).forEach(([k, v]) => { if (v !== "" && v != null) p.set(k, v); });
    const s = p.toString();
    return s ? "?" + s : "";
  }

  // Une la consulta de filtros con parámetros propios del endpoint
  const con = (q, extra) => q + (q ? "&" : "?") + extra;

  function leerUrl() {
    const p = new URLSearchParams(location.search);
    CLAVES.forEach((k) => { const v = p.get(k); estado.f[k] = v ? v.split(",").filter(Boolean) : []; });
    const tab = location.hash.slice(1);
    if ($(`[data-panel="${tab}"]`)) estado.pestana = tab;
  }

  function escribirUrl() {
    history.replaceState(null, "", location.pathname + qs() + "#" + estado.pestana);
  }

  async function api(ruta) {
    const r = await fetch(API + ruta);
    if (!r.ok) throw new Error(ruta + " -> " + r.status);
    return r.json();
  }

  const etiqueta = (clave, valor) => (clave === "juegos" ? JUEGOS[valor] || valor : clave === "rangos" ? "Rango " + valor : valor);

  function textoFiltros(f = estado.f) {
    return CLAVES.filter((k) => f[k].length)
      .map((k) => `${NOMBRE_FILTRO[k]}: ${f[k].map((v) => etiqueta(k, v)).join(", ")}`).join(" · ");
  }

  /** Cambia los filtros y recarga. `reemplazar` empieza de cero (filtros rápidos). */
  function aplicar(nuevo, reemplazar = false) {
    const base = reemplazar ? vacio() : { ...estado.f };
    Object.entries(nuevo).forEach(([k, v]) => { if (CLAVES.includes(k)) base[k] = [...v]; });
    estado.f = base;
    estado.galeria.pagina = 1;
    actualizarBarra();
    escribirUrl();
    cargarPestana();
  }

  function alternar(clave, valor) {
    const lista = estado.f[clave];
    aplicar({ [clave]: lista.includes(valor) ? lista.filter((v) => v !== valor) : [...lista, valor] });
  }

  // ---------- Barra de filtros ----------
  function pintarMenu(div) {
    const clave = div.dataset.filtro;
    const menu = div.querySelector(".menu");
    if (clave === "rapidos") {
      menu.innerHTML = RAPIDOS.map((r) => `<button class="opcion-rapida" data-rapido="${r.id}">
        <i data-lucide="${r.icono}"></i>${esc(r.etiqueta)}</button>`).join("");
    } else {
      const sel = estado.f[clave];
      menu.innerHTML = (estado.opciones?.[clave] || []).map((o) => `<label class="opcion">
          <input type="checkbox" value="${esc(o.valor)}" ${sel.includes(o.valor) ? "checked" : ""}>
          <span>${esc(etiqueta(clave, o.valor))}</span><small>${NUM.format(o.yokai)} Yo-kai</small></label>`).join("") +
        `<button class="menu-todos" data-todos="${clave}">Ver todos</button>`;
    }
    iconos();
  }

  function actualizarBarra() {
    $$(".filtro[data-filtro]").forEach((div) => {
      const clave = div.dataset.filtro;
      if (clave === "rapidos") return;
      const n = estado.f[clave].length;
      div.querySelector(".cuenta").textContent = n ? n : "";
      div.classList.toggle("activo", n > 0);
    });
    const chips = [];
    CLAVES.forEach((k) => estado.f[k].forEach((v) => chips.push(
      `<button class="chip-filtro" data-quitar="${k}" data-valor="${esc(v)}">${NOMBRE_FILTRO[k]}: <b>${esc(etiqueta(k, v))}</b><i data-lucide="x"></i></button>`)));
    $("#activos").innerHTML = chips.join("");
    $("#activos").hidden = chips.length === 0;
    $("#limpiar").hidden = chips.length === 0;
    iconos();
  }

  async function aplicarRapido(id) {
    const r = RAPIDOS.find((x) => x.id === id);
    if (r.f) { aplicar(r.f, true); return; }
    const base = r.base ? { ...vacio(), ...r.base } : estado.f;
    const d = await api("/api/destacados" + qs(base));
    const dest = d.find((x) => x.clave === r.desde);
    if (dest) aplicar({ ...(r.base || {}), ...dest.filtro }, Boolean(r.base));
  }

  // ---------- Gráficos (Chart.js) ----------
  Chart.defaults.font.family = "Inter, system-ui, sans-serif";
  Chart.defaults.font.size = 12;
  Chart.defaults.color = COLOR.texto;
  Chart.defaults.plugins.legend.display = false;
  Object.assign(Chart.defaults.plugins.tooltip, {
    backgroundColor: "#0a0a0a", padding: 10, cornerRadius: 8, displayColors: false, titleFont: { weight: "600" },
  });

  function grafico(id, config) {
    graficos[id]?.destroy();
    graficos[id] = new Chart(document.getElementById(id), config);
  }

  const ejes = (horizontal) => ({
    [horizontal ? "y" : "x"]: { grid: { display: false }, border: { display: false } },
    [horizontal ? "x" : "y"]: {
      beginAtZero: true, grid: { color: COLOR.grilla }, border: { display: false },
      ticks: { precision: 0, callback: (v) => NUM.format(v) },
    },
  });

  // Clic en una barra = filtrar por ese valor (y la mano indica que se puede)
  const alClic = (clave, valores) => ({
    onClick: (_, el) => { if (el.length) alternar(clave, valores[el[0].index]); },
    onHover: (e, el) => { e.native.target.style.cursor = el.length ? "pointer" : "default"; },
  });

  // El valor escrito al final de cada barra horizontal (o encima, si es vertical)
  const valores = (formato = (v) => NUM.format(v)) => ({
    id: "valores",
    afterDatasetsDraw(chart) {
      const { ctx } = chart;
      const horizontal = chart.options.indexAxis === "y";
      chart.data.datasets.forEach((ds, di) => {
        chart.getDatasetMeta(di).data.forEach((barra, i) => {
          ctx.save();
          ctx.font = "600 11px Inter";
          ctx.fillStyle = "#0a0a0a";
          ctx.textAlign = horizontal ? "left" : "center";
          ctx.textBaseline = horizontal ? "middle" : "bottom";
          ctx.fillText(formato(ds.data[i]), horizontal ? barra.x + 6 : barra.x, horizontal ? barra.y : barra.y - 4);
          ctx.restore();
        });
      });
    },
  });

  function barras(id, etiquetas, datos, opciones = {}) {
    const horizontal = Boolean(opciones.horizontal);
    grafico(id, {
      type: "bar",
      data: { labels: etiquetas, datasets: [{ data: datos, backgroundColor: opciones.colores || COLOR.rojo,
        borderRadius: 4, borderSkipped: false, maxBarThickness: opciones.grosor || 30 }] },
      options: {
        indexAxis: horizontal ? "y" : "x", maintainAspectRatio: false, scales: ejes(horizontal),
        layout: { padding: horizontal ? { right: 44 } : { top: 18 } },
        plugins: { tooltip: { callbacks: opciones.tooltip || {} } }, ...(opciones.clic || {}),
      },
      plugins: [valores(opciones.formato)],
    });
  }

  // Resalta los que empatan en el primer lugar; si hay filtro activo, resalta los elegidos
  function coloresTop(lista, valor, clave) {
    const elegidos = clave ? estado.f[clave] : [];
    if (elegidos.length) return lista.map((x) => (elegidos.includes(x.nombre ?? x.tribu) ? COLOR.rojo : COLOR.suave));
    const mejor = Math.max(...lista.map(valor));
    return lista.map((x) => (valor(x) === mejor ? COLOR.rojo : COLOR.suave));
  }

  // ---------- Resumen ----------
  async function cargarResumen() {
    const q = qs();
    const [res, dest, tribus, rangos, elementos, comidas, zonas, top, metodos] = await Promise.all([
      api("/api/resumen" + q), api("/api/destacados" + q), api("/api/tribus" + q), api("/api/rangos" + q),
      api("/api/elementos" + q), api("/api/comidas" + q), api("/api/zonas" + con(q, "limite=10")),
      api("/api/top" + con(q, "n=5")), api("/api/metodos" + q),
    ]);
    const juegos = res.porJuego.map((j) => j.nombre);
    $("#titulo-resumen").textContent = "Resumen · " + (juegos.length === 1 ? JUEGOS[juegos[0]] : "los dos juegos");
    pintarKpis(res);
    pintarDestacados(dest);

    ["YW1", "YW3"].forEach((juego) => {
      const lista = tribus.filter((t) => t.juego === juego);
      $(`[data-juego="${juego}"]`).hidden = lista.length === 0;
      if (!lista.length) return;
      barras(`g-tribus-${juego}`, lista.map((t) => t.tribu), lista.map((t) => t.promedio), {
        horizontal: true, colores: coloresTop(lista, (t) => t.promedio, "tribus"), formato: (v) => DEC.format(v),
        tooltip: { label: (c) => `${DEC.format(lista[c.dataIndex].promedio)} de promedio · ${lista[c.dataIndex].yokai} Yo-kai · máximo ${NUM.format(lista[c.dataIndex].maximo)}` },
        clic: alClic("tribus", lista.map((t) => t.tribu)),
      });
    });
    $("#tribus-tarjetas").classList.toggle("g2", juegos.length !== 1);

    document.querySelectorAll(".leyenda .cuadro").forEach((c) => {
      c.parentElement.hidden = !juegos.includes(c.classList.contains("yw1") ? "YW1" : "YW3");
    });
    grafico("g-rangos", {
      type: "bar",
      data: {
        labels: RANGOS,
        datasets: ["YW1", "YW3"].filter((j) => juegos.includes(j)).map((j) => ({
          label: JUEGOS[j], backgroundColor: COLOR[j.toLowerCase()], borderRadius: 4, maxBarThickness: 26,
          data: RANGOS.map((r) => (rangos.find((x) => x.juego === j && x.rango === r) || { yokai: 0 }).yokai),
        })),
      },
      options: { maintainAspectRatio: false, scales: ejes(false), layout: { padding: { top: 18 } },
        plugins: { tooltip: { displayColors: true } }, ...alClic("rangos", RANGOS) },
      plugins: [valores()],
    });

    barras("g-elementos", elementos.map((e) => e.nombre), elementos.map((e) => e.yokai), {
      colores: coloresTop(elementos, (e) => e.yokai, "elementos"), clic: alClic("elementos", elementos.map((e) => e.nombre)),
    });

    const comidasTop = comidas.slice(0, 12);
    barras("g-comidas", comidasTop.map((c) => c.nombre), comidasTop.map((c) => c.yokai), {
      horizontal: true, grosor: 18, colores: coloresTop(comidasTop, (c) => c.yokai, "comidas"),
      clic: alClic("comidas", comidasTop.map((c) => c.nombre)),
    });

    barras("g-zonas", zonas.map((z) => z.nombre), zonas.map((z) => z.yokai), {
      horizontal: true, grosor: 18, colores: zonas.map((_, i) => (i === 0 ? COLOR.negro : "#9a9aa2")),
    });

    pintarTop(top);
    pintarMetodos(metodos);
  }

  function pintarKpis(r) {
    const conRango = r.yokai - r.jefes; // los jefes no tienen rango
    const pct = (n) => (conRango ? DEC.format((n * 100) / conRango) + " %" : "—");
    const kpis = [
      ["Yo-kai", NUM.format(r.yokai), r.porJuego.map((j) => `${NUM.format(j.yokai)} ${j.nombre}`).join(" · "), "ghost"],
      ["Rango S", NUM.format(r.rangoS), pct(r.rangoS) + " de los que tienen rango", "crown"],
      ["Tribus", NUM.format(r.tribus), `${NUM.format(r.jefes)} jefes aparte`, "shield"],
      ["Zonas", NUM.format(r.zonas), "lugares del mapa", "map-pin"],
      ["Solo por fusión", NUM.format(r.soloFusion), "no aparecen en el mapa", "merge"],
    ];
    $("#kpis").innerHTML = kpis.map(([t, v, pie, ic]) => `<div class="kpi">
      <span class="kpi-icono"><i data-lucide="${ic}"></i></span>
      <div class="kpi-etiqueta">${t}</div><div class="kpi-valor">${v}</div><div class="kpi-pie">${esc(pie)}</div></div>`).join("");
    iconos();
  }

  function pintarDestacados(lista) {
    estado.destacados = lista;
    $("#destacados").innerHTML = lista.map((d, i) => {
      const filtra = Object.keys(d.filtro).length > 0;
      return `<button class="destacado ${filtra ? "" : "fijo"}" data-destacado="${i}" ${filtra ? "" : "disabled"}
        title="${filtra ? "Filtrar por esto" : ""}">
        <span class="destacado-icono"><i data-lucide="${esc(d.icono)}"></i></span>
        <span class="destacado-titulo">${esc(d.titulo)}</span>
        <span class="destacado-valor">${esc(d.valor)}</span>
        <span class="destacado-detalle">${esc(d.detalle)}</span></button>`;
    }).join("");
    iconos();
  }

  // Imágenes © Level-5 (vía Yo-kai Watch Wiki). La wiki exige el Referer de la página: no usar no-referrer.
  const imagen = (y) => y.imagen
    ? `<img src="${esc(y.imagen)}" alt="${esc(y.nombre)}" loading="lazy" onerror="this.style.visibility='hidden'">`
    : `<span class="sin-imagen"><i data-lucide="ghost"></i></span>`;

  function pintarTop(top) {
    $("#top").innerHTML = top.map((t) => `<div>
        <h3><i data-lucide="gamepad-2"></i>${esc(t.nombre)}</h3>
        <div class="top-lista">${t.yokai.map((y, i) => `<div class="top-item">
          <span class="puesto">${i + 1}</span>${imagen(y)}<b>${esc(y.nombre)}</b>
          <small><span class="rango ${esc(y.rango)}">${esc(y.rango)}</span> · ${NUM.format(y.totalStats)}</small></div>`).join("")}
        </div></div>`).join("") || `<p class="suave">Sin Yo-kai con estos filtros</p>`;
    iconos();
  }

  function pintarMetodos(lista) {
    const max = Math.max(1, ...lista.map((m) => m.yokai));
    $("#t-metodos").innerHTML = lista.slice(0, 8).map((m) => `<tr>
      <td class="texto-largo"><span class="con-icono"><i data-lucide="${ICONO_METODO[m.nombre] || "circle-dot"}"></i>${esc(m.nombre)}</span>
        <div class="pista"><i style="width:${(m.yokai * 100) / max}%"></i></div></td>
      <td class="num">${NUM.format(m.yokai)} <span class="apoyo">Yo-kai</span></td></tr>`).join("");
    iconos();
  }

  // ---------- YW1 vs YW3 ----------
  async function cargarVersus() {
    const sinJuego = { ...estado.f, juegos: [] };
    const datos = await api("/api/comparativo" + qs(sinJuego));
    const otros = textoFiltros(sinJuego);
    $("#versus-nota").textContent = "Se comparan siempre los dos juegos" + (otros ? " · " + otros : "");
    $("#versus").innerHTML = datos.map((j) => `<div class="versus-juego ${j.juego}">
      <h3><i data-lucide="gamepad-2"></i>${esc(j.nombre)}</h3>
      <div class="versus-datos">
        <div><b>${NUM.format(j.yokai)}</b><span>Yo-kai</span></div>
        <div><b>${NUM.format(j.rangoS)}</b><span>de rango S (${DEC.format(j.porcentajeS)} %)</span></div>
        <div><b>${NUM.format(j.soloFusion)}</b><span>solo por fusión</span></div>
      </div></div>`).join("");
    const filas = [
      ["Tribu más fuerte", (j) => `${esc(j.tribuTop || "—")} <span class="apoyo">(${DEC.format(j.tribuTopPromedio)})</span>`],
      ["Comida que más Yo-kai aceptan", (j) => `${esc(j.comidaTop || "—")} <span class="apoyo">(${NUM.format(j.comidaTopYokai)})</span>`],
      ["Zona con más Yo-kai", (j) => `${esc(j.zonaTop || "—")} <span class="apoyo">(${NUM.format(j.zonaTopYokai)})</span>`],
      ["Promedio de stats (sin jefes)", (j) => DEC.format(j.promedioStats)],
    ];
    $("#t-versus").innerHTML = `<thead><tr><th></th>${datos.map((j) => `<th class="${j.juego.toLowerCase()}">${esc(j.nombre)}</th>`).join("")}</tr></thead>
      <tbody>${filas.map(([t, f]) => `<tr><td><b>${t}</b></td>${datos.map((j) => `<td class="${j.juego.toLowerCase()}">${f(j)}</td>`).join("")}</tr>`).join("")}</tbody>`;
    const colores = datos.map((j) => COLOR[j.juego.toLowerCase()]);
    barras("g-versus-s", datos.map((j) => j.nombre), datos.map((j) => j.porcentajeS), { colores, grosor: 60, formato: (v) => DEC.format(v) + " %" });
    barras("g-versus-fusion", datos.map((j) => j.nombre), datos.map((j) => j.soloFusion), { colores, grosor: 60 });
    iconos();
  }

  // ---------- Galería de Yo-kai ----------
  async function cargarGaleria() {
    const g = estado.galeria;
    const p = await api("/api/yokai" + con(qs(), `pagina=${g.pagina}` + (g.q ? "&q=" + encodeURIComponent(g.q) : "")));
    const paginas = Math.max(1, Math.ceil(p.total / p.porPagina));
    $("#total-yokai").textContent = `${NUM.format(p.total)} Yo-kai`;
    $("#galeria").innerHTML = p.filas.map((y) => `<article class="ficha">
        ${imagen(y)}
        <span class="ficha-num">${y.numero != null ? "#" + String(y.numero).padStart(3, "0") : "Jefe"}</span>
        <span class="ficha-juego ${esc(y.juego)}">${esc(y.juego)}</span>
        <div class="ficha-nombre">${esc(y.nombre)}</div>
        <div class="ficha-datos">${y.rango ? `<span class="rango ${esc(y.rango)}">${esc(y.rango)}</span>` : ""}
          <span>${esc(y.tribu)}</span>${y.elemento ? `<span>${esc(y.elemento)}</span>` : ""}${y.comida ? `<span>${esc(y.comida)}</span>` : ""}</div>
        ${y.totalStats != null ? `<div class="ficha-stats">Stats: <b>${NUM.format(y.totalStats)}</b></div>` : ""}
      </article>`).join("");
    $("#galeria-vacia").hidden = p.total > 0;
    $("#pag-num").textContent = `Página ${p.pagina} de ${paginas}`;
    $("#pag-ant").disabled = p.pagina <= 1;
    $("#pag-sig").disabled = p.pagina >= paginas;
    iconos();
  }

  // ---------- Hallazgos ----------
  async function cargarHallazgos() {
    const lista = await api("/api/hallazgos" + qs());
    const t = textoFiltros();
    $("#hallazgos-filtros").textContent = "Las cuatro preguntas, respondidas con los datos" + (t ? " · " + t : "");
    $("#hallazgos").innerHTML = lista.map((h) => `<div class="hallazgo">
      <span class="hallazgo-icono"><i data-lucide="${esc(h.icono)}"></i></span>
      <div><h3>${esc(h.titulo)}</h3><p>${esc(h.texto)}</p></div></div>`).join("") ||
      `<p class="suave">Sin datos con estos filtros</p>`;
    iconos();
  }

  // ---------- Pestañas y arranque ----------
  const CARGAS = { resumen: cargarResumen, versus: cargarVersus, yokai: cargarGaleria, hallazgos: cargarHallazgos };

  async function cargarPestana() {
    try {
      await CARGAS[estado.pestana]();
    } catch (e) {
      console.error(e);
    }
  }

  function cambiarPestana(tab) {
    estado.pestana = tab;
    $$(".pestanas button").forEach((b) => b.classList.toggle("activa", b.dataset.tab === tab));
    $$("[data-panel]").forEach((p) => { p.hidden = p.dataset.panel !== tab; });
    escribirUrl();
    cargarPestana();
  }

  async function iniciar() {
    leerUrl();
    try {
      const [opciones, salud] = await Promise.all([api("/api/opciones"), api("/api/salud")]);
      estado.opciones = opciones;
      $("#chip-mongo span").textContent = `MongoDB ${salud.mongo} · ${salud.baseDatos}`;
    } catch (e) {
      $("#chip-mongo span").textContent = "API sin conexión";
    }
    actualizarBarra();
    cambiarPestana(estado.pestana);
  }

  document.addEventListener("click", (e) => {
    const abierto = e.target.closest(".filtro");
    $$(".filtro").forEach((div) => {
      const m = div.querySelector(".menu");
      if (div === abierto && e.target.closest(".filtro-boton")) {
        if (m.hidden) pintarMenu(div);
        m.hidden = !m.hidden;
      } else if (div !== abierto) {
        m.hidden = true;
      }
    });
    const quitar = e.target.closest("[data-quitar]");
    if (quitar) alternar(quitar.dataset.quitar, quitar.dataset.valor);
    const todos = e.target.closest("[data-todos]");
    if (todos) { aplicar({ [todos.dataset.todos]: [] }); todos.closest(".menu").hidden = true; }
    const rapido = e.target.closest("[data-rapido]");
    if (rapido) { rapido.closest(".menu").hidden = true; aplicarRapido(rapido.dataset.rapido); }
    const dest = e.target.closest("[data-destacado]");
    if (dest && !dest.disabled) aplicar(estado.destacados[Number(dest.dataset.destacado)].filtro);
  });

  document.addEventListener("change", (e) => {
    const caja = e.target.closest(".menu input[type=checkbox]");
    if (!caja) return;
    alternar(caja.closest(".filtro").dataset.filtro, caja.value);
  });

  window.addEventListener("hashchange", () => {
    const tab = location.hash.slice(1);
    if (document.querySelector(`[data-panel="${tab}"]`) && tab !== estado.pestana) cambiarPestana(tab);
  });
  $("#limpiar").addEventListener("click", () => aplicar({}, true));
  $$(".pestanas button").forEach((b) => b.addEventListener("click", () => cambiarPestana(b.dataset.tab)));
  let espera;
  $("#buscar").addEventListener("input", (e) => {
    clearTimeout(espera);
    espera = setTimeout(() => { estado.galeria.q = e.target.value.trim(); estado.galeria.pagina = 1; cargarGaleria(); }, 300);
  });
  $("#pag-ant").addEventListener("click", () => { estado.galeria.pagina--; cargarGaleria(); });
  $("#pag-sig").addEventListener("click", () => { estado.galeria.pagina++; cargarGaleria(); });

  iconos();
  iniciar();
})();
