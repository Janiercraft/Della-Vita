









export function normalizeText(str = '') {
  if (!str) return '';
  return str
    .toString()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim();
}







export function textMatches(target = '', term = '') {
  const normTarget = normalizeText(target);
  const normTerm = normalizeText(term);
  if (!normTerm) return true;
  return normTarget.includes(normTerm);
}
