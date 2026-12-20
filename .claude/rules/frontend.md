---
paths: ["frontend/**/*.js", "frontend/**/*.jsx"]
---

# Frontend (React + Vite, JavaScript)

- JavaScript con JSX, sin TypeScript. Estilos solo con clases de Tailwind (no hay CSS por componente).
- Llamadas HTTP solo en `src/api/<recurso>Api.js`, como funciones exportadas que usan la instancia `api` de `src/api/axiosConfig.js`
  (baseURL `/api/v1`, agrega el JWT y en un 401 redirige a `/login`). No usar `axios`/`fetch` directo en componentes:
  ESLint (`no-restricted-imports`) prohíbe importar `axios` o `axiosConfig` fuera de `src/api`. Endpoints del portal en `portalApi.js`,
  reportes en `reporteApi.js`.
- El backend envuelve todo en `ApiResponse`: el payload está en `response.data.data`. Para leer la respuesta usar
  `utils/respuestas.js`: `mensajeDeError(err, 'texto por defecto')` (incluye los errores de validación; no leer
  `err.response?.data?.message` a mano) y `contenidoDePagina(data)` para un `Page` de Spring (`{ filas, totalPages }`).
- Estado: hooks `src/hooks/use<Recurso>.js` con `loading`/`error` y funciones `useCallback`. La sesión vive en `context/AuthContext.jsx`
  (token y user en `localStorage`, compartidos entre pestañas, a través de `utils/sesionGuardada.js`: no leer ni escribir
  la sesión a mano). Solo el prestamista elegido con `?prestamista=` (`utils/prestamista.js`) queda en `sessionStorage`.
- Rutas protegidas por rol con `routes/AdminRoute.jsx`, `routes/ClienteRoute.jsx` y `routes/SuperadminRoute.jsx`; la pantalla
  inicial de cada rol, en `utils/session.js#rutaInicial`.
- Componentes: páginas en `pages/admin|cliente|plataforma`, piezas en `components/admin|cliente|plataforma|common`. Reusar
  `components/common` (`Button`, `Input`, `Table`, `Modal`, `Pagination`, `StatusBadge`, `Tabs`; `Alerta` para mensajes de
  error o éxito y `PantallaPublica` para pantallas sin sesión) en vez de copiar sus clases de Tailwind.
- Validaciones de formularios en `utils/validators.js` (contraseña nueva y su repetición: `validarContrasenaNueva`).
- Fechas y montos: usar `utils/formatters.js`. Para fechas no usar `new Date('yyyy-MM-dd')`, que corre el día por zona horaria.
- Textos de UI en español (es-AR). JSDoc en hooks, utilidades y funciones de `api/`.
