import { useEffect, useState } from 'react';

// Keep a stable render snapshot, refreshed after midnight or when returning
// to the tab. Reading the system clock belongs outside the render body.
export function useCalendarDate() {
  const [date, setDate] = useState(() => new Date());
  useEffect(() => {
    const refresh = () => {
      const current = new Date();
      setDate(previous =>
        previous.toDateString() === current.toDateString() ? previous : current
      );
    };
    const timer = window.setInterval(refresh, 60000);
    window.addEventListener('focus', refresh);
    window.addEventListener('beforeprint', refresh);
    return () => {
      window.clearInterval(timer);
      window.removeEventListener('focus', refresh);
      window.removeEventListener('beforeprint', refresh);
    };
  }, []);
  return date;
}
