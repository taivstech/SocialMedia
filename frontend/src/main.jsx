import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { BrowserRouter } from 'react-router-dom'
import { Provider } from 'react-redux'
import { store } from './redux'
import { AuthProvider } from './context/AuthContext'
import { setStore as setAxiosStore } from './api/axios'
import { setStore as setWebSocketStore } from './services/websocket'

// Set store reference for services to avoid circular dependencies
setAxiosStore(store);
setWebSocketStore(store);

createRoot(document.getElementById('root')).render(
  <Provider store={store}>
    <BrowserRouter>
      <AuthProvider>
        <App />
      </AuthProvider>
    </BrowserRouter>
  </Provider>
)
