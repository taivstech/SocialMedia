import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import { chatAPI } from '../../api/api';

// Backend DTOs:
// - ConversationResponse: { id, type, name, avatar_url, last_message_text, last_message_at, participants[], unread_count }
// - MessageResponse: { id, conversation_id, sender_id, message_text, attachments, created_at, is_me, ... }

const normalizeAttachments = (att) => {
  if (!att || typeof att !== 'object') return att;

  // We keep original keys (snake_case / old shapes) but ALSO add camelCase aliases
  // so UI can be consistent.
  const type = att.type || att?.Type;
  const out = { ...att, type };

  // Share-post attachments (our app)
  // Backend samples: post_id, author_id, author_username, preview_text
  // Some code paths may send: postId, authorId, authorUsername, previewText
  out.postId = out.postId ?? out.post_id ?? out.postID ?? out.postId;
  out.authorId = out.authorId ?? out.author_id;
  out.authorUsername = out.authorUsername ?? out.author_username;
  out.previewText = out.previewText ?? out.preview_text ?? out.preview;

  // Back-compat: MessageService.sharePostToUser uses POST_LINK with postId/postUrl
  out.postUrl = out.postUrl ?? out.post_url;

  // File attachments (chat)
  out.fileId = out.fileId ?? out.file_id ?? out.id;
  out.fileUrl = out.fileUrl ?? out.file_url ?? out.url;
  out.fileName = out.fileName ?? out.file_name ?? out.name ?? out.originalFileName ?? out.original_file_name;
  out.contentType = out.contentType ?? out.content_type;
  out.sizeBytes = out.sizeBytes ?? out.size_bytes;

  return out;
};

const normalizeMessage = (m) => {
  if (!m) return m;
  return {
    ...m,
    conversationId: m.conversationId ?? m.conversation_id,
    senderId: m.senderId ?? m.sender_id,
    senderUsername: m.senderUsername ?? m.sender_username,
    senderAvatar: m.senderAvatar ?? m.sender_avatar,
    senderName: m.senderName ?? m.sender_name,
    messageText: m.messageText ?? m.message_text,
    createdAt: m.createdAt ?? m.created_at,
    updatedAt: m.updatedAt ?? m.updated_at,
    seenAt: m.seenAt ?? m.seen_at,
    isMe: m.isMe ?? m.is_me,
    attachments: normalizeAttachments(m.attachments),
  };
};

export const fetchConversations = createAsyncThunk(
  'chat/fetchConversations',
  async (_, { rejectWithValue }) => {
    try {
      const response = await chatAPI.getConversations();
      return response.data.result || [];
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch conversations');
    }
  }
);

export const startDirectConversation = createAsyncThunk(
  'chat/startDirectConversation',
  async (otherUserId, { rejectWithValue }) => {
    try {
      const response = await chatAPI.startDirectConversation(otherUserId);
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to start conversation');
    }
  }
);

export const createGroupConversation = createAsyncThunk(
  'chat/createGroupConversation',
  async ({ name, participantIds = [], avatarUrl = null }, { rejectWithValue }) => {
    try {
      const response = await chatAPI.createConversation({
        conversation_type: 'GROUP',
        participant_ids: participantIds,
        name,
        avatar_url: avatarUrl,
      });
      return response.data.result;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to create group');
    }
  }
);

export const fetchMessages = createAsyncThunk(
  'chat/fetchMessages',
  async (conversationId, { rejectWithValue }) => {
    try {
      const response = await chatAPI.getMessages(conversationId);
      const raw = response.data.result || [];
      return { conversationId, messages: raw.map(normalizeMessage) };
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to fetch messages');
    }
  }
);

export const sendMessage = createAsyncThunk(
  'chat/sendMessage',
  async ({ conversationId, messageText, attachments = {} }, { rejectWithValue }) => {
    try {
      const response = await chatAPI.sendMessage({ conversationId, messageText, attachments });
      return normalizeMessage(response.data.result);
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to send message');
    }
  }
);

export const markConversationSeen = createAsyncThunk(
  'chat/markConversationSeen',
  async (conversationId, { rejectWithValue }) => {
    try {
      await chatAPI.markAsSeen(conversationId);
      return conversationId;
    } catch (error) {
      return rejectWithValue(error.response?.data?.message || 'Failed to mark as seen');
    }
  }
);

const chatSlice = createSlice({
  name: 'chat',
  initialState: {
    conversations: [],
    messagesByConversation: {}, // { [conversationId]: MessageResponse[] }
    activeConversationId: null,
    isLoading: false,
    error: null,
  },
  reducers: {
    setActiveConversationId: (state, action) => {
      state.activeConversationId = action.payload;
    },
    upsertConversationFromWs: (state, action) => {
      const conv = action.payload;
      if (!conv?.id) return;
      const idx = state.conversations.findIndex((c) => c.id === conv.id);
      if (idx >= 0) state.conversations[idx] = conv;
      else state.conversations.unshift(conv);
    },
    receiveMessageFromWs: (state, action) => {
      const msg = normalizeMessage(action.payload);
      const conversationId = msg?.conversationId || msg?.conversation_id;
      if (!conversationId) return;
      if (!state.messagesByConversation[conversationId]) state.messagesByConversation[conversationId] = [];
      const exists = state.messagesByConversation[conversationId].some((m) => m.id === msg.id);
      if (!exists) state.messagesByConversation[conversationId].push(msg);
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchConversations.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchConversations.fulfilled, (state, action) => {
        state.isLoading = false;
        state.conversations = action.payload;
      })
      .addCase(fetchConversations.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      .addCase(startDirectConversation.fulfilled, (state, action) => {
        const conv = action.payload;
        const idx = state.conversations.findIndex((c) => c.id === conv.id);
        if (idx >= 0) state.conversations[idx] = conv;
        else state.conversations.unshift(conv);
      })
      .addCase(createGroupConversation.fulfilled, (state, action) => {
        const conv = action.payload;
        const idx = state.conversations.findIndex((c) => c.id === conv.id);
        if (idx >= 0) state.conversations[idx] = conv;
        else state.conversations.unshift(conv);
      })
      .addCase(fetchMessages.pending, (state) => {
        state.isLoading = true;
        state.error = null;
      })
      .addCase(fetchMessages.fulfilled, (state, action) => {
        state.isLoading = false;
        const { conversationId, messages } = action.payload;
        // Backend returns newest-first; UI usually wants oldest-first -> reverse
        state.messagesByConversation[conversationId] = [...messages].reverse();
      })
      .addCase(fetchMessages.rejected, (state, action) => {
        state.isLoading = false;
        state.error = action.payload;
      })
      .addCase(sendMessage.fulfilled, (state, action) => {
        const msg = action.payload;
        const conversationId = msg?.conversationId || msg?.conversation_id;
        if (!conversationId) return;
        if (!state.messagesByConversation[conversationId]) state.messagesByConversation[conversationId] = [];
        
        // Check duplicate before adding (backend will also broadcast via WebSocket)
        const exists = state.messagesByConversation[conversationId].some((m) => m.id === msg.id);
        if (!exists) {
          state.messagesByConversation[conversationId].push(msg);
        }
      })
      .addCase(markConversationSeen.fulfilled, (state, action) => {
        const conversationId = action.payload;
        const conv = state.conversations.find((c) => c.id === conversationId);
        if (conv) conv.unread_count = 0;
      });
  },
});

export const {
  setActiveConversationId,
  upsertConversationFromWs,
  receiveMessageFromWs,
} = chatSlice.actions;

export default chatSlice.reducer;
