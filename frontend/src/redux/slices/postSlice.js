import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { postAPI } from '../../api/api';

const normalizeComment = (c) => {
  if (!c) return c;
  return {
    id: c.id,
    postId: c.postId ?? c.post_id,
    parentCommentId: c.parentCommentId ?? c.parent_comment_id,
    userId: c.userId ?? c.user_id,
    username: c.username,
    userAvatar: c.userAvatar ?? c.user_avatar,
    userName: c.userName ?? c.user_name,
    content: c.content,
    replyCount: c.replyCount ?? c.reply_count ?? 0,
    likesCount: c.likesCount ?? c.likes_count ?? 0,
    isEdited: c.isEdited ?? c.is_edited ?? false,
    createdAt: c.createdAt ?? c.created_at,
    updatedAt: c.updatedAt ?? c.updated_at ?? c.update_at,
    timeAgo: c.timeAgo ?? c.time_ago,
    isOwner: c.isOwner ?? c.is_owner ?? false,
    isLiked: c.isLiked ?? c.is_liked ?? false,
  };
};

// Async thunks
export const fetchFeed = createAsyncThunk(
  'posts/fetchFeed',
  async ({ page = 0, size = 10 }, { rejectWithValue }) => {
    try {
      // Backend expects 0-based page index for /newsfeed
      const response = await postAPI.getFeed(page, size);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch feed');
    }
  }
);

export const fetchPostById = createAsyncThunk(
  'posts/fetchPostById',
  async (postId, { rejectWithValue }) => {
    try {
      const response = await postAPI.getPost(postId);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch post');
    }
  }
);

export const createPost = createAsyncThunk(
  'posts/create',
  async (postData, { rejectWithValue }) => {
    try {
      const response = await postAPI.createPost(postData);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to create post');
    }
  }
);

export const updatePost = createAsyncThunk(
  'posts/update',
  async ({ postId, updateData }, { rejectWithValue }) => {
    try {
      const response = await postAPI.updatePost(postId, updateData);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to update post');
    }
  }
);

export const deletePost = createAsyncThunk(
  'posts/delete',
  async (postId, { rejectWithValue }) => {
    try {
      await postAPI.deletePost(postId);
      return postId;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to delete post');
    }
  }
);

export const likePost = createAsyncThunk(
  'posts/like',
  async (postId, { getState, rejectWithValue }) => {
    try {
      const state = getState();
      const post = state.posts.byId?.[postId] ?? state.posts.items.find((p) => p.id === postId);
      const isLiked = Boolean(post?.is_liked ?? post?.isLiked);

      if (isLiked) {
        await postAPI.unlikePost(postId);
        return { postId, isLiked: false };
      }

      await postAPI.likePost(postId);
      return { postId, isLiked: true };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to like post');
    }
  }
);

export const addComment = createAsyncThunk(
  'posts/addComment',
  async ({ postId, content, parentCommentId = null }, { rejectWithValue }) => {
    try {
      const response = await postAPI.addComment(postId, content, parentCommentId);
      return { postId, parentCommentId, comment: normalizeComment(response.data.result) };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to add comment');
    }
  }
);

export const fetchReplies = createAsyncThunk(
  'posts/fetchReplies',
  async ({ commentId, page = 0, size = 10 }, { rejectWithValue }) => {
    try {
      const response = await postAPI.getReplies(commentId, page, size);
      const payload = response.data.result || {};
      return {
        commentId,
        page: payload.current_page ?? payload.currentPage ?? page,
        totalPages: payload.total_pages ?? payload.totalPages ?? 0,
        items: (payload.data || []).map(normalizeComment),
      };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch replies');
    }
  }
);

export const toggleCommentLike = createAsyncThunk(
  'posts/toggleCommentLike',
  async ({ commentId, postId }, { getState, rejectWithValue }) => {
    try {
      const state = getState();
      const postKey = postId;

      const top = postKey ? state.posts.commentsByPost?.[postKey]?.items?.find((c) => c.id === commentId) : null;
      // reply could be in any loaded replies bucket; check common one when postId provided (parent commentId unknown)
      let reply = null;
      if (!top) {
        const buckets = state.posts.repliesByComment || {};
        for (const k of Object.keys(buckets)) {
          const found = buckets[k]?.items?.find((c) => c.id === commentId);
          if (found) {
            reply = found;
            break;
          }
        }
      }

      const c = top || reply;
      const isLiked = Boolean(c?.isLiked);

      if (isLiked) {
        await postAPI.unlikeComment(commentId);
        return { commentId, postId, isLiked: false };
      }

      await postAPI.likeComment(commentId);
      return { commentId, postId, isLiked: true };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to toggle comment like');
    }
  }
);

