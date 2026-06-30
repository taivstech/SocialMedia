import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8888/api';

let store = null;

export const setStore = (storeInstance) => {
  store = storeInstance;
};

// Create axios instance
const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true, // IMPORTANT: Send cookies with requests
});

// Request interceptor: Add access token to Authorization header
axiosInstance.interceptors.request.use(
  (config) => {
    if (!store) return config;
    
    const state = store.getState();
    const accessToken = state.auth.accessToken;
    
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
    }
    
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Response interceptor: Handle 401 errors and refresh token
let isRefreshing = false;
let failedQueue = [];

const processQueue = (error, token = null) => {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error);
    } else {
      prom.resolve(token);
    }
  });
  
  failedQueue = [];
};

axiosInstance.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    
    // If error is not 401 or request is to /auth/refresh, reject immediately
    if (error.response?.status !== 401 || originalRequest.url?.includes('/auth/refresh')) {
      return Promise.reject(error);
    }
    
    // If already retrying, reject
    if (originalRequest._retry) {
      store.dispatch(clearAuth());
      window.location.href = '/login';
      return Promise.reject(error);
    }
    
    if (isRefreshing) {
      // Queue this request while refreshing
      return new Promise((resolve, reject) => {
        failedQueue.push({ resolve, reject });
      })
        .then((token) => {
          originalRequest.headers.Authorization = `Bearer ${token}`;
          return axiosInstance(originalRequest);
        })
        .catch((err) => {
          return Promise.reject(err);
        });
    }
    
    originalRequest._retry = true;
    isRefreshing = true;
    
    try {
      if (!store) {
        return Promise.reject(new Error('Store not initialized'));
      }
      
      // Attempt to refresh token
      const state = store.getState();
      const oldAccessToken = state.auth.accessToken;
      
      const response = await axios.post(
        `${API_BASE_URL}/auth/refresh`,
        { accessToken: oldAccessToken }, // Old token for blacklisting
        {
          withCredentials: true, // Send refresh token cookie
        }
      );
      
      const { access_token } = response.data.result;
      
      // Dynamically import to avoid circular dependency
      const { updateAccessToken } = await import('../redux/slices/authSlice');
      
      // Update token in Redux store
      store.dispatch(updateAccessToken(access_token));
      
      // Update Authorization header
      originalRequest.headers.Authorization = `Bearer ${access_token}`;
      
      // Process queued requests
      processQueue(null, access_token);
      
      // Retry original request
      return axiosInstance(originalRequest);
    } catch (refreshError) {
      // Refresh failed, logout user
      processQueue(refreshError, null);
      
      if (store) {
        // Dynamically import to avoid circular dependency
        const { clearAuth } = await import('../redux/slices/authSlice');
        store.dispatch(clearAuth());
      }
      
      window.location.href = '/login';
      return Promise.reject(refreshError);
    } finally {
      isRefreshing = false;
    }
  }
);

export default axiosInstance;
