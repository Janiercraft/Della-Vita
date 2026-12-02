const organizations = ['COOPI', 'FADV', 'HIAS', 'HI'];
export default function ConsortiumLogos({ style, className } = {}) {
  return (
    <div className={className} aria-label="Organizaciones de referencia del caso"
      style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem', ...style }}>
      {organizations.map(name => (
        <span key={name} style={{ padding: '0.25rem 0.45rem', border: '1px solid #69928a',
          borderRadius: 5, fontSize: '0.75rem', fontWeight: 600, color: '#fff' }}>{name}</span>
      ))}
    </div>
  );
}
