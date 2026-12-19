/**
 * Componente de tabs/solapas con estilo pill y contadores opcionales.
 * @param {Object} props
 * @param {Array<{key: string, label: string}>} props.tabs - Definición de tabs
 * @param {string} props.activeTab - Key de la tab activa
 * @param {Function} props.onChange - Callback al cambiar de tab
 * @param {Object} props.counters - Mapa de key -> cantidad (opcional)
 */
function Tabs({ tabs, activeTab, onChange, counters }) {
  return (
    <div role="tablist" className="flex max-w-full overflow-x-auto bg-fondo-suave rounded-campo p-1 gap-1">
      {tabs.map((tab) => {
        const count = counters ? counters[tab.key] : null;
        const activa = activeTab === tab.key;
        return (
          <button
            key={tab.key}
            type="button"
            role="tab"
            aria-selected={activa}
            onClick={() => onChange(tab.key)}
            className={`shrink-0 whitespace-nowrap min-h-11 px-4 sm:px-6 py-2.5 rounded-campo text-apoyo font-medium transition-colors ${
              activa ? 'bg-superficie text-marca-fuerte shadow-baja' : 'text-texto-secundario hover:text-texto'
            }`}
          >
            {tab.label}
            {count !== null && count !== undefined && <span className="ml-1.5 text-minimo">({count})</span>}
          </button>
        );
      })}
    </div>
  );
}

export default Tabs;
