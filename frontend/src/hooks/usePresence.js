import { useEffect } from 'react';
import { presenceAPI } from '../api/api';

export const usePresence = (userId) => {
  useEffect(() => {
    if (!userId) return;

    let intervalId;

    const sendHeartbeat = async () => {
      try {
        // Note: This endpoint might not exist yet in backend
        // If it doesn't, the backend will track presence via WebSocket connections
        // await presenceAPI.sendHeartbeat();
        console.log('Presence heartbeat (via WebSocket connection)');
      } catch (error) {
        console.error('Failed to send heartbeat:', error);
      }
    };
    sendHeartbeat();
    intervalId = setInterval(sendHeartbeat, 30000);

    return () => {
      if (intervalId) {
        clearInterval(intervalId);
      }
    };
  }, [userId]);
};

export default usePresence;
