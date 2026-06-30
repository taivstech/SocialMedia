import { Client } from '@stomp/stompjs';

// Lazy store reference to avoid circular dependency
let store = null;

export const setStore = (storeInstance) => {
  store = storeInstance;
};

class WebSocketService {
  constructor() {
    this.client = null;
    this.isConnected = false; // legacy flag; prefer this.client.connected
    this.reconnectAttempts = 0;
    this.maxReconnectAttempts = 5;
    this.reconnectDelay = 3000;
    this.subscriptions = new Map();
    this.heartbeatInterval = null;
    this.pendingPublishes = [];
  }

  /**
   * Connect to WebSocket server
   * Uses cookie-based authentication (access token sent automatically)
   */
  connect() {
    if (this.client && this.client.connected) {
      console.log('WebSocket already connected');
      return Promise.resolve();
    }

    return new Promise((resolve, reject) => {
      const state = store?.getState?.();
      const token = state?.auth?.accessToken;
      
      if (!token) {
        console.error('Cannot connect WebSocket: Missing access token in Redux');
        reject(new Error('Missing access token for WebSocket STOMP CONNECT'));
        return;
      }

      console.log('WebSocket connecting with token:', token.substring(0, 20) + '...');

      // Native WebSocket STOMP endpoint.
      // Backend: server.servlet.context-path=/api and registry.addEndpoint("/ws")
      // => full path is /api/ws
      const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8888/api';
      let derivedWsUrl = 'ws://localhost:8888/api/ws';
      try {
        const api = new URL(API_BASE);
        const wsProto = api.protocol === 'https:' ? 'wss:' : 'ws:';
        // Backend uses context-path=/api. If caller provided origin only, assume /api.
        let ctxPath = (api.pathname || '').replace(/\/$/, ''); // "/api" or ""
        if (!ctxPath || ctxPath === '/') ctxPath = '/api';
        derivedWsUrl = `${wsProto}//${api.host}${ctxPath}/ws`;
      } catch {
        // ignore, keep default
      }

      const WS_URL_RAW = import.meta.env.VITE_WS_URL || derivedWsUrl;

      // Allow passing http(s) url, normalize to ws(s)
      let wsUrl = WS_URL_RAW.startsWith('http://')
        ? WS_URL_RAW.replace('http://', 'ws://')
        : WS_URL_RAW.startsWith('https://')
          ? WS_URL_RAW.replace('https://', 'wss://')
          : WS_URL_RAW;

      // If someone configured ws://host/ws (missing /api), auto-fix using API_BASE context-path
      try {
        const api = new URL(API_BASE);
        let ctxPath = (api.pathname || '').replace(/\/$/, '');
        if (!ctxPath || ctxPath === '/') ctxPath = '/api';
        const u = new URL(wsUrl);
        if (ctxPath && u.pathname === '/ws') {
          u.pathname = `${ctxPath}/ws`;
          wsUrl = u.toString();
        }
      } catch {
        // ignore
      }

      this.client = new Client({
        brokerURL: wsUrl,

        // Backend requires Authorization on STOMP CONNECT (ChannelInterceptor)
        connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
        
        debug: (str) => {
          if (import.meta.env.DEV) {
            console.log('STOMP: ' + str);
          }
        },
        
        reconnectDelay: this.reconnectDelay,
        heartbeatIncoming: 10000,
        heartbeatOutgoing: 10000,
        
        onConnect: () => {
          console.log('WebSocket connected');
          this.isConnected = true;
          this.reconnectAttempts = 0;
          this.setupSubscriptions();
          this.startHeartbeat();
          
          // Flush any queued publishes
          this.flushPendingPublishes();

          // Request snapshot after a small delay; guard if connection drops
          setTimeout(() => {
            if (this.client?.connected) {
              this.send('/app/online-users', {});
            }
          }, 150);
          
          resolve();
        },
        
        onStompError: (frame) => {
          console.error('STOMP error:', frame.headers['message']);
          console.error('Details:', frame.body);
          this.isConnected = false;
          reject(new Error(frame.headers['message']));
        },
        
        onWebSocketError: (event) => {
          console.error('WebSocket error:', event);
          this.isConnected = false;
        },
        
        onWebSocketClose: () => {
          console.log('WebSocket closed');
          this.isConnected = false;
          this.handleReconnect();
        },
      });

      this.client.activate();
    });
  }

