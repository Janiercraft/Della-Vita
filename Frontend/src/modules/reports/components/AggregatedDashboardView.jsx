import React from 'react';
import { Users, MapPin, FolderGit2, Package, CalendarClock, ShieldCheck } from 'lucide-react';

export function AggregatedDashboardView({ reports }) {
  if (!reports) {
    return <div style={{ padding: '2rem', textAlign: 'center' }}>Indicadores no disponibles. Consulta o recarga los datos.</div>;
  }

  const {
    totalBeneficiaries,
    totalFamilyMembers,
    municipalityCounts,
    populationGroups,
    withDisabilityCount,
    disabilityPercentage,
    undocumentedCount,
    totalEnrollments,
    linesBreakdown,
    totalAttentions,
    attentionCategories,
    totalFollowUps,
    pendingFollowUps,
    programsBreakdown,
    trafficLightStats
  } = reports;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>

      <div
        style={{
          padding: '0.85rem 1.25rem',
          backgroundColor: '#E8F7F1',
          border: '1px solid #C7EEDD',
          borderRadius: '10px',
          display: 'flex',
          alignItems: 'center',
          gap: '0.75rem',
          color: '#0E6D63',
          fontSize: '0.85rem'
        }}
      >
        <ShieldCheck size={20} color="#167C55" style={{ flexShrink: 0 }} />
        <span>
          <strong>Garantía de Confidencialidad Humanitaria:</strong> Los indicadores se calculan en el servidor a partir de los registros actuales. No incluyen identificadores personales. Las cifras de servicios no equivalen a personas únicas.
        </span>
      </div>


      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 420px), 1fr))',
          gap: '1.25rem'
        }}
      >

        <div
          style={{
            backgroundColor: '#FFFFFF',
            borderRadius: '14px',
            border: '1px solid #E2EAE7',
            padding: '1.5rem',
            boxShadow: '0 1px 3px rgba(9, 77, 70, 0.03)'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
            <h4 style={{ fontSize: '1.05rem', fontWeight: 800, color: '#142724', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <MapPin size={18} color="#094D46" /> Cobertura Territorial en Urabá
            </h4>
            <span style={{ fontSize: '0.78rem', color: '#4B635F', fontWeight: 600 }}>
              {totalBeneficiaries} personas únicas
            </span>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            {Object.entries(municipalityCounts).map(([mun, count]) => {
              const pct = totalBeneficiaries > 0 ? Math.round((count / totalBeneficiaries) * 100) : 0;
              let barColor = '#1D6FBA';
              if (mun === 'Turbo') barColor = '#096669';
              if (mun === 'Necoclí') barColor = '#167C55';

              return (
                <div key={mun}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.35rem' }}>
                    <span style={{ fontWeight: 700, color: '#142724' }}>{mun}</span>
                    <span style={{ color: '#5A736F', fontWeight: 600 }}>
                      {count} personas ({pct}%)
                    </span>
                  </div>
                  <div style={{ height: '8px', backgroundColor: '#F0F4F3', borderRadius: '4px', overflow: 'hidden' }}>
                    <div
                      style={{
                        width: `${pct}%`,
                        height: '100%',
                        backgroundColor: barColor,
                        borderRadius: '4px',
                        transition: 'width 0.4s ease'
                      }}
                    />
                  </div>
                </div>
              );
            })}
          </div>

          <div style={{ marginTop: '1.25rem', paddingTop: '1rem', borderTop: '1px solid #EAF0EE', display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', color: '#4B635F' }}>
            <span>Población sin documento formal: <strong>{undocumentedCount}</strong></span>
            <span>Personas con vínculo familiar registrado: <strong>{totalFamilyMembers}</strong></span>
          </div>
        </div>


        <div
          style={{
            backgroundColor: '#FFFFFF',
            borderRadius: '14px',
            border: '1px solid #E2EAE7',
            padding: '1.5rem',
            boxShadow: '0 1px 3px rgba(9, 77, 70, 0.03)'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
            <h4 style={{ fontSize: '1.05rem', fontWeight: 800, color: '#142724', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Users size={18} color="#094D46" /> Caracterización de Población
            </h4>
            <span
              style={{
                backgroundColor: '#E4F5F1',
                color: '#0E6D63',
                fontSize: '0.75rem',
                fontWeight: 700,
                padding: '0.2rem 0.6rem',
                borderRadius: '20px'
              }}
            >
              {disabilityPercentage}% con discapacidad
            </span>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
            {Object.entries(populationGroups).map(([group, count]) => {
              const pct = totalBeneficiaries > 0 ? Math.round((count / totalBeneficiaries) * 100) : 0;
              return (
                <div
                  key={group}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '0.6rem 0.85rem',
                    backgroundColor: '#F8FAF9',
                    borderRadius: '8px',
                    border: '1px solid #EAF0EE'
                  }}
                >
                  <span style={{ fontSize: '0.84rem', fontWeight: 600, color: '#142724' }}>
                    {group}
                  </span>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                    <span style={{ fontSize: '0.85rem', fontWeight: 800, color: '#094D46' }}>
                      {count}
                    </span>
                    <span style={{ fontSize: '0.75rem', color: '#4B635F' }}>
                      ({pct}%)
                    </span>
                  </div>
                </div>
              );
            })}
          </div>

          <div style={{ marginTop: '1rem', display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <span style={{ fontSize: '0.75rem', backgroundColor: '#FEF7EA', color: '#966708', padding: '0.2rem 0.5rem', borderRadius: '4px', fontWeight: 600 }}>
              Priorización de Discapacidad Activa ({withDisabilityCount} casos)
            </span>
          </div>
        </div>
      </div>


      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 420px), 1fr))',
          gap: '1.25rem'
        }}
      >

        <div
          style={{
            backgroundColor: '#FFFFFF',
            borderRadius: '14px',
            border: '1px solid #E2EAE7',
            padding: '1.5rem',
            boxShadow: '0 1px 3px rgba(9, 77, 70, 0.03)'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
            <h4 style={{ fontSize: '1.05rem', fontWeight: 800, color: '#142724', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <FolderGit2 size={18} color="#094D46" /> Participación por Línea de Acción
            </h4>
            <span style={{ fontSize: '0.78rem', color: '#4B635F', fontWeight: 600 }}>
              {totalEnrollments} vinculaciones activas
            </span>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            {Object.entries(linesBreakdown).map(([lineKey, line]) => {
              return (
                <div
                  key={lineKey}
                  style={{
                    padding: '0.85rem 1rem',
                    backgroundColor: line.bg,
                    borderRadius: '10px',
                    border: `1px solid ${line.color}30`
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.25rem' }}>
                    <span style={{ fontSize: '0.88rem', fontWeight: 700, color: '#142724' }}>
                      {line.label}
                    </span>
                    <span style={{ fontSize: '1.1rem', fontWeight: 800, color: line.color }}>
                      {line.count} vinculaciones
                    </span>
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#5A736F' }}>
                    {line.target === null ? 'Sin meta asociada' : 'Meta contextual (personas): ~'+line.target.toLocaleString('es-CO')}
                  </div>
                </div>
              );
            })}
          </div>
        </div>


        <div
          style={{
            backgroundColor: '#FFFFFF',
            borderRadius: '14px',
            border: '1px solid #E2EAE7',
            padding: '1.5rem',
            boxShadow: '0 1px 3px rgba(9, 77, 70, 0.03)'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
            <h4 style={{ fontSize: '1.05rem', fontWeight: 800, color: '#142724', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <CalendarClock size={18} color="#094D46" /> Estado Consolidado del Semáforo
            </h4>
            <span style={{ fontSize: '0.78rem', color: '#4B635F', fontWeight: 600 }}>
              {totalFollowUps} seguimientos · {pendingFollowUps} pendientes
            </span>
          </div>


          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '0.75rem', marginBottom: '1.25rem' }}>
            <div
              style={{
                backgroundColor: trafficLightStats.urgentCount > 0 ? '#FEF2F2' : '#F8FAF9',
                border: trafficLightStats.urgentCount > 0 ? '1.5px solid #EF4444' : '1px solid #E2EAE7',
                borderRadius: '8px',
                padding: '0.75rem',
                textAlign: 'center'
              }}
            >
              <div style={{ fontSize: '1.4rem', fontWeight: 800, color: trafficLightStats.urgentCount > 0 ? '#DC2626' : '#142724' }}>
                {trafficLightStats.urgentCount}
              </div>
              <div style={{ fontSize: '0.72rem', fontWeight: 700, color: trafficLightStats.urgentCount > 0 ? '#991B1B' : '#4B635F', marginTop: '4px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '5px' }}>
                <span style={{ width: '7px', height: '7px', borderRadius: '50%', backgroundColor: '#DC2626' }} />
                Vencidos / Alerta
              </div>
            </div>

            <div
              style={{
                backgroundColor: trafficLightStats.upcomingCount > 0 ? '#FEF7EA' : '#F8FAF9',
                border: trafficLightStats.upcomingCount > 0 ? '1.5px solid #F59E0B' : '1px solid #E2EAE7',
                borderRadius: '8px',
                padding: '0.75rem',
                textAlign: 'center'
              }}
            >
              <div style={{ fontSize: '1.4rem', fontWeight: 800, color: '#D97706' }}>
                {trafficLightStats.upcomingCount}
              </div>
              <div style={{ fontSize: '0.72rem', fontWeight: 700, color: '#966708', marginTop: '4px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '5px' }}>
                <span style={{ width: '7px', height: '7px', borderRadius: '50%', backgroundColor: '#F59E0B' }} />
                Próximos 7 días
              </div>
            </div>

            <div
              style={{
                backgroundColor: '#E8F7F1',
                border: '1px solid #C7EEDD',
                borderRadius: '8px',
                padding: '0.75rem',
                textAlign: 'center'
              }}
            >
              <div style={{ fontSize: '1.4rem', fontWeight: 800, color: '#167C55' }}>
                {trafficLightStats.onTrackCount}
              </div>
              <div style={{ fontSize: '0.72rem', fontWeight: 700, color: '#116C48', marginTop: '4px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '5px' }}>
                <span style={{ width: '7px', height: '7px', borderRadius: '50%', backgroundColor: '#10B981' }} />
                Al día / Finalizado
              </div>
            </div>
          </div>


          <p style={{fontSize:".8rem",color:"var(--text-muted)",marginBottom:"1rem"}}>Sin fecha: <strong>{trafficLightStats.noDateCount}</strong></p>
          <div style={{ fontSize: '0.85rem', fontWeight: 700, color: '#142724', marginBottom: '0.5rem', display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
            <Package size={15} color="#094D46" /> Entregas por Tipo de Ayuda ({totalAttentions} totales)
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.45rem' }}>
            {Object.entries(attentionCategories).map(([categoryName, count]) => {
              if (count === 0) return null;
              return (
                <div
                  key={categoryName}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: '0.8rem',
                    padding: '0.35rem 0.5rem',
                    backgroundColor: '#F9FBFA',
                    borderRadius: '6px'
                  }}
                >
                  <span style={{ color: '#2B423E' }}>{categoryName}</span>
                  <span style={{ fontWeight: 700, color: '#094D46' }}>{count} entregas</span>
                </div>
              );
            })}
          </div>
        </div>
      </div>
      <section className="card" aria-label="Participaciones por programa">
        <div className="card-header"><h3 className="card-title" style={{display:"flex",alignItems:"center",gap:".5rem"}}><FolderGit2 size={18} color="var(--color-primary)" /> Vinculaciones activas por programa</h3></div>
        <div className="card-body" style={{display:"flex",flexDirection:"column",gap:".5rem"}}>
          {Object.entries(programsBreakdown).length === 0 && <p style={{color:"var(--text-muted)"}}>No hay vinculaciones activas.</p>}
          {Object.entries(programsBreakdown).map(([name,n])=><div key={name} style={{display:"flex",justifyContent:"space-between",alignItems:"center",gap:"1rem",background:"var(--bg-surface-muted)",border:"1px solid var(--border-subtle)",borderRadius:"var(--radius-sm)",padding:".65rem .85rem"}}><span style={{overflowWrap:"anywhere",fontWeight:600}}>{name}</span><span className="badge badge-primary">{n}</span></div>)}
        </div>
      </section>
    </div>
  );
}
