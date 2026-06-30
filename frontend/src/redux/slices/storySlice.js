import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { storyAPI } from '../../api/api';

const normalizeStory = (s) => {
  if (!s) return s;
  return {
    id: s.id,
    userId: s.userId ?? s.user_id,
    username: s.username,
    userAvatar: s.userAvatar ?? s.user_avatar,
    fileUrl: s.fileUrl ?? s.file_url,
    contentType: s.contentType ?? s.content_type,
    createdAt: s.createdAt ?? s.created_at,
    expiresAt: s.expiresAt ?? s.expires_at,
    visibility: s.visibility,
    isOwner: s.isOwner ?? s.is_owner,
  };
};

// Async thunks
export const fetchStories = createAsyncThunk(
  'stories/fetchAll',
  async (_, { rejectWithValue }) => {
    try {
      const response = await storyAPI.getAllStories();
      return (response.data.result || []).map(normalizeStory);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch stories');
    }
  }
);

export const createStory = createAsyncThunk(
  'stories/create',
  async (storyData, { rejectWithValue }) => {
    try {
      const response = await storyAPI.createStory(storyData);
      return normalizeStory(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to create story');
    }
  }
);

export const fetchStoryById = createAsyncThunk(
  'stories/fetchById',
  async (storyId, { rejectWithValue }) => {
    try {
      const response = await storyAPI.getStoryById(storyId);
      return normalizeStory(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch story');
    }
  }
);

export const viewStory = createAsyncThunk(
  'stories/view',
  async (storyId, { rejectWithValue }) => {
    try {
      // Backend currently has no "view story" endpoint.
      // Keep this as a local-only mark for UI purposes.
      return storyId;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to view story');
    }
  }
);

const storySlice = createSlice({
  name: 'stories',
  initialState: {
    items: [],
    isLoading: false,
    error: null,
    viewedStories: [],
  },
  reducers: {
    clearStories: (state) => {
      state.items = [];
    },
    markStoryAsViewed: (state, action) => {
      if (!state.viewedStories.includes(action.payload)) {
        state.viewedStories.push(action.payload);
      }
    },
  },
  extraReducers: (builder) => {
    builder
      // Fetch Stories
      .addCase(fetchStories.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchStories.fulfilled, (state, action) => {
        state.isLoading = false;
        state.items = action.payload;
      })
      .addCase(fetchStories.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Create Story
      .addCase(createStory.fulfilled, (state, action) => {
        state.items.unshift(action.payload);
      })
      // Fetch Story By Id (upsert)
      .addCase(fetchStoryById.fulfilled, (state, action) => {
        const s = action.payload;
        const idx = state.items.findIndex((x) => x.id === s.id);
        if (idx >= 0) state.items[idx] = { ...state.items[idx], ...s };
        else state.items.unshift(s);
      })
      // View Story
      .addCase(viewStory.fulfilled, (state, action) => {
        if (!state.viewedStories.includes(action.payload)) {
          state.viewedStories.push(action.payload);
        }
      });
  },
});

export const { clearStories, markStoryAsViewed } = storySlice.actions;

export default storySlice.reducer;
