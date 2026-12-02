import React, { useState, useEffect, useCallback, lazy, Suspense } from 'react';
import { AuthProvider } from './core/auth/AuthContext';
import { useAuth } from './core/auth/useAuth';
import { LoginView } from './modules/auth/LoginView';
const BeneficiaryPortalView = lazy(() => import('./modules/citizen/BeneficiaryPortalView').then(m => ({ default: m.BeneficiaryPortalView })));
const AiChatWidget = lazy(() => import('./shared/components/AiChatWidget').then(m => ({ default: m.AiChatWidget })));
import { Sidebar } from './shared/layout/Sidebar';
import { Navbar } from './shared/layout/Navbar';
const BeneficiariesView = lazy(() => import('./modules/beneficiaries/BeneficiariesView').then(m => ({ default: m.BeneficiariesView })));
const ProgramsView = lazy(() => import('./modules/programs/ProgramsView').then(m => ({ default: m.ProgramsView })));
const AttentionsView = lazy(() => import('./modules/attentions/AttentionsView').then(m => ({ default: m.AttentionsView })));
const ReportsView = lazy(() => import('./modules/reports/ReportsView').then(m => ({ default: m.ReportsView })));
const UserManagementView = lazy(() => import('./modules/users/UserManagementView').then(m => ({ default: m.UserManagementView })));
const EventManagementView = lazy(() => import('./modules/events/EventManagementView').then(m => ({ default: m.EventManagementView })));
import { ErrorBoundary } from './shared/components/ErrorBoundary';
import { FeedbackProvider } from './shared/components/FeedbackProvider';
import { ShieldAlert, X } from 'lucide-react';


const ROUTE_CONFIG = {
  '#/login': { tab: 'login', minRole: 'public' },
  '#/beneficiarios': { tab: 'beneficiaries', minRole: 'staff' },
  '#/programas': { tab: 'programs', minRole: 'staff' },
  '#/atenciones': { tab: 'attentions', minRole: 'staff' },
  '#/reportes': { tab: 'reports', minRole: 'staff' },
  '#/usuarios': { tab: 'users', minRole: 'coordinator' },
  '#/eventos': { tab: 'events', minRole: 'coordinator' },
  '#/portal': { tab: 'portal', minRole: 'any' }
};

const TAB_TO_HASH = {
  beneficiaries: '#/beneficiarios',
  programs: '#/programas',
  attentions: '#/atenciones',
  reports: '#/reportes',
  users: '#/usuarios',
  events: '#/eventos',
  portal: '#/portal'
};


