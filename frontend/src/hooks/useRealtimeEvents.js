import { useEffect, useRef } from 'react';
import api from '../services/api';

/**
 * Subscribes to backend SSE updates via a single-use short-lived stream ticket,
 * falling back to 30-second periodic sync if EventSource closes or is unavailable.
 */
export function useRealtimeEvents(onEvent, enabled = true) {
  const callbackRef = useRef(onEvent);
  callbackRef.current = onEvent;

  useEffect(() => {
    if (!enabled || typeof window === 'undefined') {
      return undefined;
    }

    let cancelled = false;
    let source = null;

    const connect = async () => {
      if (typeof window.EventSource !== 'function') {
        return;
      }
      try {
        const { data } = await api.post('/events/ticket');
        if (cancelled || !data?.ticket) return;
        const baseUrl = api.defaults.baseURL || '';
        source = new window.EventSource(`${baseUrl}/events/stream?ticket=${encodeURIComponent(data.ticket)}`);
        const forward = (evtName) => (event) => {
          if (cancelled) return;
          try {
            const parsed = event.data ? JSON.parse(event.data) : {};
            callbackRef.current?.(evtName, parsed);
          } catch {
            callbackRef.current?.(evtName, {});
          }
        };
        ['ORDER_UPDATE', 'ORDER_ASSIGNED', 'NOTIFICATION', 'SHIFT_SCHEDULED', 'SHIFT_REMINDER'].forEach((ev) => {
          source.addEventListener(ev, forward(ev));
        });
      } catch {
        // Fallback polling interval covers transient offline/proxy gaps
      }
    };

    connect();
    const pollTimer = window.setInterval(() => {
      if (!cancelled) {
        callbackRef.current?.('POLL_SYNC', {});
      }
    }, 30000);

    return () => {
      cancelled = true;
      window.clearInterval(pollTimer);
      if (source) {
        source.close();
      }
    };
  }, [enabled]);
}
