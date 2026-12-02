import React, { useEffect, useId, useRef } from 'react';
import { X } from 'lucide-react';
import { FeedbackCard } from './FeedbackCard';

export function Badge({ children, variant = 'primary', icon: Icon, className = '' }) {
  return (
    <span className={`badge badge-${variant} ${className}`.trim()}>
      {Icon && <Icon size={12} />}
      {children}
    </span>
  );
}

export function Alert({ variant = 'info', children, icon: Icon, className = '' }) {
  return (
    <div className={`alert alert-${variant} ${className}`.trim()}>
      {Icon && <Icon size={18} style={{ flexShrink: 0, marginTop: '2px' }} />}
      <div style={{ flex: 1 }}>{children}</div>
    </div>
  );
}

export function Modal({ isOpen, onClose, title, children, footer, size = 'md' }) {
  const dialogRef=useRef(null);
  const titleId=useId();
  const closeRef=useRef(onClose);
  useEffect(()=>{closeRef.current=onClose;},[onClose]);
  useEffect(() => {
    if (!isOpen) return;
    const previous=document.activeElement;
    const dialog=dialogRef.current;
    const focusable=()=>Array.from(dialog.querySelectorAll('button:not([disabled]),a[href],input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])')).filter(el=>el.getClientRects().length);
    dialog.focus();
    const handleKeyDown = e => {
      if (e.key==='Escape') { e.preventDefault();closeRef.current();return; }
      if (e.key!=='Tab') return;
      const items=focusable();
      if (!items.length){e.preventDefault();return;}
      const first=items[0],last=items[items.length-1];
      if(e.shiftKey && (document.activeElement===first||document.activeElement===dialog)){e.preventDefault();last.focus();}
      else if(!e.shiftKey && (document.activeElement===last||!dialog.contains(document.activeElement))){e.preventDefault();first.focus();}
    };
    dialog.addEventListener('keydown',handleKeyDown);
    return ()=>{dialog.removeEventListener('keydown',handleKeyDown);if(previous instanceof HTMLElement && previous.isConnected)previous.focus();};
  }, [isOpen]);

  if (!isOpen) return null;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div
        ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby={titleId} tabIndex={-1}
        className={`modal-dialog ${size === 'lg' ? 'modal-lg' : ''}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="modal-header">
          <h3 id={titleId} className="modal-title">{title}</h3>
          <button className="modal-close-btn" onClick={onClose} aria-label="Cerrar">
            <X size={20} />
          </button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-footer">{footer}</div>}
      </div>
    </div>
  );
}

export function Toast({ message, type, onClose }) {
  useEffect(() => {
    if (!message) return;
    const timer = setTimeout(() => onClose?.(), 5000);
    return () => clearTimeout(timer);
  }, [message, onClose]);

  if (!message) return null;

  const normalized = typeof message === 'string'
    ? { type: type || 'info', text: message }
    : { type: message.type || type || 'info', text: message.text || message.message || '' };

  return (
    <div className="toast-container" aria-live="polite" aria-atomic="true">
      <FeedbackCard
        type={normalized.type}
        message={normalized.text}
        onClose={onClose}
        compact
      />
    </div>
  );
}
