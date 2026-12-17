import logoBanner from '../../resources/logos/logo.png';

/**
 * Marco de las pantallas sin sesión (recuperación de contraseña, invitación): tarjeta centrada con el logo y un título.
 * @param {Object} props
 * @param {React.ReactNode} props.titulo - Título debajo del logo
 * @param {React.ReactNode} props.children - Contenido de la tarjeta
 */
function PantallaPublica({ titulo, children }) {
  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50 px-4">
      <div className="max-w-sm w-full p-8 bg-white rounded-xl shadow-lg">
        <div className="text-center mb-6">
          <img src={logoBanner} alt="PrestApp" className="w-32 mx-auto mb-2" />
          <h2 className="text-lg font-bold text-gray-800">{titulo}</h2>
        </div>
        {children}
      </div>
    </div>
  );
}

export default PantallaPublica;
