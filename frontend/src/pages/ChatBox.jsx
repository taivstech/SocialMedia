import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { useAuth } from '../context/AuthContext';
import {
  fetchMessages,
  markConversationSeen,
  receiveMessageFromWs,
  sendMessage,
} from '../redux/slices/chatSlice';
import websocketService from '../services/websocket';
import OnlineStatus from '../components/ui/OnlineStatus';
import { ArrowLeft, MoreVertical, Paperclip, Send, Smile, MessageSquare, Users } from 'lucide-react';
import moment from 'moment';
import toast from 'react-hot-toast';
import { fileAPI } from '../api/api';

const ChatBox = () => {
  const { conversationId } = useParams();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { user: me } = useAuth();

  const { conversations, messagesByConversation, isLoading } = useSelector((s) => s.chat);
  const messagesEndRef = useRef(null);
  const fileInputRef = useRef(null);

  const [messageText, setMessageText] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isUploadingFile, setIsUploadingFile] = useState(false);
  const [showEmoji, setShowEmoji] = useState(false);
  const [showMenu, setShowMenu] = useState(false);
  const [showMembers, setShowMembers] = useState(false);
  const menuRef = useRef(null);

  const conversation = conversations.find((c) => String(c.id) === String(conversationId));
  const isGroup = conversation?.type === 'GROUP';
  const other = isGroup
    ? null
    : (conversation?.participants || []).find((p) => String(p.user_id) !== String(me?.id));

  const title = isGroup ? (conversation?.name || 'Group') : (other?.username || 'User');
  const avatar = isGroup ? conversation?.avatar_url : other?.avatar;

  const msgs = messagesByConversation[conversationId] || [];
  const members = useMemo(() => {
    const raw = conversation?.participants || [];
    return Array.isArray(raw) ? raw : [];
  }, [conversation?.participants]);

  useEffect(() => {
    const handleClickOutside = (e) => {
      if (!menuRef.current) return;
      if (!menuRef.current.contains(e.target)) setShowMenu(false);
    };
    if (showMenu) document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, [showMenu]);

  useEffect(() => {
    if (!conversationId) return;
    dispatch(fetchMessages(conversationId));
    dispatch(markConversationSeen(conversationId));

    const sub = websocketService.subscribe(
      `/user/queue/messages/${conversationId}`,
      (frame) => {
        try {
          const payload = JSON.parse(frame.body);
          dispatch(receiveMessageFromWs(payload));
        } catch (e) {
          console.error('Failed to parse WS message payload:', e);
        }
      }
    );

    return () => {
      if (sub) sub.unsubscribe();
    };
  }, [conversationId, dispatch]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [msgs.length]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!messageText.trim()) return;
    if (!conversationId) return;

    const temp = messageText.trim();
    setMessageText('');
    setIsSubmitting(true);
    try {
      await dispatch(sendMessage({ conversationId, messageText: temp, attachments: {} })).unwrap();
    } catch (err) {
      console.error('Failed to send message:', err);
      toast.error('Failed to send message');
      setMessageText(temp);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handlePickFile = () => {
    if (isUploadingFile) return;
    fileInputRef.current?.click();
  };

  const handleFileSelected = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!conversationId) return;

    setIsUploadingFile(true);
    try {
      const res = await fileAPI.uploadFile(file);
      const f = res.data?.result;
      if (!f?.id || !f?.url) throw new Error('Upload failed');

      const text = messageText.trim() ? messageText.trim() : 'Sent a file';
      setMessageText('');

      await dispatch(
        sendMessage({
          conversationId,
          messageText: text,
          attachments: {
            type: 'FILE',
            fileId: f.id,
            fileUrl: f.url,
            fileName: f.original_file_name,
            contentType: f.content_type,
            sizeBytes: f.size_bytes,
          },
        })
      ).unwrap();
      toast.success('File sent');
    } catch (err) {
      console.error('File upload/send failed:', err);
      toast.error(err?.response?.data?.message || err?.message || 'Failed to send file');
    } finally {
      setIsUploadingFile(false);
    }
  };

  const EMOJIS = ['😀', '😂', '😍', '🥹', '😎', '🤝', '🙏', '🔥', '👍', '❤️', '🎉', '💬'];

  return (
    <div className='h-full flex flex-col bg-white'>
      {/* Header */}
      <div className='border-b p-4 flex items-center gap-3 bg-white shadow-sm'>
        <button
          onClick={() => navigate('/messages')}
          className='p-2 hover:bg-gray-100 rounded-lg transition lg:hidden'
        >
          <ArrowLeft className='w-5 h-5' />
        </button>

        {avatar ? (
          <img src={avatar} alt={title} className='w-10 h-10 rounded-full object-cover' />
        ) : (
          <div className='w-10 h-10 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold'>
            {title?.charAt(0).toUpperCase()}
          </div>
        )}

        <div className='flex-1'>
          <h2 className='font-semibold text-gray-900 flex items-center gap-2'>
            {title}
            {isGroup && <Users className='w-4 h-4 text-gray-400' />}
          </h2>
          {!isGroup && other?.user_id && <OnlineStatus userId={other.user_id} />}
          {isGroup && (
            <p className="text-xs text-gray-500 mt-0.5">
              {members.length} member{members.length === 1 ? '' : 's'}
            </p>
          )}
        </div>

        <div className="relative" ref={menuRef}>
          <button
            type="button"
            onClick={() => setShowMenu((v) => !v)}
            className='p-2 hover:bg-gray-100 rounded-lg transition'
            aria-label="Conversation menu"
          >
            <MoreVertical className='w-5 h-5 text-gray-600' />
          </button>

          {showMenu && (
            <div className="absolute right-0 top-11 w-52 bg-white border border-gray-200 rounded-xl shadow-lg overflow-hidden z-50">
              {isGroup && (
                <button
                  type="button"
                  onClick={() => {
                    setShowMenu(false);
                    setShowMembers(true);
                  }}
                  className="w-full text-left px-4 py-2.5 text-sm hover:bg-gray-50"
                >
                  View members ({members.length})
                </button>
              )}
              <button
                type="button"
                onClick={() => {
                  setShowMenu(false);
                  toast('Coming soon');
                }}
                className="w-full text-left px-4 py-2.5 text-sm hover:bg-gray-50"
              >
                Conversation settings
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Messages */}
      <div className='flex-1 overflow-y-auto p-6 space-y-4 bg-gray-50'>
        {isLoading && msgs.length === 0 ? (
          <div className='text-center text-gray-500'>Loading...</div>
        ) : msgs.length === 0 ? (
          <div className='flex flex-col items-center justify-center h-full text-gray-500'>
            <MessageSquare className='w-16 h-16 mb-3 text-gray-300' />
            <p className='text-lg font-medium'>No messages yet</p>
            <p className='text-sm text-gray-400 mt-1'>Start the conversation!</p>
          </div>
        ) : (
          <>
            {msgs.map((m) => {
              const isOwn = Boolean(m.isMe ?? m.is_me) || String(m.senderId ?? m.sender_id) === String(me?.id);
              const att = m.attachments || {};
              const postId = att?.postId ?? att?.post_id;
              const authorId = att?.authorId ?? att?.author_id;
              const authorUsername = att?.authorUsername ?? att?.author_username;
              const previewText = att?.previewText ?? att?.preview_text;

              const isSharedPost = att?.type === 'POST' && Boolean(postId);
              const isFile = att?.type === 'FILE' && Boolean(att?.fileUrl || att?.url);
              return (
                <div key={m.id} className={`flex ${isOwn ? 'justify-end' : 'justify-start'}`}>
                  <div
                    className={`max-w-xs sm:max-w-md px-4 py-2 rounded-2xl shadow-sm ${
                      isOwn ? 'bg-indigo-600 text-white rounded-br-sm' : 'bg-white text-gray-800 rounded-bl-sm'
                    }`}
                  >
                    <p className='text-sm whitespace-pre-wrap break-words'>{m.messageText ?? m.message_text}</p>

                    {isSharedPost ? (
                      <div className={`mt-2 p-3 rounded-lg border ${isOwn ? 'border-indigo-400/40 bg-indigo-500/20' : 'border-gray-200 bg-gray-50'}`}>
                        <p className={`text-xs ${isOwn ? 'text-indigo-100' : 'text-gray-500'}`}>Shared a post</p>
                        <p className='text-sm font-semibold mt-1'>
                          @{authorUsername || 'user'}
                        </p>
                        {previewText && (
                          <p className={`text-xs mt-1 ${isOwn ? 'text-indigo-100' : 'text-gray-600'} whitespace-pre-wrap break-words`}>
                            {previewText}
                          </p>
                        )}
                        {postId && (
                          <button
                            type="button"
                            onClick={() => navigate(`/posts/${postId}`)}
                            className={`mt-2 text-xs underline ${isOwn ? 'text-white' : 'text-indigo-600'}`}
                          >
                            View post
                          </button>
                        )}
                        {!postId && authorId && (
                          <button
                            type="button"
                            onClick={() => navigate(`/profile/${authorId}`)}
                            className={`mt-2 text-xs underline ${isOwn ? 'text-white' : 'text-indigo-600'}`}
                          >
                            View profile
                          </button>
                        )}
                      </div>
                    ) : isFile ? (
                      <div className={`mt-2 p-3 rounded-lg border ${isOwn ? 'border-indigo-400/40 bg-indigo-500/20' : 'border-gray-200 bg-gray-50'}`}>
                        <p className={`text-xs ${isOwn ? 'text-indigo-100' : 'text-gray-500'}`}>Attachment</p>
                        {String(att.contentType || '').startsWith('image/') ? (
                          <img src={att.fileUrl || att.url} alt={att.fileName || 'image'} className="mt-2 w-full max-h-56 object-cover rounded-md" />
                        ) : String(att.contentType || '').startsWith('video/') ? (
                          <video controls src={att.fileUrl || att.url} className="mt-2 w-full max-h-56 rounded-md" />
                        ) : null}
                        <a
                          href={att.fileUrl || att.url}
                          target="_blank"
                          rel="noreferrer"
                          className={`mt-2 block text-xs underline ${isOwn ? 'text-white' : 'text-indigo-600'}`}
                        >
                          {att.fileName || 'Open file'}
                        </a>
                      </div>
                    ) : (
                      m.attachments && Object.keys(m.attachments).length > 0 && (
                        <pre className='mt-2 text-xs opacity-80 whitespace-pre-wrap break-words'>
                          {JSON.stringify(m.attachments, null, 2)}
                        </pre>
                      )
                    )}

                    <p className={`text-xs mt-1 ${isOwn ? 'text-indigo-200' : 'text-gray-500'}`}>
                      {(m.createdAt ?? m.created_at) ? moment(m.createdAt ?? m.created_at).format('HH:mm') : ''}
                      {(m.seenAt ?? m.seen_at) && isOwn && <span className='ml-2'>✓✓</span>}
                    </p>
                  </div>
                </div>
              );
            })}
            <div ref={messagesEndRef} />
          </>
        )}
      </div>

      {/* Input */}
      <form onSubmit={handleSend} className='border-t p-4 bg-white flex gap-2 items-center'>
        <input
          ref={fileInputRef}
          type="file"
          accept="image/*,video/*"
          className="hidden"
          onChange={handleFileSelected}
        />
        <button
          type='button'
          onClick={handlePickFile}
          disabled={isUploadingFile}
          className='p-2 hover:bg-gray-100 rounded-lg transition text-gray-600 disabled:opacity-50 disabled:cursor-not-allowed'
          title='Attach file'
        >
          <Paperclip className='w-5 h-5' />
        </button>
        <div className="relative">
          <button
            type='button'
            onClick={() => setShowEmoji((v) => !v)}
            className='p-2 hover:bg-gray-100 rounded-lg transition text-gray-600'
            title='Emoji'
          >
          <Smile className='w-5 h-5' />
          </button>
          {showEmoji && (
            <div className="absolute bottom-12 left-0 bg-white border border-gray-200 shadow-lg rounded-xl p-2 flex flex-wrap gap-1 z-50">
              {EMOJIS.map((em) => (
                <button
                  key={em}
                  type="button"
                  className="w-9 h-9 hover:bg-gray-100 rounded-lg text-lg"
                  onClick={() => {
                    setMessageText((t) => `${t}${em}`);
                    setShowEmoji(false);
                  }}
                >
                  {em}
                </button>
              ))}
            </div>
          )}
        </div>
        <input
          type='text'
          value={messageText}
          onChange={(e) => setMessageText(e.target.value)}
          placeholder='Type a message...'
          className='flex-1 px-4 py-2.5 border border-gray-300 rounded-full focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none text-sm'
          disabled={isSubmitting || isUploadingFile}
        />
        <button
          type='submit'
          disabled={isSubmitting || !messageText.trim()}
          className='p-2.5 bg-indigo-600 text-white rounded-full hover:bg-indigo-700 transition disabled:opacity-50 disabled:cursor-not-allowed'
        >
          <Send className='w-5 h-5' />
        </button>
      </form>

      {/* Members modal */}
      {showMembers && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md bg-white rounded-2xl shadow-xl overflow-hidden">
            <div className="p-4 border-b flex items-center justify-between">
              <div>
                <h3 className="font-semibold text-gray-900">Group members</h3>
                <p className="text-xs text-gray-500 mt-0.5">{members.length} member{members.length === 1 ? '' : 's'}</p>
              </div>
              <button
                type="button"
                onClick={() => setShowMembers(false)}
                className="px-3 py-1.5 text-sm rounded-lg hover:bg-gray-100"
              >
                Close
              </button>
            </div>

            <div className="max-h-[70vh] overflow-y-auto">
              {members.length === 0 ? (
                <div className="p-6 text-sm text-gray-500">No members found.</div>
              ) : (
                <div className="p-2">
                  {members.map((p) => {
                    const userId = p.user_id ?? p.userId;
                    const username = p.username;
                    const name = p.name;
                    const avatarUrl = p.avatar;
                    const isMe = String(userId) === String(me?.id);
                    return (
                      <div key={userId || username} className="flex items-center gap-3 px-3 py-2 rounded-xl hover:bg-gray-50">
                        {avatarUrl ? (
                          <img src={avatarUrl} alt={username || 'avatar'} className="w-10 h-10 rounded-full object-cover" />
                        ) : (
                          <div className="w-10 h-10 rounded-full bg-indigo-500 text-white flex items-center justify-center font-semibold">
                            {(username || name || '?')?.charAt(0).toUpperCase()}
                          </div>
                        )}
                        <div className="min-w-0 flex-1">
                          <div className="flex items-center gap-2">
                            <p className="font-medium text-sm text-gray-900 truncate">{name || username}</p>
                            {isMe && <span className="text-[11px] px-2 py-0.5 rounded-full bg-gray-100 text-gray-600">you</span>}
                          </div>
                          {username && <p className="text-xs text-gray-500 truncate">@{username}</p>}
                        </div>
                        {userId && <OnlineStatus userId={userId} />}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default ChatBox;
