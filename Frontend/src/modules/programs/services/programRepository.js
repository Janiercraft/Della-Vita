import { apiAdapter } from '../../../core/adapters/apiAdapter';
import { checkDuplicateEnrollment } from '../../../core/domain/programRules';
import { textMatches } from '../../../core/utils/textUtils';

class ProgramRepository {
  constructor() {
    this._enrollments = [];
    this._programs = [];
  }

  getProgramsCatalog() {
    return this._programs;
  }

  async fetchForBeneficiary(options = {}) {
    const [programas, parts] = await Promise.all([
      apiAdapter.getProgramas(options),
      apiAdapter.getMisParticipaciones(options)
    ]);
    const programs = programas.map((p) => ({
      id: p.id, code: p.code, name: p.name, lineId: p.lineId, lineName: p.lineName,
      leadOrg: p.leadOrg, targetEstimated: p.targetEstimated, description: p.description,
      createdAt: p.createdAt, updatedAt: p.updatedAt, active: p.active
    }));
    const progMap = Object.fromEntries(programs.map((p) => [String(p.id), p]));
    const enrollments = parts.map((part) => {
      const prog = progMap[String(part.idPrograma)] || {};
      return apiAdapter.fromParticipacionDto(part, {
        programName: prog.name, programCode: prog.code, lineId: prog.lineId, lineName: prog.lineName
      });
    });
    return {programs, enrollments};
  }

  async loadForBeneficiary() {
    const snapshot = await this.fetchForBeneficiary();
    this._programs = snapshot.programs;
    this._enrollments = snapshot.enrollments;
    return this._enrollments;
  }

  async esperarCambios(revision, signal) {
    return apiAdapter.esperarCambiosParticipacion(revision, signal);
  }

  async applyAsBeneficiary(programId) {
    const result = await apiAdapter.postularmePrograma(programId);
    await this.loadForBeneficiary();
    return result;
  }

  async cancelAsBeneficiary(participationId) {
    const result = await apiAdapter.cancelarMiParticipacion(participationId);
    await this.loadForBeneficiary();
    return result;
  }

  async load() {
    const [programas, parts, bens] = await Promise.all([
      apiAdapter.getProgramas(),
      apiAdapter.getParticipaciones(),
      apiAdapter.getBeneficiarios()
    ]);

    this._programs = programas.map((p) => ({
      id: p.id,
      code: p.code,
      name: p.name,
      lineId: p.lineId,
      lineName: p.lineName,
      leadOrg: p.leadOrg,
      targetEstimated: p.targetEstimated,
      description: p.description,
      createdAt: p.createdAt,
      updatedAt: p.updatedAt,
      active: p.active
    }));

    const progMap = Object.fromEntries(this._programs.map((p) => [String(p.id), p]));
    const benMap = Object.fromEntries(bens.map((b) => [String(b.rawId || b.id), b]));
    const missing = [...new Set(parts.map(p=>String(p.idBeneficiario)))].filter(id=>!benMap[id]);
    for (let i=0;i<missing.length;i+=10) {
      await Promise.all(missing.slice(i,i+10).map(async id=>{benMap[id]=await apiAdapter.getBeneficiarioById(id);}));
    }

    this._enrollments = parts.map((part) => {
      const prog = progMap[String(part.idPrograma)] || {};
      const ben = benMap[String(part.idBeneficiario)] || {};
      return apiAdapter.fromParticipacionDto(part, {
        programName: prog.name,
        programCode: prog.code,
        lineId: prog.lineId,
        lineName: prog.lineName,
        beneficiaryName: ben.fullName,
        beneficiaryCode: ben.internalCode,
        beneficiaryDoc: ben.documentNumber,
        municipality: ben.municipality
      });
    });

    return this._enrollments;
  }

  getAllEnrollments() {
    return this._enrollments;
  }

  getAll() {
    return this.getAllEnrollments();
  }

  getById(id) {
    return this._enrollments.find((e) => String(e.id) === String(id)) || null;
  }

