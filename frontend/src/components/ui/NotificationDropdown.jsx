import React, { useEffect, useRef } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchNotifications, markAsRead, markAllAsRead } from '../../redux/slices/notificationSlice';
import { Bell, Check, CheckCheck, X } from 'lucide-react';
import moment from 'moment';
import { useNavigate } from 'react-router-dom';
import { commentAPI } from '../../api/api';

const NotificationDropdown = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { items, unreadCount } = useSelector((state) => state.notifications);
  const [isOpen, setIsOpen] = React.useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    if (isOpen && items.length === 0) {
      dispatch(fetchNotifications());
    }
  }, [isOpen, items.length, dispatch]);

  // Close dropdown when clicking outside
  useEffect(() => {
    const handleClickOutside = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleMarkAsRead = (id) => {
    dispatch(markAsRead(id));
  };

  const handleMarkAllAsRead = () => {
    dispatch(markAllAsRead());
  };

  const handleClick = (notification) => {
    if (!notification.isRead) dispatch(markAsRead(notification.id));
    setIsOpen(false);

    const type = notification.type;
    const refType = notification.referenceType;
    const refId = notification.referenceId;

    if (type === 'FOLLOW_REQUEST' || type === 'FOLLOW_REQUEST_ACCEPTED' || type === 'FOLLOW') {
      navigate('/connections');
      return;
    }
    if (type === 'NEW_MESSAGE' || type === 'MESSAGE') {
      navigate('/messages');
      return;
    }
    if (refType === 'POST' && refId) {
      navigate(`/posts/${refId}`);
      return;
    }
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
    navigate('/notifications');
  };

  return (
    <div className='relative' ref={dropdownRef}>
      <button
        onClick={() => setIsOpen(!isOpen)}
        className='relative p-2 hover:bg-gray-100 rounded-lg transition'
      >
        <Bell className='w-6 h-6 text-gray-700' />
        {unreadCount > 0 && (
          <span className='absolute -top-1 -right-1 bg-red-500 text-white text-xs rounded-full min-w-[20px] h-5 flex items-center justify-center px-1'>
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <div className='absolute right-0 mt-2 w-80 sm:w-96 bg-white rounded-lg shadow-xl border border-gray-200 max-h-[32rem] overflow-hidden z-50 flex flex-col'>
          {/* Header */}
          <div className='flex justify-between items-center p-4 border-b bg-white'>
            <h3 className='font-semibold text-gray-900'>Notifications</h3>
            <div className='flex items-center gap-2'>
              {unreadCount > 0 && (
                <button
                  onClick={handleMarkAllAsRead}
                  className='text-xs text-indigo-600 hover:text-indigo-700 flex items-center gap-1 px-2 py-1 hover:bg-indigo-50 rounded transition'
                >
                  <CheckCheck className='w-4 h-4' />
                  Mark all read
                </button>
              )}
              <button
                onClick={() => setIsOpen(false)}
                className='text-gray-400 hover:text-gray-600 p-1'
              >
                <X className='w-4 h-4' />
              </button>
            </div>
          </div>

          {/* Notifications List */}
          <div className='overflow-y-auto flex-1'>
            {items.length === 0 ? (
              <div className='p-12 text-center text-gray-500'>
                <Bell className='w-12 h-12 mx-auto mb-3 text-gray-300' />
                <p className='text-sm'>No notifications yet</p>
                <p className='text-xs text-gray-400 mt-1'>
                  We'll notify you when something happens
                </p>
              </div>
            ) : (
              items.map((notification) => (
                <div
                  key={notification.id}
                  onClick={() => handleClick(notification)}
                  className={`p-4 border-b hover:bg-gray-50 cursor-pointer transition ${
                    !notification.isRead ? 'bg-indigo-50 border-l-4 border-l-indigo-600' : ''
                  }`}
                >
                  <div className='flex items-start gap-3'>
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
                      <p className='text-xs text-gray-500 mt-1 flex items-center gap-2'>
                        {moment(notification.createdAt).fromNow()}
                        {notification.type && (
                          <>
                            <span>•</span>
                            <span className='capitalize'>{notification.type.toLowerCase()}</span>
                          </>
                        )}
                      </p>
                    </div>
                    {!notification.isRead && (
                      <div className='w-2 h-2 bg-indigo-600 rounded-full mt-1 flex-shrink-0' />
                    )}
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Footer */}
          {items.length > 0 && (
            <div className='border-t p-3 bg-gray-50 text-center'>
              <button 
                onClick={() => {
                  setIsOpen(false);
                  navigate('/notifications');
                }}
                className='text-sm text-indigo-600 hover:text-indigo-700 font-medium'
              >
                View all notifications
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export default NotificationDropdown;