function MainLayout() {
  const { role, isAuthenticated } = useAuth();

  const isStaff = role === 'admin' || role === 'coordinador' || role === 'profesional';
  const [activeTab, setActiveTab] = useState(isStaff ? 'beneficiaries' : 'portal');
  const [isOpenMobile, setIsOpenMobile] = useState(false);
  const closeMobile = useCallback(() => setIsOpenMobile(false), []);
  const [securityAlert, setSecurityAlert] = useState(null);


  useEffect(() => {
    const evaluateRouteGuard = () => {
      const rawHash = window.location.hash || '';


      if (!isAuthenticated) {
        if (rawHash && rawHash !== '#/login' && rawHash !== '#/') {

          window.location.hash = '#/login';
        }
        return;
      }



      if (!rawHash || rawHash === '#/' || rawHash === '#/login') {
        const defaultHash = isStaff ? '#/beneficiarios' : '#/portal';
        window.location.hash = defaultHash;
        setActiveTab(isStaff ? 'beneficiaries' : 'portal');
        return;
      }


      const matchedRoute = ROUTE_CONFIG[rawHash];


      if (!matchedRoute) {
        const safeHash = isStaff ? '#/beneficiarios' : '#/portal';
        window.location.hash = safeHash;
        setActiveTab(isStaff ? 'beneficiaries' : 'portal');
        return;
      }


      if (matchedRoute.minRole === 'staff' && !isStaff) {

        window.location.hash = '#/portal';
        setActiveTab('portal');
        setSecurityAlert({
          message: `Acceso restringido a "${rawHash}": Tu perfil no tiene autorización para acceder a módulos administrativos.`,
          timestamp: Date.now()
        });
        setTimeout(() => setSecurityAlert(null), 6000);
        return;
      }


      if (matchedRoute.minRole === 'coordinator' && role !== 'admin' && role !== 'coordinador') {
        window.location.hash = isStaff ? '#/beneficiarios' : '#/portal';
        setActiveTab(isStaff ? 'beneficiaries' : 'portal');
        setSecurityAlert({
          message: 'Acceso restringido: solo Coordinación puede administrar usuarios y asignar roles.',
          timestamp: Date.now()
        });
        setTimeout(() => setSecurityAlert(null), 6000);
        return;
      }


      setActiveTab(matchedRoute.tab);
    };


    evaluateRouteGuard();
    window.addEventListener('hashchange', evaluateRouteGuard);
    return () => window.removeEventListener('hashchange', evaluateRouteGuard);
  }, [isAuthenticated, role, isStaff]);


  const handleSelectTab = (tabId) => {
    setActiveTab(tabId);
    if (TAB_TO_HASH[tabId]) {
      window.location.hash = TAB_TO_HASH[tabId];
    }
  };


  if (!isAuthenticated) {
    return <LoginView />;
  }

  const getTabTitle = () => {
    if (role === 'usuario') {
      return 'Portal de Autogestión del Beneficiario';
    }
    switch (activeTab) {
      case 'beneficiaries':
        return 'Beneficiarios y Familias';
      case 'programs':
        return 'Programas y Participación';
      case 'attentions':
        return 'Atención y Seguimiento';
      case 'reports':
        return 'Consultas y Ficha 360°';
      case 'users':
        return 'Usuarios, Roles y Accesos';
      case 'events':
        return 'Eventos y Actividades';
      default:
        return 'Beneficiarios y Familias';
    }
  };

  return (
    <div className={`app-container ${!isStaff ? 'portal-home-mode' : ''}`}>

      {isStaff && (
        <Sidebar
          activeTab={activeTab}
          onSelectTab={handleSelectTab}
          isOpenMobile={isOpenMobile}
          onCloseMobile={closeMobile}
        />
      )}


      <div className={`main-content ${!isStaff ? 'portal-main-full' : ''}`}>
        <Navbar
          onOpenMobileSidebar={() => setIsOpenMobile(true)}
          activeTabName={getTabTitle()}
          isOpenMobile={isOpenMobile}
        />


        {securityAlert && (
          <div
            style={{
              backgroundColor: '#FEF2F2',
              borderBottom: '1.5px solid #F87171',
              color: '#991B1B',
              padding: '0.65rem 1.5rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              fontSize: '0.82rem',
              fontWeight: 600,
              zIndex: 950,
              position: 'sticky',
              top: '72px',
              boxShadow: '0 2px 8px rgba(153, 27, 27, 0.1)'
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.55rem' }}>
              <ShieldAlert size={16} />
              <span>{securityAlert.message}</span>
            </div>
            <button
              onClick={() => setSecurityAlert(null)}
              style={{
                background: 'none',
                border: 'none',
                cursor: 'pointer',
                color: '#991B1B',
                fontWeight: 800,
                fontSize: '0.9rem'
              }}
              title="Cerrar alerta"
            >
              <X size={15} />
            </button>
          </div>
        )}


        <main className={role === 'usuario' ? "page-wrapper portal-page-wrapper" : "page-wrapper"}>
          <ErrorBoundary key={`${role}-${activeTab}`}>
            <Suspense fallback={<div role="status" style={{padding:'1.5rem'}}>Cargando módulo…</div>}>
            {role === 'usuario' ? (
              <BeneficiaryPortalView />
            ) : (
              <>
                {activeTab === 'beneficiaries' && <BeneficiariesView />}
                {activeTab === 'programs' && <ProgramsView />}
                {activeTab === 'attentions' && <AttentionsView />}
                {activeTab === 'reports' && <ReportsView />}
                {activeTab === 'users' && (role === 'admin' || role === 'coordinador') && <UserManagementView />}
                {activeTab === 'events' && (role === 'admin' || role === 'coordinador') && <EventManagementView />}
              </>
            )}
            </Suspense>
          </ErrorBoundary>
        </main>
      </div>


      <ErrorBoundary><Suspense fallback={null}><AiChatWidget /></Suspense></ErrorBoundary>
    </div>
  );
}

export function App() {
  return (
    <FeedbackProvider>
      <AuthProvider>
        <MainLayout />
      </AuthProvider>
    </FeedbackProvider>
  );
}

export default App;