  getByBeneficiaryId(beneficiaryId) {
    return this._enrollments.filter((e) => String(e.beneficiaryId) === String(beneficiaryId));
  }

  getByProgramId(programId) {
    return this._enrollments.filter((e) => String(e.programId) === String(programId));
  }

  searchEnrollments(query = '', lineId = '', status = '', municipality = '', enrollments = this._enrollments) {
    const q = query.trim();
    return enrollments.filter((item) => {
      if (lineId && item.lineId !== lineId) return false;
      if (status && item.status !== status) return false;
      if (municipality && item.beneficiaryMunicipality !== municipality) return false;
      if (!q) return true;
      return textMatches(item.beneficiaryName, q)
        || textMatches(item.beneficiaryCode, q)
        || textMatches(item.programName, q)
        || textMatches(item.beneficiaryDoc, q);
    });
  }

  async createEnrollment(enrollmentData) {
    const dupCheck = checkDuplicateEnrollment(
      enrollmentData.beneficiaryId,
      enrollmentData.programId,
      this._enrollments
    );
    if (dupCheck.isEnrolled) throw new Error(dupCheck.message);

    const created = await apiAdapter.createParticipacion(enrollmentData);
    const program = this.getProgramsCatalog().find((p) => String(p.id) === String(enrollmentData.programId));
    const mapped = apiAdapter.fromParticipacionDto(created, {
      programName: program?.name || enrollmentData.programName,
      programCode: program?.code,
      lineId: program?.lineId,
      lineName: program?.lineName,
      beneficiaryName: enrollmentData.beneficiaryName,
      beneficiaryCode: enrollmentData.beneficiaryCode,
      beneficiaryDoc: enrollmentData.beneficiaryDoc,
      municipality: enrollmentData.beneficiaryMunicipality
    });
    this._enrollments = [mapped, ...this._enrollments];
    return mapped;
  }

  async updateEnrollmentStatus(id, newStatus, additionalNotes = '') {
    const current = this.getById(id);
    if (!current) throw new Error(`Vinculación con ID ${id} no encontrada.`);
    if (current.status === 'postulado') {
      if (!['inscrito','rechazado'].includes(newStatus) || !additionalNotes.trim()) throw new Error('Seleccione aceptar o rechazar e indique el motivo.');
      const dto = await apiAdapter.decidirPostulacion(current.rawId || current.id, newStatus === 'inscrito' ? 'ACEPTAR' : 'RECHAZAR', current.version, additionalNotes.trim());
      const updated = {...current,status:dto.estadoParticipacion.toLowerCase(),primary:dto.vinculacionPrincipal===true,version:dto.version};
      this._enrollments = this._enrollments.map(e=>String(e.id)===String(id)?updated:e);
      return updated;
    }
    const dto = {
      id: Number(current.rawId || current.id),
      version: current.version || 0,
      idBeneficiario: Number(current.beneficiaryId),
      idPrograma: Number(current.programId),
      periodo: current.periodo || new Date().getFullYear().toString(),
      fechaIngreso: current.enrollmentDate,
      estadoParticipacion: String(newStatus || 'INSCRITO').toUpperCase(),
      observaciones: additionalNotes
        ? `${current.notes ? `${current.notes} | ` : ''}${additionalNotes}`
        : current.notes
    };
    const updatedDto = await apiAdapter.updateParticipacion(current.rawId || current.id, dto);
    const updated = {
      ...current,
      status: (updatedDto.estadoParticipacion || newStatus).toLowerCase(),
      notes: updatedDto.observaciones || dto.observaciones,
      version: updatedDto.version
    };
    this._enrollments = this._enrollments.map((e) => (String(e.id) === String(id) ? updated : e));
    return updated;
  }

  async deleteEnrollment(id) {
    const current = this.getById(id);
    if (!current) return true;
    await apiAdapter.changeParticipacionEstado(current.rawId || current.id, false, 'Eliminado desde UI', current.version || 0);
    this._enrollments = this._enrollments.filter((e) => String(e.id) !== String(id));
    return true;
  }

  async resetData() {
    return this.load();
  }
}

export const programRepository = new ProgramRepository();
