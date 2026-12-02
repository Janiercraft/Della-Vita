import { apiAdapter } from '../../../core/adapters/apiAdapter';

class EventRepository {
  async list(programId = null, onlyActive = true, options = {}) {
    return apiAdapter.getEventos(programId, onlyActive, options);
  }
  async create(data) {
    return apiAdapter.createEvento(data);
  }
  async update(id, data) {
    return apiAdapter.updateEvento(id, data);
  }
  async applyToProgram(programId) {
    return apiAdapter.postularmePrograma(programId);
  }
  async applyToEvent(eventId) {
    return apiAdapter.postularmeEvento(eventId);
  }
  async cancelMyEvent(eventId) {
    return apiAdapter.cancelarMiInscripcionEvento(eventId);
  }
  async myEvents(options = {}) {
    return apiAdapter.getMisEventos(options);
  }
  async myParticipations() {
    return apiAdapter.getMisParticipaciones();
  }
}

export const eventRepository = new EventRepository();
