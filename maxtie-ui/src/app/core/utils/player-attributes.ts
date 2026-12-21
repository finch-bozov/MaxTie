/** Rateable player attributes (1..20), mirroring the backend PlayerAttribute enum. */
export const ATTRIBUTE_MIN = 1;
export const ATTRIBUTE_MAX = 20;

export interface AttributeDef { key: string; label: string; }
export interface AttributeGroupDef { category: string; attributes: AttributeDef[]; }

export const ATTRIBUTE_GROUPS: AttributeGroupDef[] = [
  { category: 'Technical', attributes: [
    { key: 'CROSSING', label: 'Crossing' },
    { key: 'DRIBBLING', label: 'Dribbling' },
    { key: 'FINISHING', label: 'Finishing' },
    { key: 'FIRST_TOUCH', label: 'First Touch' },
    { key: 'HEADING', label: 'Heading' },
    { key: 'LONG_SHOTS', label: 'Long Shots' },
    { key: 'PASSING', label: 'Passing' },
    { key: 'TACKLING', label: 'Tackling' },
  ]},
  { category: 'Mental', attributes: [
    { key: 'AGGRESSION', label: 'Aggression' },
    { key: 'ANTICIPATION', label: 'Anticipation' },
    { key: 'COMPOSURE', label: 'Composure' },
    { key: 'DECISIONS', label: 'Decisions' },
    { key: 'FLAIR', label: 'Flair' },
    { key: 'OFF_THE_BALL', label: 'Off the Ball' },
    { key: 'TEAMWORK', label: 'Teamwork' },
    { key: 'VISION', label: 'Vision' },
    { key: 'WORK_RATE', label: 'Work Rate' },
  ]},
  { category: 'Physical', attributes: [
    { key: 'PACE', label: 'Pace' },
    { key: 'STAMINA', label: 'Stamina' },
    { key: 'STRENGTH', label: 'Strength' },
  ]},
  { category: 'Other', attributes: [
    { key: 'GOALKEEPING', label: 'Goalkeeping' },
    { key: 'DEFENDING', label: 'Defending' },
  ]},
];
