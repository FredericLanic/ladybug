/** L'or de la vie gagnée (maze.theme.new-life-gold). */
export const NEW_LIFE_GOLD = 0xffc424;

/** Une couleur passée à l'or, en gardant sa luminosité relative (ScreenBlockView#toGold). */
export function toGold(color: number): number {
  const red = (color >> 16) & 0xff;
  const green = (color >> 8) & 0xff;
  const blue = color & 0xff;
  const factor = 0.35 + (0.9 * (0.299 * red + 0.587 * green + 0.114 * blue)) / 255;
  const channel = (shift: number) => Math.min(255, Math.round(((NEW_LIFE_GOLD >> shift) & 0xff) * factor)) << shift;
  return channel(16) | channel(8) | channel(0);
}
