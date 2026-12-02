import React, { useState, useRef } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';

const ORGANIZATIONS = [
  { id: 'coopi', name: 'COOPI', fullName: 'COOPI - Cooperazione Internazionale' },
  { id: 'fadv', name: 'FADV', fullName: "Fondazione L'Albero della Vita" },
  { id: 'hias', name: 'HIAS', fullName: 'HIAS' },
  { id: 'hi', name: 'HI', fullName: 'Humanity & Inclusion' }
];

function CarouselLogoItem({ org, isHovered, onHover, onLeave }) {
  return (
    <div className="carousel-logo-card" onMouseEnter={() => onHover(org)}
      onMouseLeave={onLeave} title={org.fullName}
      style={{ display: 'inline-flex', alignItems: 'center', flexShrink: 0,
        padding: '0.5rem 1.15rem', margin: '0 0.5rem', borderRadius: '10px',
        background: isHovered ? '#235b53' : '#12443e', color: '#fff',
        fontWeight: 600, fontSize: '0.9rem', letterSpacing: '0.03em' }}>
      {org.name}
    </div>
  );
}

export default function InteractiveLogoCarousel({ style }) {
  const [activeOrg, setActiveOrg] = useState(null);
  const [isPaused, setIsPaused] = useState(false);
  const trackRef = useRef(null);
  const isDragging = useRef(false);
  const startX = useRef(0);
  const scrollLeft = useRef(0);


  const duplicatedLogos = [...ORGANIZATIONS, ...ORGANIZATIONS, ...ORGANIZATIONS];

  const handleMouseDown = (e) => {
    isDragging.current = true;
    setIsPaused(true);
    startX.current = e.pageX - trackRef.current.offsetLeft;
    scrollLeft.current = trackRef.current.scrollLeft;
  };

  const handleMouseMove = (e) => {
    if (!isDragging.current) return;
    e.preventDefault();
    const x = e.pageX - trackRef.current.offsetLeft;
    const walk = (x - startX.current) * 1.5;
    trackRef.current.scrollLeft = scrollLeft.current - walk;
  };

  const handleMouseUpOrLeave = () => {
    isDragging.current = false;
  };

  const handleScrollManual = (direction) => {
    if (!trackRef.current) return;
    const scrollAmount = direction === 'left' ? -140 : 140;
    trackRef.current.scrollBy({
      left: scrollAmount,
      behavior: 'smooth'
    });
  };

  return (
    <div style={{ position: 'relative', width: '100%', maxWidth: '440px', margin: '0 auto', ...style }}>
      <style>{`
        @keyframes infiniteLogoScroll {
          0% {
            transform: translateX(0);
          }
          100% {
            transform: translateX(calc(-100% / 3));
          }
        }

        .logo-carousel-container {
          position: relative;
          display: flex;
          align-items: center;
          background: #072C27;
          border: 1px solid rgba(255, 255, 255, 0.12);
          border-radius: 14px;
          padding: 0.45rem 0.6rem;
          box-shadow: 0 4px 18px rgba(0, 0, 0, 0.2), inset 0 1px 0 rgba(255, 255, 255, 0.08);
          overflow: hidden;
        }

        .logo-carousel-fade-left {
          position: absolute;
          left: 0;
          top: 0;
          bottom: 0;
          width: 36px;
          background: linear-gradient(to right, #072C27 20%, transparent 100%);
          z-index: 3;
          pointer-events: none;
        }

        .logo-carousel-fade-right {
          position: absolute;
          right: 0;
          top: 0;
          bottom: 0;
          width: 36px;
          background: linear-gradient(to left, #072C27 20%, transparent 100%);
          z-index: 3;
          pointer-events: none;
        }

        .logo-carousel-viewport {
          display: flex;
          overflow-x: hidden;
          width: 100%;
          cursor: grab;
          user-select: none;
          scrollbar-width: none;
          -ms-overflow-style: none;
        }

        .logo-carousel-viewport::-webkit-scrollbar {
          display: none;
        }

        .logo-carousel-viewport:active {
          cursor: grabbing;
        }

        .logo-carousel-track {
          display: flex;
          align-items: center;
          width: max-content;
          animation: infiniteLogoScroll 18s linear infinite;
        }

        .logo-carousel-container:hover .logo-carousel-track,
        .logo-carousel-track.paused,
        .logo-carousel-container:focus-within .logo-carousel-track {
          animation-play-state: paused !important;
        }

        .logo-carousel-nav-btn {
          position: absolute;
          top: 50%;
          transform: translateY(-50%);
          width: 26px;
          height: 26px;
          border-radius: 50%;
          background: rgba(7, 44, 39, 0.85);
          backdrop-filter: blur(4px);
          border: 1px solid rgba(255, 255, 255, 0.25);
          color: #E2EFEA;
          display: flex;
          align-items: center;
          justify-content: center;
          cursor: pointer;
          z-index: 5;
          opacity: 0;
          transition: all 0.2s ease;
          padding: 0;
        }

        .logo-carousel-container:hover .logo-carousel-nav-btn,
        .logo-carousel-nav-btn:focus-visible {
          opacity: 0.9;
        }

        .logo-carousel-nav-btn:hover {
          opacity: 1 !important;
          background: #0F5349;
          color: #FFFFFF;
          transform: translateY(-50%) scale(1.1);
        }

        @media (prefers-reduced-motion: reduce) {
          .logo-carousel-track { animation: none; }
        }

        .logo-carousel-nav-btn.prev {
          left: 6px;
        }

        .logo-carousel-nav-btn.next {
          right: 6px;
        }
      `}</style>


      <div
        className="logo-carousel-container"
        onMouseEnter={() => setIsPaused(true)}
        onMouseLeave={() => {
          setIsPaused(false);
          setActiveOrg(null);
        }}
      >

        <button
          type="button"
          className="logo-carousel-nav-btn prev"
          onClick={() => handleScrollManual('left')}
          title="Ver logos anteriores"
          aria-label="Anterior"
        >
          <ChevronLeft size={16} strokeWidth={2.5} />
        </button>


        <div className="logo-carousel-fade-left" />
        <div className="logo-carousel-fade-right" />


        <div
          className="logo-carousel-viewport"
          ref={trackRef}
          onMouseDown={handleMouseDown}
          onMouseMove={handleMouseMove}
          onMouseUp={handleMouseUpOrLeave}
        >
          <div className={`logo-carousel-track ${isPaused ? 'paused' : ''}`}>
            {duplicatedLogos.map((org, index) => (
              <CarouselLogoItem
                key={`${org.id}-${index}`}
                org={org}
                isHovered={activeOrg?.id === org.id}
                onHover={(selected) => setActiveOrg(selected)}
                onLeave={() => setActiveOrg(null)}
              />
            ))}
          </div>
        </div>


        <button
          type="button"
          className="logo-carousel-nav-btn next"
          onClick={() => handleScrollManual('right')}
          title="Ver siguientes logos"
          aria-label="Siguiente"
        >
          <ChevronRight size={16} strokeWidth={2.5} />
        </button>
      </div>


      <div
        style={{
          minHeight: '18px',
          marginTop: '0.4rem',
          fontSize: '0.73rem',
          color: activeOrg ? '#0D5C53' : '#7B948F',
          fontWeight: activeOrg ? 700 : 500,
          textAlign: 'center',
          transition: 'color 0.2s ease',
          letterSpacing: activeOrg ? '0.01em' : 'normal'
        }}
      >
        {activeOrg ? activeOrg.fullName : 'Referencias del caso · Demo no afiliada'}
      </div>
    </div>
  );
}
