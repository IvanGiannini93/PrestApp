import { useEffect } from 'react';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { AvisosProvider } from './context/AvisosContext';
import { MarcaProvider } from './context/MarcaContext';
import AppRouter from './routes/AppRouter';
import logoSrc from './resources/logos/logo.png';

/**
 * Componente raíz de la aplicación PrestApp.
 * Envuelve la aplicación con el router y proveedores de contexto.
 * Precarga el logo para evitar pixelado en navegación SPA.
 */
function App() {
  useEffect(() => {
    const img = new Image();
    img.src = logoSrc;
  }, []);

  return (
    <BrowserRouter>
      <AuthProvider>
        <MarcaProvider>
          <AvisosProvider>
            <AppRouter />
          </AvisosProvider>
        </MarcaProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
