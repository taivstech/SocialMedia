import axiosInstance from './axios';

export const authAPI = {
  login: (credentials) => axiosInstance.post('/auth/token', credentials),
  
  register: (userData) => axiosInstance.post('/users/registration', userData),

  getOutboundOAuthState: () => axiosInstance.get('/auth/outbound/state'),
  
  exchangeGoogleCode: ({ code, redirectUri, codeVerifier, state, stateSignature }) =>
    axiosInstance.post('/auth/outbound/authentication', {
      code,
      redirect_uri: redirectUri,
      code_verifier: codeVerifier,
      state,
      state_signature: stateSignature,
    }),
  
  refreshToken: (oldAccessToken) => 
    axiosInstance.post('/auth/refresh', { accessToken: oldAccessToken }),
  
  logout: (accessToken) => 
    axiosInstance.post('/auth/logout', null, {
      headers: { Authorization: `Bearer ${accessToken}` }
    }),

  getCurrentUser: () => axiosInstance.get('/users/my-info'),
  
  verifyEmail: (token) => axiosInstance.get(`/auth/verify-email?token=${token}`),
  
  resendVerification: (email) => 
    axiosInstance.post('/auth/resend-verification', { email }),
  
  forgotPassword: (email) => 
    axiosInstance.post('/auth/forgot-password', { email }),
  
  resetPassword: (token, newPassword) => 
    axiosInstance.post('/auth/reset-password', { token, newPassword }),
};

export const userAPI = {
  getCurrentUser: () => axiosInstance.get('/users/my-info'),
  getUser: (userId) => axiosInstance.get(`/users/${userId}`),
};

