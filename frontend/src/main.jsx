import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import 'bootstrap/dist/css/bootstrap.min.css';
import './styles/ineed.css';
import App from './App.jsx';
import AutenticazioneProvider from './components/AutenticazioneProvider.jsx';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <AutenticazioneProvider>
        <App />
      </AutenticazioneProvider>
    </BrowserRouter>
  </React.StrictMode>
);
