/** Usuário pediu menos animação no sistema? Então as etapas simuladas ficam mais curtas. */
export const prefersReducedMotion = (): boolean => {
  try {
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  } catch {
    return false;
  }
};
