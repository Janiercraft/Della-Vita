import { beneficiaryRepository } from '../../beneficiaries/services/beneficiaryRepository.js';
import { programRepository } from '../../programs/services/programRepository.js';
import { attentionRepository } from '../../attentions/services/attentionRepository.js';
import { apiAdapter } from '../../../core/adapters/apiAdapter';
import { calculateAggregatedMetrics } from '../../../core/domain/reportRules.js';

class ReportRepository {
  async getAggregatedReports() {
    return calculateAggregatedMetrics(await apiAdapter.getResumenReportes());
  }

  async getConsolidatedProfile360(beneficiaryId) {
    if (!beneficiaryId) return null;
    const beneficiary = await beneficiaryRepository.getById(beneficiaryId);
    if (!beneficiary) return null;

    const historial = await apiAdapter.getFicha360(beneficiary.rawId || beneficiaryId);
    const meta={beneficiaryId:beneficiary.id,beneficiaryName:beneficiary.fullName,beneficiaryCode:beneficiary.internalCode,municipality:beneficiary.municipality};
    const attentions=historial.atenciones.map(a=>apiAdapter.fromAtencionDto(a,meta));
    const followups=historial.seguimientos.map(f=>apiAdapter.fromSeguimientoDto(f,meta));
    return {
      beneficiary,
      familyMembers: beneficiary.familyMembers || [],
      linkedPrograms: historial.participacionesDetalle.map(p=>apiAdapter.fromParticipacionDto(p,{...meta,programName:p.nombrePrograma,lineName:p.lineaIntervencion})),
      attentions,
      followups,
      allTimelineEvents:[...attentions,...followups].sort((a,b)=>String(b.date).localeCompare(String(a.date))),
      historial
    };
  }

  async resetAllDemoData() {
    await Promise.all([
      programRepository.load(),
      attentionRepository.load()
    ]);
    return true;
  }
}

export const reportRepository = new ReportRepository();
