import React, { useEffect } from "react";
import { useDispatch, useSelector } from "react-redux";
import { fetchConversations } from "../../redux/slices/chatSlice";
import { useAuth } from "../../context/AuthContext";
import { Link } from "react-router-dom";
import moment from "moment";

const RecentMessages = () => {
  const dispatch = useDispatch();
  const { user: me } = useAuth();
  const { conversations } = useSelector((state) => state.chat);

  useEffect(() => {
    // Fetch conversations if not already loaded
    if (conversations.length === 0) {
      dispatch(fetchConversations());
    }
  }, [dispatch, conversations.length]);

  // Show only first 5 recent conversations
  const recentConversations = conversations.slice(0, 5);

  return (
    <div className="bg-white max-w-xs mt-4 p-4 min-h-20 rounded-md shadow text-xs text-slate-800">
      <div className="flex justify-between items-center mb-4">
        <h3 className="font-semibold text-slate-800">Recent Messages</h3>
        <Link to="/messages" className="text-indigo-600 hover:text-indigo-700">
          See all
        </Link>
      </div>

      <div className="space-y-1">
        {recentConversations.length === 0 ? (
          <p className="text-center text-gray-400 py-4">No messages yet</p>
        ) : (
          recentConversations.map((conv) => {
            const isGroup = conv.type === 'GROUP';
            const other = isGroup
              ? null
              : (conv.participants || []).find((p) => String(p.user_id) !== String(me?.id));
            const title = isGroup ? (conv.name || 'Group') : (other?.username || 'User');
            const avatar = isGroup ? conv.avatar_url : other?.avatar;

            return (
            <Link
              to={`/messages/${conv.id}`}
              key={conv.id}
              className="flex items-start gap-2 py-2 px-2 rounded hover:bg-slate-100 transition"
            >
              {avatar ? (
                <img
                  src={avatar}
                  alt={title}
                  className="w-8 h-8 rounded-full object-cover flex-shrink-0"
                />
              ) : (
                <div className="w-8 h-8 rounded-full bg-indigo-500 flex items-center justify-center text-white text-xs font-semibold flex-shrink-0">
                  {title?.charAt(0).toUpperCase()}
                </div>
              )}
              <div className="flex-1 min-w-0">
                <div className="flex justify-between items-start">
                  <p className="font-medium truncate">{title}</p>
                  <p className="text-[10px] text-slate-400 flex-shrink-0 ml-1">
                    {conv.last_message_at ? moment(conv.last_message_at).fromNow() : ''}
                  </p>
                </div>
                <div className="flex justify-between items-center gap-2">
                  <p className="text-gray-500 truncate flex-1">
                    {conv.last_message_text || 'No messages'}
                  </p>
                  {(conv.unread_count || 0) > 0 && (
                    <div className="bg-indigo-500 text-white min-w-[16px] h-4 flex items-center justify-center 
                      rounded-full text-[10px] px-1 flex-shrink-0">
                      {(conv.unread_count || 0) > 9 ? '9+' : (conv.unread_count || 0)}
                    </div>
                  )}
                </div>
              </div>
            </Link>
          )})
        )}
      </div>
    </div>
  );
};

export default RecentMessages;
