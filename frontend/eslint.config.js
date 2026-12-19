import js from '@eslint/js';
import globals from 'globals';
import react from 'eslint-plugin-react';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import prettier from 'eslint-config-prettier';

export default [
  { ignores: ['dist', 'node_modules'] },
  {
    files: ['**/*.{js,jsx}'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: { ...globals.browser },
      parserOptions: { ecmaFeatures: { jsx: true } },
    },
    settings: { react: { version: '18.3' } },
    plugins: {
      react,
      'react-hooks': reactHooks,
      'react-refresh': reactRefresh,
    },
    rules: {
      ...js.configs.recommended.rules,
      ...react.configs.recommended.rules,
      ...react.configs['jsx-runtime'].rules,
      ...reactHooks.configs.recommended.rules,
      // Proyecto en JavaScript sin TypeScript: las props se documentan con JSDoc.
      'react/prop-types': 'off',
      'react-refresh/only-export-components': ['warn', { allowConstantExport: true }],
      'no-unused-vars': ['error', { argsIgnorePattern: '^_', caughtErrors: 'none' }],
      'no-empty': ['error', { allowEmptyCatch: false }],
    },
  },
  {
    // Las llamadas HTTP van solo en src/api/*Api.js: el resto de la app no usa axios ni la instancia `api`.
    files: ['src/**/*.{js,jsx}'],
    ignores: ['src/api/**'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          paths: [{ name: 'axios', message: 'Usá las funciones de src/api/*Api.js.' }],
          patterns: [
            { group: ['**/axiosConfig', '**/axiosConfig.js'], message: 'Usá las funciones de src/api/*Api.js.' },
          ],
        },
      ],
    },
  },
  {
    // Colores solo con los tokens de src/theme/tokens.js (bg-marca, text-texto-secundario, bg-exito-fondo...):
    // nada de paletas de Tailwind (gray-500, primary-600, white) ni hexadecimales sueltos.
    files: ['src/**/*.{js,jsx}'],
    ignores: [
      'src/theme/**',
      // Pantallas que todavía no se rediseñaron (v2.1.0): cada ticket saca de acá las que toca.
      'src/components/admin/ClienteDetalle.jsx',
      'src/components/admin/CuotaList.jsx',
      'src/components/admin/PagoHistorial.jsx',
      'src/components/admin/PrestamoDetail.jsx',
      'src/components/admin/PrestamoForm.jsx',
      'src/components/admin/PrestamoList.jsx',
      'src/components/cliente/HistorialPrestamos.jsx',
      'src/components/cliente/PrestamoActivo.jsx',
      'src/pages/CambiarPasswordPage.jsx',
      'src/pages/LoginPage.jsx',
      'src/pages/PerfilPage.jsx',
      'src/pages/admin/ClientesPage.jsx',
      'src/pages/admin/ConfiguracionPage.jsx',
      'src/pages/admin/DashboardPage.jsx',
      'src/pages/admin/PrestamosPage.jsx',
      'src/pages/admin/ReportesPage.jsx',
      'src/pages/cliente/MiPrestamoPage.jsx',
      'src/pages/plataforma/PrestamistasPage.jsx',
    ],
    rules: {
      'no-restricted-syntax': [
        'error',
        ...['Literal', 'TemplateElement'].flatMap((nodo) => {
          const valor = nodo === 'Literal' ? 'value' : 'value.raw';
          return [
            {
              selector: `${nodo}[${valor}=/\\b(bg|text|border|ring|from|to|via|divide|outline|fill|stroke|placeholder|shadow)-(gray|slate|zinc|neutral|stone|red|orange|amber|yellow|lime|green|emerald|teal|cyan|sky|blue|indigo|violet|purple|fuchsia|pink|rose|primary|white|black)\\b/]`,
              message: 'Usá un token de color (src/theme/tokens.js), no la paleta de Tailwind.',
            },
            {
              selector: `${nodo}[${valor}=/#[0-9a-fA-F]{3,8}\\b/]`,
              message: 'Usá un token de color (src/theme/tokens.js), no un hexadecimal.',
            },
          ];
        }),
      ],
    },
  },
  {
    files: ['*.config.js'],
    languageOptions: { globals: { ...globals.node } },
  },
  prettier,
];
