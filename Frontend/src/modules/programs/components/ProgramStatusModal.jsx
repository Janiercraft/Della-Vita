import React, { useState } from 'react';
import { Modal } from '../../../shared/components/Modal';
import { Button } from '../../../shared/components/Button';
import { Select } from '../../../shared/components/Input';
import { ENROLLMENT_STATUSES } from '../../../core/domain/programRules';
import { ProgramStatusBadge } from './ProgramStatusBadge';
import { RefreshCw } from 'lucide-react';

export function ProgramStatusModal(props) {
  if (!props.isOpen) return null;
  return <ProgramStatusModalContent key={String(props.enrollment?.id)+":"+String(props.enrollment?.version)+":"+String(props.enrollment?.status)} {...props} />;
}

function ProgramStatusModalContent({
  isOpen,
  onClose,
  enrollment,
  onUpdateStatus
}) {
  const [newStatus, setNewStatus] = useState(() => enrollment?.status === 'postulado' ? '' : enrollment?.status || 'en_proceso');
  const [notes, setNotes] = useState('');


  if (!enrollment) return null;

  const isRequest = enrollment.status === 'postulado';
  const options = isRequest ? [{value:'',label:'Selecciona una decisión'},{value:'inscrito',label:'Aceptar inscripción'},{value:'rechazado',label:'Rechazar inscripción'}] : ENROLLMENT_STATUSES.filter(s=>!['postulado','rechazado'].includes(s.value));
  const handleSubmit = (e) => {
    e.preventDefault();
    if (!newStatus || (isRequest && !notes.trim())) return;
    onUpdateStatus(enrollment.id, newStatus, notes);
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={isRequest ? "Resolver solicitud de inscripción" : "Actualizar Estado de Participación"}
      size="md"
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
          <Button variant="primary" icon={RefreshCw} onClick={handleSubmit} disabled={!newStatus || (isRequest && !notes.trim())}>
            {isRequest ? "Confirmar decisión" : "Guardar Nuevo Estado"}
          </Button>
        </>
      }
    >
      <form onSubmit={handleSubmit}>
        <div style={{ backgroundColor: 'var(--bg-surface-muted)', padding: '1rem', borderRadius: 'var(--radius-sm)', marginBottom: '1.25rem', border: '1px solid var(--border-subtle)' }}>
          <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Beneficiario:</div>
          <div style={{ fontWeight: 700, fontSize: '1rem', color: 'var(--color-primary-dark)' }}>
            {enrollment.beneficiaryName} ({enrollment.beneficiaryCode})
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '0.25rem' }}>
            Programa: <strong>{enrollment.programName}</strong>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginTop: '0.5rem' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>Estado Actual:</span>
            <ProgramStatusBadge status={enrollment.status} />
          </div>
        </div>

        <div className="form-group">
          <Select
            label="Nuevo Estado de Participación"
            name="newStatus"
            value={newStatus}
            onChange={(e) => setNewStatus(e.target.value)}
            options={options}
            required
            helperText={isRequest ? "Aceptar o rechazar la solicitud del beneficiario." : "Cambie el estado según el avance del beneficiario en la ruta humanitaria."}
          />
        </div>

        <div className="form-group">
          <label className="form-label">{isRequest ? "Motivo de la decisión (obligatorio)" : "Novedad o Razón del Cambio"}</label>
          <textarea
            className="form-control"
            rows={3}
            maxLength={isRequest ? 500 : 2000}
            required={isRequest}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="Ej. Culminó satisfactoriamente las sesiones de formación / Inició fase productiva..."
          />
        </div>
      </form>
    </Modal>
  );
}
