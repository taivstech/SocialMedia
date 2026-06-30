import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { profileAPI, followAPI } from '../../api/api';

const normalizeProfile = (p) => {
  if (!p) return p;
  return {
    id: p.id,
    username: p.username,
    email: p.email,
    fullName: p.fullName ?? p.full_name,
    dob: p.dob,
    bio: p.bio,
    profilePicture: p.profilePicture ?? p.profile_picture,
    coverPhoto: p.coverPhoto ?? p.cover_photo,
    location: p.location,
    showOnline: p.showOnline ?? p.show_online,
    isPrivate: p.isPrivate ?? p.is_private,
    followersCount: p.followersCount ?? p.followers_count ?? 0,
    followingCount: p.followingCount ?? p.following_count ?? 0,
    postsCount: p.postsCount ?? p.posts_count ?? 0,
    isFollowing: p.isFollowing ?? p.is_following ?? false,
    isRequested: p.isRequested ?? p.is_requested ?? false,
    isFollowedBy: p.isFollowedBy ?? p.is_followed_by ?? false,
    canViewContent: p.canViewContent ?? p.can_view_content ?? true,
  };
};

const normalizeFollowUser = (u) => {
  if (!u) return u;
  return {
    userId: u.userId ?? u.user_id,
    username: u.username,
    avatar: u.avatar,
    name: u.name,
    followedAt: u.followedAt ?? u.followed_at,
  };
};

const normalizeFollowRequest = (r) => {
  if (!r) return r;
  return {
    requestId: r.requestId ?? r.request_id,
    userId: r.userId ?? r.user_id,
    username: r.username,
    avatar: r.avatar,
    name: r.name,
    status: r.status,
    requestedAt: r.requestedAt ?? r.requested_at,
  };
};

// Profile thunks
export const fetchProfile = createAsyncThunk(
  'users/fetchProfile',
  async (userId, { rejectWithValue }) => {
    try {
      const response = await profileAPI.getProfile(userId);
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch profile');
    }
  }
);

export const fetchMyProfile = createAsyncThunk(
  'users/fetchMyProfile',
  async (_, { rejectWithValue }) => {
    try {
      const response = await profileAPI.getMyProfile();
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch my profile');
    }
  }
);

export const updateMyProfile = createAsyncThunk(
  'users/updateMyProfile',
  async (profileData, { rejectWithValue }) => {
    try {
      const response = await profileAPI.updateMyProfile(profileData);
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to update profile');
    }
  }
);

export const updateAvatar = createAsyncThunk(
  'users/updateAvatar',
  async (file, { rejectWithValue }) => {
    try {
      const response = await profileAPI.updateAvatar(file);
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to update avatar');
    }
  }
);

export const updateCoverPhoto = createAsyncThunk(
  'users/updateCoverPhoto',
  async (file, { rejectWithValue }) => {
    try {
      const response = await profileAPI.updateCoverPhoto(file);
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to update cover photo');
    }
  }
);

