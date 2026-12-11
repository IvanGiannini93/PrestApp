---
paths: ["frontend/**/*.js", "frontend/**/*.jsx"]
---

# Frontend (React + Vite, JavaScript)

- JavaScript con JSX, sin TypeScript. Estilos solo con clases de Tailwind (no hay CSS por componente).
- Llamadas HTTP solo en `src/api/<recurso>Api.js`, como funciones exportadas que usan la instancia `api` de `src/api/axiosConfig.js`
  (baseURL `/api/v1`, agrega el JWT y en un 401 redirige a `/login`). No usar `axios`/`fetch` directo en componentes:
  ESLint (`no-restricted-imports`) prohíbe importar `axios` o `axiosConfig` fuera de `src/api`. Endpoints del portal en `portalApi.js`,
  reportes en `reporteApi.js`.
- El backend envuelve todo en `ApiResponse`: el payload está en `response.data.data`, el mensaje de error en `err.response?.data?.message`.
  Las páginas paginadas vienen como `Page` de Spring (`content`, `totalPages`).
- Estado: hooks `src/hooks/use<Recurso>.js` con `loading`/`error` y funciones `useCallback`. La sesión vive en `context/AuthContext.jsx`
  (token y user en `sessionStorage`).
- Rutas protegidas por rol con `routes/AdminRoute.jsx` y `routes/ClienteRoute.jsx`.
- Componentes: páginas en `pages/admin|cliente`, piezas en `components/admin|cliente|common`. Reusar `components/common`
  (`Button`, `Input`, `Table`, `Modal`, `Pagination`, `StatusBadge`, `Tabs`).
- Fechas y montos: usar `utils/formatters.js`. Para fechas no usar `new Date('yyyy-MM-dd')`, que corre el día por zona horaria.
- Textos de UI en español (es-AR). JSDoc en hooks, utilidades y funciones de `api/`.
