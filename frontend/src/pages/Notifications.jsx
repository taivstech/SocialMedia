import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchNotifications, markAsRead, markAllAsRead } from '../redux/slices/notificationSlice';
import { Bell, Check, CheckCheck } from 'lucide-react';
import moment from 'moment';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import Loading from '../components/ui/Loading';
import { commentAPI } from '../api/api';

const Notifications = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { items, unreadCount, isLoading, error } = useSelector((state) => state.notifications);

  useEffect(() => {
    dispatch(fetchNotifications());
  }, [dispatch]);

  const handleMarkAsRead = async (notificationId) => {
    try {
      await dispatch(markAsRead(notificationId)).unwrap();
    } catch (error) {
      toast.error(error || 'Failed to mark as read');
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await dispatch(markAllAsRead()).unwrap();
      toast.success('All notifications marked as read');
    } catch (error) {
      toast.error(error || 'Failed to mark all as read');
    }
  };

  const handleNotificationClick = (notification) => {
    // Mark as read if unread
    if (!notification.isRead) {
      handleMarkAsRead(notification.id);
    }

    // Deep-link based on backend fields: type + referenceType + referenceId
    const type = notification.type;
    const refType = notification.referenceType;
    const refId = notification.referenceId;

    // Follow-related: user asked to link to Connections (requests/followers)
    if (type === 'FOLLOW_REQUEST' || type === 'FOLLOW_REQUEST_ACCEPTED' || type === 'FOLLOW') {
      navigate('/connections');
      return;
    }

    // New message: open Messages (could be improved if referenceType/Id carries conversationId)
    if (type === 'NEW_MESSAGE' || type === 'MESSAGE') {
      navigate('/messages');
      return;
    }

    // Post-related notifications
    if (refType === 'POST' && refId) {
      navigate(`/posts/${refId}`);
      return;
    }

    // Reply notifications point to COMMENT; resolve comment -> post and open post
    if (refType === 'COMMENT' && refId) {
      (async () => {
        try {
          const res = await commentAPI.getComment(refId);
          const c = res.data?.result;
          if (c?.postId) navigate(`/posts/${c.postId}`);
          else navigate('/notifications');
        } catch {
          navigate('/notifications');
        }
      })();
      return;
    }

    // Fallback
    navigate('/notifications');
  };

  const getCtaLabel = (n) => {
    if (n.type === 'FOLLOW_REQUEST') return 'View requests';
    if (n.type === 'FOLLOW' || n.type === 'FOLLOW_REQUEST_ACCEPTED') return 'View connections';
    if (n.type === 'NEW_MESSAGE' || n.type === 'MESSAGE') return 'Open messages';
    if (n.referenceType === 'POST') return 'View post';
    if (n.referenceType === 'COMMENT') return 'View post';
    return 'Open';
  };

  if (isLoading) {
    return <Loading height="80vh" />;
  }

  if (error) {
    return (
      <div className="min-h-full bg-slate-50 flex items-center justify-center">
        <div className="text-center text-red-500 p-4">
          <p>{error}</p>
          <button
            onClick={() => dispatch(fetchNotifications())}
            className="mt-4 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700"
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className='bg-gradient-to-b from-slate-50 to-white min-h-full'>
      <div className='max-w-4xl mx-auto p-6'>
        {/* Header */}
        <div className='mb-8 flex justify-between items-center'>
          <div>
            <h1 className='text-3xl font-bold text-slate-900 mb-2'>Notifications</h1>
            <p className='text-slate-600'>
              {unreadCount > 0 ? `You have ${unreadCount} unread notification${unreadCount > 1 ? 's' : ''}` : 'All caught up!'}
            </p>
          </div>
          {unreadCount > 0 && (
            <button
              onClick={handleMarkAllAsRead}
              className='flex items-center gap-2 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition'
            >
              <CheckCheck className='w-4 h-4' />
              Mark all read
            </button>
          )}
        </div>

        {/* Notifications List */}
        <div className='bg-white rounded-xl shadow-md border border-gray-200 overflow-hidden'>
          {items.length === 0 ? (
            <div className='p-12 text-center text-gray-500'>
              <Bell className='w-16 h-16 mx-auto mb-4 text-gray-300' />
              <p className='text-lg font-medium'>No notifications yet</p>
              <p className='text-sm text-gray-400 mt-2'>
                We'll notify you when something happens
              </p>
            </div>
          ) : (
            <div className='divide-y divide-gray-200'>
              {items.map((notification) => (
                <div
                  key={notification.id}
                  onClick={() => handleNotificationClick(notification)}
                  className={`p-5 hover:bg-gray-50 cursor-pointer transition ${
                    !notification.isRead ? 'bg-indigo-50 border-l-4 border-l-indigo-600' : ''
                  }`}
                >
                  <div className='flex items-start gap-4'>
                    {/* Icon based on type */}
                    <div className={`w-12 h-12 rounded-full flex items-center justify-center flex-shrink-0 ${
                      notification.type === 'NEW_LIKE' ? 'bg-red-100 text-red-600' :
                      notification.type === 'NEW_COMMENT' || notification.type === 'NEW_REPLY' ? 'bg-blue-100 text-blue-600' :
                      notification.type === 'FOLLOW' || notification.type === 'FOLLOW_REQUEST' || notification.type === 'FOLLOW_REQUEST_ACCEPTED' ? 'bg-green-100 text-green-600' :
                      notification.type === 'NEW_MESSAGE' ? 'bg-purple-100 text-purple-700' :
                      'bg-gray-100 text-gray-600'
                    }`}>
                      {notification.type === 'NEW_LIKE' ? '❤️' :
                       notification.type === 'NEW_COMMENT' || notification.type === 'NEW_REPLY' ? '💬' :
                       notification.type === 'FOLLOW' || notification.type === 'FOLLOW_REQUEST' || notification.type === 'FOLLOW_REQUEST_ACCEPTED' ? '👤' :
                       notification.type === 'NEW_MESSAGE' ? '✉️' :
                       '🔔'}
                    </div>

                    {/* Content */}
                    <div className='flex-1 min-w-0'>
                      <p className={`text-sm ${!notification.isRead ? 'font-semibold text-gray-900' : 'text-gray-700'}`}>
                        {notification.title ? (
                          <>
                            <span className="font-semibold">{notification.title}</span>
                            {notification.message ? <span className="font-normal"> — {notification.message}</span> : null}
                          </>
                        ) : (
                          notification.message
                        )}
                      </p>
                      <div className='flex items-center gap-3 mt-2 text-xs text-gray-500'>
                        <span>{moment(notification.createdAt).fromNow()}</span>
                        {notification.type && (
                          <>
                            <span>•</span>
                            <span className='capitalize px-2 py-0.5 bg-gray-100 rounded-full'>
                              {notification.type.toLowerCase()}
                            </span>
                          </>
                        )}
                      </div>
                    </div>

                    {/* Unread indicator & Mark as read */}
                    <div className='flex items-center gap-2 flex-shrink-0'>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          handleNotificationClick(notification);
                        }}
                        className='text-xs px-3 py-1 rounded-full bg-indigo-600 text-white hover:bg-indigo-700 transition'
                      >
                        {getCtaLabel(notification)}
                      </button>
                      {!notification.isRead && (
                        <>
                          <div className='w-2.5 h-2.5 bg-indigo-600 rounded-full' />
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              handleMarkAsRead(notification.id);
                            }}
                            className='p-1.5 hover:bg-indigo-100 rounded-full transition text-indigo-600'
                            title='Mark as read'
                          >
                            <Check className='w-4 h-4' />
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default Notifications;
