/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchCurrentUser, refreshToken, clearAuth } from '../redux/slices/authSlice';
import websocketService from '../services/websocket';
import usePresence from '../hooks/usePresence';
import Loading from '../components/ui/Loading';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const dispatch = useDispatch();
  const { isAuthenticated, user, accessToken, isLoading } = useSelector((state) => state.auth);
  const [initializing, setInitializing] = useState(true);
  const [hasInitialized, setHasInitialized] = useState(false);

  // Send presence heartbeat for online status
  usePresence(user?.id);

  // Initialize auth on mount - try to restore session from cookies
  useEffect(() => {
    // IMPORTANT: OAuth callback route (/authenticate) will perform its own login exchange.
    // If we run initAuth here, it may call /auth/refresh before cookies exist and cause noisy 401s.
    if (window.location?.pathname === '/authenticate') {
      setInitializing(false);
      setHasInitialized(true);
      return;
    }
    if (hasInitialized) return; // Only run once on mount

    const initAuth = async () => {
      try {
        // On refresh, Redux token is lost but refresh cookie still exists.
        // We need an access token in JS for STOMP CONNECT (Authorization header),
        // so refresh once if missing.
        if (!accessToken) {
          const refreshResult = await dispatch(refreshToken()).unwrap();
          console.log('Token refreshed for WebSocket:', !!refreshResult?.accessToken);
        }

        await dispatch(fetchCurrentUser()).unwrap();
        
        // Connect WebSocket ONLY after we have a valid token
        const state = window.store?.getState?.();
        const currentToken = state?.auth?.accessToken || accessToken;
        if (currentToken && !websocketService.getConnectionStatus()) {
          console.log('Connecting WebSocket with fresh token');
          // Small delay to ensure Redux state is fully updated
          setTimeout(() => {
            websocketService.connect().catch(err => {
              console.error('WebSocket connection failed:', err);
            });
          }, 100);
        }
      } catch (error) {
        // No valid session - user needs to login
        console.log('No active session, user needs to login', error);
        dispatch(clearAuth());
      } finally {
        setInitializing(false);
        setHasInitialized(true);
      }
    };

    initAuth();
  }, [dispatch, hasInitialized, accessToken]); // Now safe with hasInitialized guard

  // Connect/disconnect WebSocket based on auth status
  useEffect(() => {
    // After login/register, we may have token but user not fetched yet.
    // Fetch user once so Layout can render immediately (no refresh needed).
    if (isAuthenticated && !user && !isLoading) {
      dispatch(fetchCurrentUser()).catch(() => {
        // ignore - ProtectedRoute / Layout will handle auth state
      });
    }

    if (isAuthenticated && user) {
      if (!websocketService.getConnectionStatus()) {
        websocketService.connect().catch((error) => {
          console.error('Failed to connect WebSocket:', error);
        });
      }
    } else {
      if (websocketService.getConnectionStatus()) {
        websocketService.disconnect();
      }
    }

    return () => {
      // Cleanup on unmount
      if (websocketService.getConnectionStatus()) {
        websocketService.disconnect();
      }
    };
  }, [dispatch, isAuthenticated, isLoading, user]);

  if (initializing) {
    return <Loading />;
  }

  return (
    <AuthContext.Provider
      value={{
        isAuthenticated,
        user,
        accessToken,
        isLoading,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return context;
};

export default AuthContext;
