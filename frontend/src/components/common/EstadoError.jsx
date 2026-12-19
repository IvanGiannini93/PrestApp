import { RotateCw, TriangleAlert } from 'lucide-react';
import Button from './Button';

/**
 * No se pudieron cargar los datos: lo dice y ofrece «Reintentar». Reemplaza al contenido; nunca se muestran
 * ceros ni listas vacías en su lugar.
 * @param {Object} props
 * @param {string} props.mensaje - Motivo
 * @param {Function} props.onReintentar - Vuelve a pedir los datos (opcional)
 */
function EstadoError({ mensaje, onReintentar }) {
  return (
    <div role="alert" className="flex flex-col items-center text-center gap-2 py-10 px-4">
      <div className="w-12 h-12 mb-1 rounded-full bg-error-fondo flex items-center justify-center">
        <TriangleAlert size={24} className="text-error" aria-hidden="true" />
      </div>
      <p className="text-cuerpo font-medium text-texto">No se pudo cargar</p>
      <p className="text-apoyo text-texto-secundario max-w-sm">{mensaje}</p>
      {onReintentar && (
        <Button variant="secundario" icono={RotateCw} onClick={onReintentar} className="mt-2">
          Reintentar
        </Button>
      )}
    </div>
  );
}

export default EstadoError;
