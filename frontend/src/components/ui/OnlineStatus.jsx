import React from 'react';
import { useSelector } from 'react-redux';
import moment from 'moment';

const OnlineStatus = ({ userId, className = '' }) => {
  const { onlineUserIds, lastSeenByUserId } = useSelector((s) => s.presence);
  const isOnline = userId ? onlineUserIds.includes(String(userId)) : false;
  const lastSeenMs = userId ? lastSeenByUserId[String(userId)] : null;

  if (!userId) return null;

  if (isOnline) {
    return (
      <div className={`flex items-center gap-1.5 text-xs text-green-600 ${className}`}>
        <div className='w-2 h-2 bg-green-500 rounded-full animate-pulse' />
        <span>Online</span>
      </div>
    );
  }

  if (lastSeenMs) {
    return (
      <div className={`text-xs text-gray-500 ${className}`}>
        Last seen {moment(lastSeenMs).fromNow()}
      </div>
    );
  }

  return (
    <div className={`text-xs text-gray-500 ${className}`}>
      Offline
    </div>
  );
};

export default OnlineStatus;
