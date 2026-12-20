import { canales, coloresDeMarca } from '../theme/tokens';

/**
 * Pinta la app con el color de marca del prestamista: reemplaza las variables `--color-marca`, `--color-marca-fuerte`
 * y `--color-marca-suave` que publica Tailwind, así que todo lo que usa `bg-marca`, `text-marca`... cambia sin tocar
 * los componentes. Un color desconocido (o ninguno) deja el verde de PrestApp.
 * @param {string} [color] - `ColorMarca` del backend: VERDE, PETROLEO, AZUL, VIOLETA o GRAFITO
 */
export function aplicarColorDeMarca(color) {
  const { marca, fuerte, suave } = coloresDeMarca[color?.toLowerCase()] ?? coloresDeMarca.verde;
  const raiz = document.documentElement.style;
  raiz.setProperty('--color-marca', canales(marca));
  raiz.setProperty('--color-marca-fuerte', canales(fuerte));
  raiz.setProperty('--color-marca-suave', canales(suave));
}