export const fetchComments = createAsyncThunk(
  'posts/fetchComments',
  async ({ postId, page = 0, size = 20 }, { rejectWithValue }) => {
    try {
      const response = await postAPI.getComments(postId, page, size);
      const payload = response.data.result || {};
      return {
        postId,
        page: payload.current_page ?? payload.currentPage ?? page,
        totalPages: payload.total_pages ?? payload.totalPages ?? 0,
        items: (payload.data || []).map(normalizeComment),
      };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch comments');
    }
  }
);

const postSlice = createSlice({
  name: 'posts',
  initialState: {
    items: [],
    byId: {}, // { [postId]: PostResponse }
    currentPage: 0,
    totalPages: 0,
    isLoading: false,
    error: null,
    commentsByPost: {}, // { [postId]: { items: CommentResponse[], isLoading, error } }
    repliesByComment: {}, // { [commentId]: { items: CommentResponse[], isLoading, error } }
  },
  reducers: {
    clearPosts: (state) => {
      state.items = [];
      state.currentPage = 0;
      state.totalPages = 0;
    },
    addPostOptimistic: (state, action) => {
      state.items.unshift(action.payload);
    },
  },
  extraReducers: (builder) => {
    builder
      // Fetch Feed
      .addCase(fetchFeed.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchFeed.fulfilled, (state, action) => {
        state.isLoading = false;
        // Backend PageResponse JSON uses snake_case:
        // { current_page, page_size, total_pages, total_elements, data }
        const payload = action.payload || {};
        const data = payload.data || [];
        const currentPage = payload.current_page ?? payload.currentPage ?? 0;
        const totalPages = payload.total_pages ?? payload.totalPages ?? 0;

        if (currentPage === 0) {
          state.items = data;
        } else {
          state.items = [...state.items, ...data];
        }
        // Keep a byId cache for post detail / chat deep links
        for (const p of data) {
          if (p?.id) state.byId[p.id] = p;
        }
        state.currentPage = currentPage;
        state.totalPages = totalPages;
      })
      .addCase(fetchFeed.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      // Create Post
      .addCase(createPost.fulfilled, (state, action) => {
        state.items.unshift(action.payload);
        if (action.payload?.id) state.byId[action.payload.id] = action.payload;
      })
      // Update Post
      .addCase(updatePost.fulfilled, (state, action) => {
        const index = state.items.findIndex((p) => p.id === action.payload.id);
        if (index !== -1) {
          state.items[index] = action.payload;
        }
        if (action.payload?.id) state.byId[action.payload.id] = action.payload;
      })
      // Delete Post
      .addCase(deletePost.fulfilled, (state, action) => {
        state.items = state.items.filter((p) => p.id !== action.payload);
        delete state.byId[action.payload];
      })
      // Fetch Post By Id
      .addCase(fetchPostById.fulfilled, (state, action) => {
        if (action.payload?.id) state.byId[action.payload.id] = action.payload;
      })
      // Like Post
      .addCase(likePost.fulfilled, (state, action) => {
        const applyLikeUpdate = (post) => {
          if (!post) return;
          // Backend returns PostResponse with likes_count + is_liked, but Like API returns Void.
          // So we optimistically update here.
          const currentlyLiked = Boolean(post.is_liked ?? post.isLiked);
          const nextLiked = action.payload.isLiked;
          const delta = (currentlyLiked === nextLiked) ? 0 : (nextLiked ? 1 : -1);

          if (typeof post.likes_count === 'number') post.likes_count = post.likes_count + delta;
          if (typeof post.likesCount === 'number') post.likesCount = post.likesCount + delta;

          if ('is_liked' in post) post.is_liked = nextLiked;
          else post.isLiked = nextLiked;
        };

        applyLikeUpdate(state.items.find((p) => p.id === action.payload.postId));
        applyLikeUpdate(state.byId[action.payload.postId]);
      })
      // Add Comment
      .addCase(addComment.fulfilled, (state, action) => {
        const { postId, comment, parentCommentId } = action.payload;

        // Only increment post-level comment count for top-level comments
        if (!parentCommentId) {
          const bumpPostCount = (post) => {
            if (!post) return;
            if (typeof post.comments_count === 'number') post.comments_count += 1;
            else post.commentsCount = (post.commentsCount || 0) + 1;
          };
          bumpPostCount(state.items.find((p) => p.id === postId));
          bumpPostCount(state.byId[postId]);
        } else {
          // bump replyCount on the parent comment (if we have it in cache)
          if (state.commentsByPost[postId]?.items?.length) {
            const parent = state.commentsByPost[postId].items.find((c) => c.id === parentCommentId);
            if (parent) parent.replyCount = (parent.replyCount || 0) + 1;
          }
          if (!state.repliesByComment[parentCommentId]) {
            state.repliesByComment[parentCommentId] = { items: [], isLoading: false, error: null };
          }
          state.repliesByComment[parentCommentId].items = [...(state.repliesByComment[parentCommentId].items || []), comment];
        }

        if (!state.commentsByPost[postId]) state.commentsByPost[postId] = { items: [], isLoading: false, error: null };
        if (!parentCommentId) {
          // Push newest on top if user already opened comments
          state.commentsByPost[postId].items = [comment, ...(state.commentsByPost[postId].items || [])];
        }
      });

    builder
      .addCase(fetchComments.pending, (state, action) => {
        const postId = action.meta.arg?.postId;
        if (!postId) return;
        if (!state.commentsByPost[postId]) state.commentsByPost[postId] = { items: [], isLoading: false, error: null };
        state.commentsByPost[postId].isLoading = true;
        state.commentsByPost[postId].error = null;
      })
      .addCase(fetchComments.fulfilled, (state, action) => {
        const { postId, items } = action.payload;
        if (!state.commentsByPost[postId]) state.commentsByPost[postId] = { items: [], isLoading: false, error: null };
        state.commentsByPost[postId].isLoading = false;
        state.commentsByPost[postId].items = items;
      })
      .addCase(fetchComments.rejected, (state, action) => {
        const postId = action.meta.arg?.postId;
        if (!postId) return;
        if (!state.commentsByPost[postId]) state.commentsByPost[postId] = { items: [], isLoading: false, error: null };
        state.commentsByPost[postId].isLoading = false;
        state.commentsByPost[postId].error = action.payload;
      });

    builder
      .addCase(fetchReplies.pending, (state, action) => {
        const commentId = action.meta.arg?.commentId;
        if (!commentId) return;
        if (!state.repliesByComment[commentId]) state.repliesByComment[commentId] = { items: [], isLoading: false, error: null };
        state.repliesByComment[commentId].isLoading = true;
        state.repliesByComment[commentId].error = null;
      })
      .addCase(fetchReplies.fulfilled, (state, action) => {
        const { commentId, items } = action.payload;
        if (!state.repliesByComment[commentId]) state.repliesByComment[commentId] = { items: [], isLoading: false, error: null };
        state.repliesByComment[commentId].isLoading = false;
        state.repliesByComment[commentId].items = items;
      })
      .addCase(fetchReplies.rejected, (state, action) => {
        const commentId = action.meta.arg?.commentId;
        if (!commentId) return;
        if (!state.repliesByComment[commentId]) state.repliesByComment[commentId] = { items: [], isLoading: false, error: null };
        state.repliesByComment[commentId].isLoading = false;
        state.repliesByComment[commentId].error = action.payload;
      });

    builder
      .addCase(toggleCommentLike.fulfilled, (state, action) => {
        const { commentId, postId, isLiked } = action.payload;
        const delta = isLiked ? 1 : -1;

        // update top-level comment if present
        if (postId && state.commentsByPost?.[postId]?.items?.length) {
          const c = state.commentsByPost[postId].items.find((x) => x.id === commentId);
          if (c) {
            c.isLiked = isLiked;
            c.likesCount = Math.max(0, (c.likesCount || 0) + delta);
            return;
          }
        }

        // update reply comment in any loaded replies bucket
        for (const k of Object.keys(state.repliesByComment || {})) {
          const bucket = state.repliesByComment[k];
          const c = bucket?.items?.find((x) => x.id === commentId);
          if (c) {
            c.isLiked = isLiked;
            c.likesCount = Math.max(0, (c.likesCount || 0) + delta);
            return;
          }
        }
      });
  },
});

export const { clearPosts, addPostOptimistic } = postSlice.actions;

export default postSlice.reducer;