  /**
   * Setup all STOMP subscriptions
   */
  async setupSubscriptions() {
    if (!this.client || !this.client.connected) {
      console.warn('Cannot setup subscriptions: client not connected');
      return;
    }

    if (!store) {
      console.warn('Cannot setup subscriptions: store not initialized');
      return;
    }

    // Dynamic imports to avoid circular dependency
    const { addNotification } = await import('../redux/slices/notificationSlice');
    const { upsertConversationFromWs } = await import('../redux/slices/chatSlice');
    const { setOnlineUsers } = await import('../redux/slices/presenceSlice');

    // Subscribe to personal notifications
    this.subscribe(`/user/queue/notifications`, (message) => {
      try {
        const notification = JSON.parse(message.body);
        console.log('Notification received:', notification);
        if (store) {
          store.dispatch(addNotification(notification));
        }
      } catch (error) {
        console.error('Failed to parse notification:', error);
      }
    });

    // Conversation updates (unread counts, last message...) - backend sends to /user/queue/conversations
    this.subscribe(`/user/queue/conversations`, (message) => {
      try {
        const conv = JSON.parse(message.body);
        if (store) store.dispatch(upsertConversationFromWs(conv));
      } catch (error) {
        console.error('Failed to parse conversation update:', error);
      }
    });

    // Presence updates: list of userIds (string[])
    this.subscribe(`/topic/online-users`, (message) => {
      try {
        const onlineIds = JSON.parse(message.body);
        if (store) store.dispatch(setOnlineUsers(onlineIds));
      } catch (error) {
        console.error('Failed to parse online-users:', error);
      }
    });

    console.log('All subscriptions setup complete');
  }

  startHeartbeat() {
    if (this.heartbeatInterval) clearInterval(this.heartbeatInterval);
    // Backend timeout is 30s; send every 15s
    this.heartbeatInterval = setInterval(() => {
      if (this.client?.connected) this.send('/app/heartbeat', {});
    }, 15000);
  }

  /**
   * Subscribe to a STOMP destination
   */
  subscribe(destination, callback) {
    if (!this.client || !this.client.connected) {
      console.warn(`Cannot subscribe to ${destination}: client not connected`);
      return null;
    }

    try {
      const subscription = this.client.subscribe(destination, callback);
      this.subscriptions.set(destination, subscription);
      console.log(`Subscribed to ${destination}`);
      return subscription;
    } catch (error) {
      console.error(`Failed to subscribe to ${destination}:`, error);
      return null;
    }
  }

  /**
   * Unsubscribe from a destination
   */
  unsubscribe(destination) {
    const subscription = this.subscriptions.get(destination);
    if (subscription) {
      subscription.unsubscribe();
      this.subscriptions.delete(destination);
      console.log(`Unsubscribed from ${destination}`);
    }
  }

  /**
   * Send a message to a STOMP destination
   */
  send(destination, body) {
    if (!this.client || !this.client.connected) {
      // Queue messages instead of failing noisily; they'll flush onConnect
      this.pendingPublishes.push({ destination, body });
      if (import.meta.env.DEV) {
        console.warn('Queued publish (not connected yet):', destination);
      }
      return;
    }

    try {
      this.client.publish({
        destination,
        body: JSON.stringify(body),
      });
    } catch (error) {
      console.error('Failed to send message:', error);
    }
  }

  flushPendingPublishes() {
    if (!this.client?.connected) return;
    const pending = [...this.pendingPublishes];
    this.pendingPublishes = [];
    pending.forEach((p) => this.send(p.destination, p.body));
  }

  /**
   * Handle reconnection logic
   */
  handleReconnect() {
    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      this.reconnectAttempts++;
      console.log(`Attempting to reconnect... (${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
      
      setTimeout(() => {
        if (!store) {
          console.error('Cannot reconnect: store not initialized');
          return;
        }
        
        const state = store.getState();
        if (state.auth.isAuthenticated) {
          this.connect().catch((error) => {
            console.error('Reconnection failed:', error);
          });
        }
      }, this.reconnectDelay * this.reconnectAttempts);
    } else {
      console.error('Max reconnection attempts reached');
    }
  }

  /**
   * Disconnect from WebSocket server
   */
  disconnect() {
    if (this.client) {
      if (this.heartbeatInterval) {
        clearInterval(this.heartbeatInterval);
        this.heartbeatInterval = null;
      }
      // Unsubscribe from all
      this.subscriptions.forEach((subscription) => {
        subscription.unsubscribe();
      });
      this.subscriptions.clear();

      // Deactivate client
      this.client.deactivate();
      this.isConnected = false;
      this.reconnectAttempts = 0;
      console.log('WebSocket disconnected');
    }
  }

  /**
   * Reconnect (refresh token scenario)
   * Called after token refresh to establish new connection with new access token cookie
   */
  async reconnect() {
    console.log('Reconnecting WebSocket with new token...');
    this.disconnect();
    
    // Wait a bit for cookies to be set
    await new Promise((resolve) => setTimeout(resolve, 500));
    
    return this.connect();
  }

  /**
   * Check if connected
   */
  getConnectionStatus() {
    return this.isConnected;
  }

}

// Export singleton instance
const websocketService = new WebSocketService();

export default websocketService;
