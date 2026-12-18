import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './app/App';
import { initializeTheme } from './stores/theme';
import './styles/tokens.css';
import './styles/app.css';

initializeTheme();

const root = document.getElementById('root');
if (!root) throw new Error('Missing GeoOps root element');

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
