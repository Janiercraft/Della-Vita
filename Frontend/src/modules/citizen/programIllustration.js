const ids = ['prog-humanitarian-01', 'prog-health-01', 'prog-health-02', 'prog-economic-01', 'prog-economic-02'];
const codes = ['PR-HUM-01', 'PR-SAL-01', 'PR-SAL-02', 'PR-ECO-01', 'PR-ECO-02'];

export function programIllustration(id, code) {
  const codeIndex = codes.indexOf(String(code).trim().toUpperCase());
  const canonicalIndex = ids.indexOf(String(id));
  const legacyMatch = /^prog-00([1-5])$/.exec(String(id));
  const index = codeIndex >= 0 ? codeIndex + 1 : canonicalIndex >= 0 ? canonicalIndex + 1 : legacyMatch ? Number(legacyMatch[1]) : 1;
  return `/programs/prog-00${index}.svg`;
}