export const profileAPI = {
  getProfile: (userId) => axiosInstance.get(`/profiles/${userId}`),

  getProfileByUsername: (username) => axiosInstance.get(`/profiles/username/${username}`),
  searchProfiles: (keyword) => 
    axiosInstance.get(`/profiles/search?keyword=${encodeURIComponent(keyword)}`),

  getMyProfile: () => axiosInstance.get('/profiles/me'),

  updateMyProfile: (data) => {
    const payload = {
      bio: data?.bio ?? data?.Bio,
      full_name: data?.fullName ?? data?.full_name,
      dob: data?.dob,
      profile_picture: data?.profilePicture ?? data?.profile_picture,
      profile_picture_file_id: data?.profilePictureFileId ?? data?.profile_picture_file_id,
      cover_photo: data?.coverPhoto ?? data?.cover_photo,
      cover_photo_file_id: data?.coverPhotoFileId ?? data?.cover_photo_file_id,
    };
    Object.keys(payload).forEach((k) => payload[k] === undefined && delete payload[k]);
    return axiosInstance.put('/profiles/me', payload);
  },

  updateOnlineVisibility: (showOnline) =>
    axiosInstance.put('/profiles/me/online-visibility', { show_online: Boolean(showOnline) }),

  updateAvatar: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return axiosInstance.put('/profiles/me/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },

  updateCoverPhoto: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return axiosInstance.put('/profiles/me/cover-photo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },

  updatePrivacy: (isPrivate) =>
    axiosInstance.put('/profiles/me/privacy', { is_private: Boolean(isPrivate) }),
};

export const followAPI = {
  sendFollowRequest: (userId) => 
    axiosInstance.post('/follows/requests', { followed_user_id: userId }),

  acceptFollowRequest: (followerUserId) => 
    axiosInstance.post(`/follows/requests/${followerUserId}/accept`),

  rejectFollowRequest: (followerUserId) => 
    axiosInstance.post(`/follows/requests/${followerUserId}/reject`),

  cancelFollowRequest: (followedUserId) => 
    axiosInstance.delete(`/follows/requests/${followedUserId}`),

  unfollow: (followedUserId) => 
    axiosInstance.delete(`/follows/${followedUserId}`),

  getFollowing: () => axiosInstance.get('/follows/following'),

  getFollowers: () => axiosInstance.get('/follows/followers'),

  removeFollower: (followerUserId) => axiosInstance.delete(`/follows/followers/${followerUserId}`),

  getSentRequests: () => axiosInstance.get('/follows/requests/sent'),

  getReceivedRequests: () => axiosInstance.get('/follows/requests/received'),
};


export const postAPI = {

  getFeed: (page = 0, size = 10) =>
    axiosInstance.get(`/newsfeed?page=${page}&size=${size}`),
  
  getPost: (postId) => axiosInstance.get(`/posts/${postId}`),
  
  createPost: (postData) => axiosInstance.post('/posts', postData),
  
  updatePost: (postId, updateData) => 
    axiosInstance.put(`/posts/${postId}`, updateData),
  
  deletePost: (postId) => axiosInstance.delete(`/posts/${postId}`),

  likePost: (postId) => axiosInstance.post(`/posts/${postId}/likes`),
  unlikePost: (postId) => axiosInstance.delete(`/posts/${postId}/likes`),

  addComment: (postId, content, parentCommentId = null) =>
    axiosInstance.post(`/comments`, {
      postId,
      content,
      ...(parentCommentId ? { parent_comment_id: parentCommentId } : {}),
    }),

  getComments: (postId, page = 0, size = 20) =>
    axiosInstance.get(`/comments/posts/${postId}?page=${page}&size=${size}`),

  getReplies: (commentId, page = 0, size = 10) =>
    axiosInstance.get(`/comments/${commentId}/replies?page=${page}&size=${size}`),

  likeComment: (commentId) => axiosInstance.post(`/comments/${commentId}/likes`),
  unlikeComment: (commentId) => axiosInstance.delete(`/comments/${commentId}/likes`),

  getUserPosts: (userId, page = 1, size = 10) =>
    axiosInstance.get(`/posts/users/${userId}?page=${page}&size=${size}`),
};

export const commentAPI = {
  getComment: (commentId) => axiosInstance.get(`/comments/${commentId}`),
  getReplies: (commentId, page = 0, size = 10) =>
    axiosInstance.get(`/comments/${commentId}/replies?page=${page}&size=${size}`),
};

// Story API
export const storyAPI = {
  getAllStories: () => axiosInstance.get('/stories'),
  
  getStoryById: (storyId) => axiosInstance.get(`/stories/${storyId}`),

  createStory: ({ fileId, visibility }) =>
    axiosInstance.post('/stories', { file_id: fileId, visibility }),

  createTextStory: ({ text, background, visibility }) =>
    axiosInstance.post('/stories/text', { text, background, visibility }),
  
  getUserStories: (userId) => axiosInstance.get(`/stories/user/${userId}`),
};

// Notification API
export const notificationAPI = {
  getNotifications: () => axiosInstance.get('/notifications'),
  
  markAsRead: (notificationId) => 
    axiosInstance.put(`/notifications/${notificationId}/read`),
  
  markAllAsRead: () => axiosInstance.put('/notifications/read-all'),
  
  deleteNotification: (notificationId) => 
    axiosInstance.delete(`/notifications/${notificationId}`),
};

// Chat API
export const chatAPI = {
  // Backend: GET /api/conversations
  getConversations: () => axiosInstance.get('/conversations'),

  // Backend: POST /api/conversations (DIRECT or GROUP)
  createConversation: (payload) => axiosInstance.post('/conversations', payload),

  // Convenience: start a DIRECT conversation with a userId
  startDirectConversation: (otherUserId) =>
    axiosInstance.post('/conversations', {
      conversation_type: 'DIRECT',
      participant_ids: [otherUserId],
    }),

  // Backend: GET /api/messages?conversationId={uuid}
  getMessages: (conversationId) =>
    axiosInstance.get(`/messages?conversationId=${conversationId}`),

  // Backend: POST /api/messages { conversation_id, message_text, attachments }
  sendMessage: ({ conversationId, messageText, attachments }) =>
    axiosInstance.post('/messages', { conversation_id: conversationId, message_text: messageText, attachments }),

  // Backend: POST /api/messages/{conversationId}/seen
  markAsSeen: (conversationId) => axiosInstance.post(`/messages/${conversationId}/seen`),
};

// File API
export const fileAPI = {
  uploadFile: (file, onUploadProgress) => {
    const formData = new FormData();
    formData.append('file', file);
    
    return axiosInstance.post('/files/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
      onUploadProgress,
    });
  },
  
  getFile: (fileId) => axiosInstance.get(`/files/${fileId}`),
  
  deleteFile: (fileId) => axiosInstance.delete(`/files/${fileId}`),
};

// Presence API
export const presenceAPI = {
  // Presence is handled via WebSocket (/topic/online-users). No REST endpoints in backend.
  // Keep as stubs to avoid breaking imports.
  getOnlineUsers: () => Promise.resolve({ data: { result: [] } }),
  getUserPresence: (userId) => {
    void userId;
    return Promise.resolve({ data: { result: null } });
  },
  setVisibility: (visible) => {
    void visible;
    return Promise.resolve({ data: { result: null } });
  },
};

export default {
  authAPI,
  userAPI,
  postAPI,
  storyAPI,
  notificationAPI,
  chatAPI,
  fileAPI,
  presenceAPI,
};
