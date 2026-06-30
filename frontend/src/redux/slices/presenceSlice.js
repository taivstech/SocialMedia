import { createSlice } from '@reduxjs/toolkit';

/**
 * Presence state sourced from backend WebSocket broadcast:
 * - SUB /topic/online-users -> payload: string[] of userId (UUID as string)
 *
 * Backend does NOT send lastSeen timestamps, so we approximate "last seen"
 * locally when a user disappears from the online list.
 */
const presenceSlice = createSlice({
  name: 'presence',
  initialState: {
    onlineUserIds: [], // string[]
    lastSeenByUserId: {}, // { [userId: string]: number(epoch ms) }
  },
  reducers: {
    setOnlineUsers: (state, action) => {
      const next = Array.isArray(action.payload) ? action.payload : [];
      const prevSet = new Set(state.onlineUserIds);
      const nextSet = new Set(next);

      // Users that went offline -> record last seen "now"
      const now = Date.now();
      prevSet.forEach((id) => {
        if (!nextSet.has(id)) {
          state.lastSeenByUserId[id] = now;
        }
      });

      state.onlineUserIds = next;
    },
    markUserSeenOnline: (state, action) => {
      const id = action.payload;
      if (!id) return;
      if (!state.onlineUserIds.includes(id)) state.onlineUserIds.push(id);
    },
  },
});

export const { setOnlineUsers, markUserSeenOnline } = presenceSlice.actions;
export default presenceSlice.reducer;

