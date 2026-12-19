import plugin from 'tailwindcss/plugin';
import { colores, estados, fuente, radios, sombras, tipografia } from './src/theme/tokens.js';

/** `#217A4B` → `33 122 75`, el formato que Tailwind necesita para aplicar opacidad (`bg-marca/50`). */
const canales = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16)).join(' ');

/** Variable CSS de cada color: `--color-marca`, `--color-exito`, `--color-exito-fondo`... */
const variables = {
  ...Object.fromEntries(Object.entries(colores).map(([nombre, hex]) => [`--color-${nombre}`, canales(hex)])),
  ...Object.fromEntries(
    Object.entries(estados).flatMap(([nombre, { texto, fondo }]) => [
      [`--color-${nombre}`, canales(texto)],
      [`--color-${nombre}-fondo`, canales(fondo)],
    ])
  ),
};

const desdeVariable = (nombre) => `rgb(var(--color-${nombre}) / <alpha-value>)`;

/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        ...Object.fromEntries(Object.keys(colores).map((nombre) => [nombre, desdeVariable(nombre)])),
        ...Object.fromEntries(
          Object.keys(estados).map((nombre) => [
            nombre,
            { DEFAULT: desdeVariable(nombre), fondo: desdeVariable(`${nombre}-fondo`) },
          ])
        ),
        // Escala anterior, todavía usada por pantallas que se rediseñan en tickets siguientes. No usar en código nuevo.
        primary: {
          50: '#f0faf4',
          100: '#e8f5ee',
          200: '#c6e7d4',
          300: '#8fd4aa',
          400: '#4dba7a',
          500: '#2d9d5f',
          600: '#217a4b',
          700: '#1a5c3a',
          800: '#164a2f',
          900: '#123d27',
        },
      },
      fontFamily: { sans: fuente },
      fontSize: tipografia,
      borderRadius: radios,
      boxShadow: sombras,
    },
  },
  plugins: [
    // Publica los tokens como variables CSS: un prestamista puede cambiar `--color-marca` sin tocar componentes.
    plugin(({ addBase }) => addBase({ ':root': variables })),
  ],
};
