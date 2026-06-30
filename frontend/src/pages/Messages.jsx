import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { fetchConversations } from '../redux/slices/chatSlice';
import { useAuth } from '../context/AuthContext';
import OnlineStatus from '../components/ui/OnlineStatus';
import { Search, MessageSquare, Users, Plus } from 'lucide-react';
import moment from 'moment';
import Loading from '../components/ui/Loading';
import CreateGroupModal from '../components/ui/CreateGroupModal';

const Messages = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { conversations, isLoading } = useSelector((state) => state.chat);
  const { user: me } = useAuth();
  const [searchQuery, setSearchQuery] = React.useState('');
  const [showCreateGroup, setShowCreateGroup] = React.useState(false);

  useEffect(() => {
    dispatch(fetchConversations());
  }, [dispatch]);

  const filteredConversations = conversations.filter((conv) => {
    const title = conv.type === 'GROUP'
      ? (conv.name || 'Group')
      : (conv.participants || []).find((p) => String(p.user_id) !== String(me?.id))?.username;
    return (title || '').toLowerCase().includes(searchQuery.toLowerCase());
  });

  if (isLoading && conversations.length === 0) {
    return <Loading />;
  }

  return (
    <div className='h-full flex flex-col bg-gray-50'>
      {/* Header */}
      <div className='bg-white border-b p-6'>
        <div className='flex items-center justify-between gap-3 mb-4'>
          <h1 className='text-2xl font-bold text-gray-900'>Messages</h1>
          <button
            onClick={() => setShowCreateGroup(true)}
            className='inline-flex items-center gap-2 px-3 py-2 rounded-lg bg-indigo-600 text-white hover:bg-indigo-700 transition text-sm font-medium'
          >
            <Plus className='w-4 h-4' />
            New group
          </button>
        </div>
        
        {/* Search Bar */}
        <div className='relative'>
          <Search className='absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 w-5 h-5' />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder='Search conversations...'
            className='w-full pl-10 pr-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent outline-none'
          />
        </div>
      </div>

      {/* Conversations List */}
      <div className='flex-1 overflow-y-auto p-4 space-y-2'>
        {filteredConversations.length === 0 ? (
          <div className='flex flex-col items-center justify-center h-full text-gray-500'>
            <MessageSquare className='w-16 h-16 mb-3 text-gray-300' />
            <p className='text-lg font-medium'>No conversations yet</p>
            <p className='text-sm text-gray-400 mt-1'>
              Start chatting with your connections
            </p>
          </div>
        ) : (
          filteredConversations.map((conv) => {
            const isGroup = conv.type === 'GROUP';
            const other = isGroup
              ? null
              : (conv.participants || []).find((p) => String(p.user_id) !== String(me?.id));
            const title = isGroup ? (conv.name || 'Group') : (other?.username || 'User');
            const avatar = isGroup ? conv.avatar_url : other?.avatar;
            const lastAt = conv.last_message_at;
            const unread = conv.unread_count || 0;

            return (
            <div
              key={conv.id}
              onClick={() => navigate(`/messages/${conv.id}`)}
              className='bg-white p-4 rounded-lg shadow-sm hover:shadow-md transition cursor-pointer border border-gray-100 hover:border-indigo-200'
            >
              <div className='flex items-center gap-3'>
                {/* Avatar */}
                {avatar ? (
                  <div className='relative'>
                    <img
                      src={avatar}
                      alt={title}
                      className='w-12 h-12 rounded-full object-cover'
                    />
                  </div>
                ) : (
                  <div className='w-12 h-12 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold text-lg'>
                    {title?.charAt(0).toUpperCase()}
                  </div>
                )}

                {/* Conversation Info */}
                <div className='flex-1 min-w-0'>
                  <div className='flex justify-between items-start mb-1'>
                    <div className='flex items-center gap-2'>
                      <p className='font-medium text-gray-900 truncate'>{title}</p>
                      {isGroup ? (
                        <span className='text-xs text-gray-500 flex items-center gap-1'>
                          <Users className='w-3 h-3' />
                          Group
                        </span>
                      ) : (
                        <OnlineStatus userId={other?.user_id} />
                      )}
                    </div>
                    <p className='text-xs text-gray-500 flex-shrink-0'>
                      {lastAt ? moment(lastAt).fromNow() : ''}
                    </p>
                  </div>
                  
                  <p className='text-sm text-gray-600 truncate'>
                    {conv.last_message_text || 'No messages yet'}
                  </p>
                </div>

                {/* Unread Badge */}
                {unread > 0 && (
                  <div className='bg-indigo-600 text-white text-xs rounded-full min-w-[24px] h-6 flex items-center justify-center px-2 font-semibold'>
                    {unread > 99 ? '99+' : unread}
                  </div>
                )}
              </div>
            </div>
          )})
        )}
      </div>

      {showCreateGroup && (
        <CreateGroupModal
          onClose={() => setShowCreateGroup(false)}
          onCreated={(conv) => navigate(`/messages/${conv.id}`)}
        />
      )}
    </div>
  );
};

export default Messages;
