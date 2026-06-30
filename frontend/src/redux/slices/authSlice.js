import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { authAPI } from '../../api/api';

const normalizeAuthUser = (u) => {
  if (!u) return u;
  return {
    id: u.id,
    username: u.username,
    email: u.email,
    bio: u.bio,
    dob: u.dob,
    location: u.location,
    fullName: u.fullName ?? u.full_name ?? '',
    showOnline: u.showOnline ?? u.show_online,
    profilePicture: u.profilePicture ?? u.profile_picture,
    coverPhoto: u.coverPhoto ?? u.cover_photo,
    roles: u.roles ?? null,
  };
};

// Async thunks
export const login = createAsyncThunk(
  'auth/login',
  async (credentials, { rejectWithValue }) => {
    try {
      const response = await authAPI.login(credentials);
      const authResult = response.data.result;

      // Immediately fetch current user so UI can render without requiring refresh
      try {
        const me = await authAPI.getCurrentUser();
        return { ...authResult, user: normalizeAuthUser(me.data.result) };
      } catch {
        // Still allow login to succeed; AuthContext will retry fetch if needed
        return { ...authResult, user: null };
      }
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Login failed');
    }
  }
);

export const register = createAsyncThunk(
  'auth/register',
  async (userData, { rejectWithValue }) => {
    try {
      const response = await authAPI.register(userData);
      const authResult = response.data.result;

      try {
        const me = await authAPI.getCurrentUser();
        return { ...authResult, user: normalizeAuthUser(me.data.result) };
      } catch {
        return { ...authResult, user: null };
      }
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Registration failed');
    }
  }
);

export const loginWithGoogle = createAsyncThunk(
  'auth/loginWithGoogle',
  async ({ code, redirectUri, codeVerifier, state, stateSignature }, { rejectWithValue }) => {
    try {
      const response = await authAPI.exchangeGoogleCode({
        code,
        redirectUri,
        codeVerifier,
        state,
        stateSignature,
      });
      const authResult = response.data.result;

      try {
        const me = await authAPI.getCurrentUser();
        return { ...authResult, user: normalizeAuthUser(me.data.result) };
      } catch {
        return { ...authResult, user: null };
      }
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Google login failed');
    }
  }
);

export const refreshToken = createAsyncThunk(
  'auth/refreshToken',
  async (_, { getState, rejectWithValue }) => {
    try {
      const { auth } = getState();
      const response = await authAPI.refreshToken(auth.accessToken);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Token refresh failed');
    }
  }
);

export const logout = createAsyncThunk(
  'auth/logout',
  async (_, { getState }) => {
    try {
      const { auth } = getState();
      await authAPI.logout(auth.accessToken);
    } catch (error) {
      // Even if logout fails on backend, clear local state
      console.error('Logout error:', error);
    }
  }
);

export const fetchCurrentUser = createAsyncThunk(
  'auth/fetchCurrentUser',
  async (_, { rejectWithValue }) => {
    try {
      const response = await authAPI.getCurrentUser();
      return normalizeAuthUser(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch user');
    }
  }
);

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    user: null,
    accessToken: null,
    isAuthenticated: false,
    isLoading: false,
    error: null,
  },
  reducers: {
    setCredentials: (state, action) => {
      state.accessToken = action.payload.accessToken;
      state.user = action.payload.user;
      state.isAuthenticated = true;
    },
    clearAuth: (state) => {
      state.user = null;
      state.accessToken = null;
      state.isAuthenticated = false;
      state.error = null;
    },
    updateAccessToken: (state, action) => {
      state.accessToken = action.payload;
    },
  },
  extraReducers: (builder) => {
    builder
      // Login
      .addCase(login.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(login.fulfilled, (state, action) => {
        state.isLoading = false;
        state.accessToken = action.payload.access_token;
        state.isAuthenticated = action.payload.authenticated;
        state.user = action.payload.user ?? state.user;
        state.error = null;
      })
      .addCase(login.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Register
      .addCase(register.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(register.fulfilled, (state, action) => {
        state.isLoading = false;
        state.accessToken = action.payload.access_token;
        state.isAuthenticated = action.payload.authenticated;
        state.user = action.payload.user ?? state.user;
        state.error = null;
      })
      .addCase(register.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Google Login
      .addCase(loginWithGoogle.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(loginWithGoogle.fulfilled, (state, action) => {
        state.isLoading = false;
        state.accessToken = action.payload.access_token;
        state.isAuthenticated = action.payload.authenticated;
        state.user = action.payload.user ?? state.user;
        state.error = null;
      })
      .addCase(loginWithGoogle.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Refresh Token
      .addCase(refreshToken.fulfilled, (state, action) => {
        state.accessToken = action.payload.access_token;
        state.isAuthenticated = action.payload.authenticated;
      })
      .addCase(refreshToken.rejected, (state) => {
        state.user = null;
        state.accessToken = null;
        state.isAuthenticated = false;
      })
      // Logout
      .addCase(logout.fulfilled, (state) => {
        state.user = null;
        state.accessToken = null;
        state.isAuthenticated = false;
        state.error = null;
      })
      // Fetch Current User
      .addCase(fetchCurrentUser.pending, (state) => {
        state.isLoading = true;
      })
      .addCase(fetchCurrentUser.fulfilled, (state, action) => {
        state.isLoading = false;
        state.user = action.payload;
        // If fetchCurrentUser succeeds, user is authenticated
        // Access token is in cookie (handled by axios interceptor)
        state.isAuthenticated = true;
      })
      .addCase(fetchCurrentUser.rejected, (state) => {
        state.isLoading = false;
        state.user = null;
        state.accessToken = null;
        state.isAuthenticated = false;
      });
  },
});

export const { setCredentials, clearAuth, updateAccessToken } = authSlice.actions;

export default authSlice.reducer;