export const updatePrivacy = createAsyncThunk(
  'users/updatePrivacy',
  async (isPrivate, { rejectWithValue }) => {
    try {
      const response = await profileAPI.updatePrivacy(isPrivate);
      return normalizeProfile(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to update privacy');
    }
  }
);

export const searchProfiles = createAsyncThunk(
  'users/searchProfiles',
  async (keyword, { rejectWithValue }) => {
    try {
      const response = await profileAPI.searchProfiles(keyword);
      return (response.data.result || []).map(normalizeProfile);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to search profiles');
    }
  }
);

// Follow thunks (request-based system)
export const sendFollowRequest = createAsyncThunk(
  'users/sendFollowRequest',
  async (userId, { rejectWithValue }) => {
    try {
      await followAPI.sendFollowRequest(userId);
      return { userId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to send follow request');
    }
  }
);

export const acceptFollowRequest = createAsyncThunk(
  'users/acceptFollowRequest',
  async (followerUserId, { rejectWithValue }) => {
    try {
      await followAPI.acceptFollowRequest(followerUserId);
      return { followerUserId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to accept request');
    }
  }
);

export const rejectFollowRequest = createAsyncThunk(
  'users/rejectFollowRequest',
  async (followerUserId, { rejectWithValue }) => {
    try {
      await followAPI.rejectFollowRequest(followerUserId);
      return { followerUserId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to reject request');
    }
  }
);

export const cancelFollowRequest = createAsyncThunk(
  'users/cancelFollowRequest',
  async (followedUserId, { rejectWithValue }) => {
    try {
      await followAPI.cancelFollowRequest(followedUserId);
      return { followedUserId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to cancel request');
    }
  }
);

export const unfollowUser = createAsyncThunk(
  'users/unfollowUser',
  async (followedUserId, { rejectWithValue }) => {
    try {
      await followAPI.unfollow(followedUserId);
      return { followedUserId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to unfollow');
    }
  }
);

export const removeFollower = createAsyncThunk(
  'users/removeFollower',
  async (followerUserId, { rejectWithValue }) => {
    try {
      await followAPI.removeFollower(followerUserId);
      return { followerUserId };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to remove follower');
    }
  }
);

export const fetchFollowers = createAsyncThunk(
  'users/fetchFollowers',
  async (_, { rejectWithValue }) => {
    try {
      const response = await followAPI.getFollowers();
      return (response.data.result || []).map(normalizeFollowUser);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch followers');
    }
  }
);

export const fetchFollowing = createAsyncThunk(
  'users/fetchFollowing',
  async (_, { rejectWithValue }) => {
    try {
      const response = await followAPI.getFollowing();
      return (response.data.result || []).map(normalizeFollowUser);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch following');
    }
  }
);

export const fetchSentRequests = createAsyncThunk(
  'users/fetchSentRequests',
  async (_, { rejectWithValue }) => {
    try {
      const response = await followAPI.getSentRequests();
      return (response.data.result || []).map(normalizeFollowRequest);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch sent requests');
    }
  }
);

export const fetchReceivedRequests = createAsyncThunk(
  'users/fetchReceivedRequests',
  async (_, { rejectWithValue }) => {
    try {
      const response = await followAPI.getReceivedRequests();
      return (response.data.result || []).map(normalizeFollowRequest);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch received requests');
    }
  }
);

const userSlice = createSlice({
  name: 'users',
  initialState: {
    profiles: {}, // { [userId]: ProfileResponse }
    myProfile: null, // Current user's profile
    searchResults: [],
    followers: [], // List of FollowUserResponse
    following: [], // List of FollowUserResponse
    sentRequests: [], // List of FollowRequestResponse
    receivedRequests: [], // List of FollowRequestResponse (pending)
    isLoading: false,
    error: null,
  },
  reducers: {
    clearSearchResults: (state) => {
      state.searchResults = [];
    },
    clearError: (state) => {
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      // Fetch Profile
      .addCase(fetchProfile.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchProfile.fulfilled, (state, action) => {
        state.isLoading = false;
        state.profiles[action.payload.id] = action.payload;
      })
      .addCase(fetchProfile.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Fetch My Profile
      .addCase(fetchMyProfile.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchMyProfile.fulfilled, (state, action) => {
        state.isLoading = false;
        state.myProfile = action.payload;
        state.profiles[action.payload.id] = action.payload;
      })
      .addCase(fetchMyProfile.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Update My Profile
      .addCase(updateMyProfile.fulfilled, (state, action) => {
        state.myProfile = action.payload;
        state.profiles[action.payload.id] = action.payload;
      })
      // Update Avatar
      .addCase(updateAvatar.fulfilled, (state, action) => {
        if (state.myProfile) {
          state.myProfile.profilePicture = action.payload.profilePicture;
        }
        if (state.profiles[action.payload.id]) {
          state.profiles[action.payload.id].profilePicture = action.payload.profilePicture;
        }
      })
      // Update Cover Photo
      .addCase(updateCoverPhoto.fulfilled, (state, action) => {
        if (state.myProfile) {
          state.myProfile.coverPhoto = action.payload.coverPhoto;
        }
        if (state.profiles[action.payload.id]) {
          state.profiles[action.payload.id].coverPhoto = action.payload.coverPhoto;
        }
      })
      // Update Privacy
      .addCase(updatePrivacy.fulfilled, (state, action) => {
        state.myProfile = action.payload;
        state.profiles[action.payload.id] = action.payload;
      })
      // Search Profiles
      .addCase(searchProfiles.pending, (state) => {
        state.isLoading = true;
      })
      .addCase(searchProfiles.fulfilled, (state, action) => {
        state.isLoading = false;
        state.searchResults = action.payload;
      })
      .addCase(searchProfiles.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Fetch Followers
      .addCase(fetchFollowers.fulfilled, (state, action) => {
        state.followers = action.payload;
      })
      // Fetch Following
      .addCase(fetchFollowing.fulfilled, (state, action) => {
        state.following = action.payload;
      })
      // Fetch Sent Requests
      .addCase(fetchSentRequests.fulfilled, (state, action) => {
        state.sentRequests = action.payload;
      })
      // Fetch Received Requests
      .addCase(fetchReceivedRequests.fulfilled, (state, action) => {
        state.receivedRequests = action.payload;
      })
      // Send Follow Request
      .addCase(sendFollowRequest.fulfilled, (state, action) => {
        // Request sent successfully - would need to re-fetch to get updated state
      })
      // Accept Follow Request
      .addCase(acceptFollowRequest.fulfilled, (state, action) => {
        // Remove from received requests
        state.receivedRequests = state.receivedRequests.filter(
          (req) => req.userId !== action.payload.followerUserId
        );
      })
      // Reject Follow Request
      .addCase(rejectFollowRequest.fulfilled, (state, action) => {
        // Remove from received requests
        state.receivedRequests = state.receivedRequests.filter(
          (req) => req.userId !== action.payload.followerUserId
        );
      })
      // Cancel Follow Request
      .addCase(cancelFollowRequest.fulfilled, (state, action) => {
        // Remove from sent requests
        state.sentRequests = state.sentRequests.filter(
          (req) => req.userId !== action.payload.followedUserId
        );
      })
      // Unfollow User
      .addCase(unfollowUser.fulfilled, (state, action) => {
        // Remove from following list
        state.following = state.following.filter(
          (user) => user.userId !== action.payload.followedUserId
        );
      })
      // Remove Follower
      .addCase(removeFollower.fulfilled, (state, action) => {
        state.followers = state.followers.filter(
          (user) => user.userId !== action.payload.followerUserId
        );
      });
  },
});

export const { clearSearchResults, clearError } = userSlice.actions;

export default userSlice.reducer;
