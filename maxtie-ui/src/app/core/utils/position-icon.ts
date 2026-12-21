export interface PositionIcon {
  name: string;
  /** Empty string = default Material Icons font. */
  fontSet: string;
}

/** Icon per position. `swords` only exists in the Material Symbols font (see index.html). */
export function positionIcon(pos: string): PositionIcon {
  switch (pos) {
    case 'GK':  return { name: 'pan_tool', fontSet: '' };
    case 'DEF': return { name: 'shield', fontSet: '' };
    case 'MID': return { name: 'psychology', fontSet: '' };
    case 'FWD': return { name: 'swords', fontSet: 'material-symbols-outlined' };
    default:    return { name: 'sports', fontSet: '' };
  }
}
