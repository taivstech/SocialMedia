import { configureStore } from '@reduxjs/toolkit';
import authReducer from './slices/authSlice';
import postReducer from './slices/postSlice';
import storyReducer from './slices/storySlice';
import notificationReducer from './slices/notificationSlice';
import chatReducer from './slices/chatSlice';
import userReducer from './slices/userSlice';
import presenceReducer from './slices/presenceSlice';

export const store = configureStore({
  reducer: {
    auth: authReducer,
    posts: postReducer,
    stories: storyReducer,
    notifications: notificationReducer,
    chat: chatReducer,
    users: userReducer,
    presence: presenceReducer,
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: {
        // Ignore these action types
        ignoredActions: ['socket/connect', 'socket/disconnect'],
        // Ignore these field paths in all actions
        ignoredActionPaths: ['payload.socket', 'meta.arg.socket'],
        // Ignore these paths in the state
        ignoredPaths: ['socket.client'],
      },
    }),
});

export default store;
