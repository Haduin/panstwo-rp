// Własny motyw astryx z propozycji A (docs/design/propozycja-a/tokeny.css).
// Szkielet z `astryx theme template`; po każdej zmianie: `pnpm theme:build`.
// Krotka [jasny, ciemny] kompiluje się do light-dark().
import { defineTheme } from '@astryxdesign/core/theme';

type Pair = [light: string, dark: string];

const bg: Pair = ['#ffffff', '#0f1318'];
const surface: Pair = ['#f4f5f7', '#1a2029'];
const text: Pair = ['#16181d', '#eef1f5'];
const text2: Pair = ['#4a5260', '#b4bcc8'];
const accent: Pair = ['#1a4d8f', '#8db8f0'];
const border: Pair = ['#a9b0bb', '#4a5463'];
const success: Pair = ['#276b3c', '#7fcf98'];
const warning: Pair = ['#8a5a00', '#f0b44c'];
const error: Pair = ['#b0261c', '#ff8a80'];
const on: Pair = ['#ffffff', '#0f1318']; // tekst na pełnym wypełnieniu statusu lub akcentu

export const panstwoRpTheme = defineTheme({
  name: 'panstwo-rp',

  // jeden krój, tekst bazowy 19 px
  typography: {
    scale: { base: 19, ratio: 1.2 },
    body: { family: 'Source Sans 3', fallbacks: 'system-ui, sans-serif' },
    heading: { weight: 'bold', weights: { 1: 'bold', 2: 'bold', 3: 'semibold' } },
  },
  // ostre krawędzie
  radius: { base: 0, multiplier: 0 },

  tokens: {
    '--color-accent': accent,
    '--color-on-accent': on,
    '--color-text-accent': accent,
    '--color-icon-accent': accent,

    '--color-background-body': bg,
    '--color-background-surface': bg,
    '--color-background-card': bg,
    '--color-background-popover': bg,
    '--color-background-muted': surface,

    '--color-text-primary': text,
    '--color-text-secondary': text2,
    '--color-icon-primary': text,
    '--color-icon-secondary': text2,

    '--color-border': border,
    '--color-border-emphasized': border,
    '--color-border-control': text2,

    '--color-info': accent,
    '--color-on-info': on,
    '--color-text-info': accent,
    '--color-success': success,
    '--color-on-success': on,
    '--color-text-success': success,
    '--color-warning': warning,
    '--color-on-warning': on,
    '--color-text-warning': warning,
    '--color-error': error,
    '--color-on-error': on,
    '--color-text-error': error,

    // żółty tylko do fokusu; ciemny pierścień dokłada src/app/app.css
    '--focus-outline-color': '#f2b705',
    '--focus-outline-width': '3px',
    '--focus-outline-offset': '0px',

    // brak cieni, hierarchię budują obramowania
    '--shadow-low': 'none',
    '--shadow-med': 'none',
    '--shadow-high': 'none',

    '--text-body-size': '19px',
    '--text-body-leading': '1.45',
    '--text-supporting-size': '16px',
    '--text-label-size': '16px',
    '--text-heading-1-size': '40px',
    '--text-heading-1-leading': '1.1',
    '--text-heading-2-size': '30px',
    '--text-heading-2-leading': '1.2',
    '--text-heading-3-size': '21px',
    '--text-display-1-size': '44px',
    '--size-element-lg': '44px',
  },

  // tokeny propozycji A bez odpowiednika w astryx: dla własnych komponentów (graf etapów, OSR, AI, wykresy)
  localTokens: {
    '--prp-accent-strong': ['#0e2f5a', '#0a1626'],
    '--prp-accent-bar': '#1a4d8f',
    '--prp-focus-ring': '#16181d', // ciemny pierścień fokusu w obu trybach (tokeny.css)
    '--prp-forecast': warning,
    '--prp-forecast-bg': ['#fffaf0', '#2a2214'],
    '--prp-ai': ['#5b3f99', '#c4b0f2'],
    '--prp-ai-bg': ['#f6f3fb', '#211b2e'],
    '--prp-chart-1': ['#1a4d8f', '#8db8f0'], // ciemny: kroki akcentu i ostrzeżenia z tokeny.css, rozróżnialne przy daltonizmie
    '--prp-chart-1-plan': ['#dfe7f2', '#1f3350'],
    '--prp-chart-2': ['#b86200', '#f0b44c'],
    '--prp-chart-2-plan': ['#f6e3cc', '#3a2a12'],
    '--prp-chart-3': '#3d8fc9',
    '--prp-chart-3-plan': '#dcebf6',
    '--prp-chart-4': '#a2467f',
    '--prp-chart-4-plan': '#f2dfea',
    '--prp-chart-5': '#6b7480',
    '--prp-chart-5-plan': '#e6e8ec',
    '--prp-vote-for': '#1a4d8f',
    '--prp-vote-against': '#c2580a',
    '--prp-vote-abstain': '#c7ccd4',
    '--prp-font-size-caption': '14px',
    '--prp-font-size-title-sm': '20px', // tytuł aktu prawnego na liście
    '--prp-font-size-figure': '32px', // liczby głosów
    '--prp-content-max': '1120px',
    // pasek nagłówka i treść zaczynają się na tej samej krawędzi
    '--prp-page-inset': 'max(var(--spacing-4), calc((100% - var(--prp-content-max)) / 2 + var(--spacing-6)))',
  },

  components: {
    // nagłówek: granatowy pas z paskiem akcentu 8 px u dołu, w obu trybach
    'top-nav': {
      base: {
        backgroundColor: 'var(--prp-accent-strong)',
        borderBlockEnd: '8px solid var(--prp-accent-bar)',
        paddingInline: 'var(--prp-page-inset)',
        paddingBlock: 'var(--spacing-3)',
      },
    },
    'top-nav-heading': {
      // nazwa serwisu to wewnętrzny element w kolorze --color-text-primary
      base: {
        color: 'var(--color-on-dark)',
        '--color-text-primary': 'var(--color-on-dark)',
        fontSize: 'var(--font-size-2xl)',
        fontWeight: 'var(--font-weight-bold)',
        minHeight: 'var(--size-element-lg)',
      },
    },
    'top-nav-item': {
      base: {
        color: 'var(--color-on-dark)',
        backgroundColor: 'transparent',
        fontSize: 'var(--text-body-size)',
        fontWeight: 'var(--font-weight-semibold)',
        textDecorationLine: 'underline',
        textUnderlineOffset: '8px',
        minHeight: 'var(--size-element-lg)', // cel dotykowy 44 px (--prp-touch-target)
        ':hover': { backgroundColor: 'transparent', color: 'var(--color-on-dark)', textDecorationThickness: '3px' },
      },
      selected: { backgroundColor: 'transparent', textDecorationThickness: '4px' },
    },
    link: {
      base: {
        textDecorationLine: 'underline',
        textUnderlineOffset: '3px',
        ':hover': { textDecorationThickness: '3px' },
      },
    },
    badge: {
      base: { borderRadius: '0', fontWeight: 'var(--font-weight-bold)', letterSpacing: '0.04em' },
    },
    // stan pusty jak kafel z propozycji A: do lewej, ramka 2 px, bez tła
    'empty-state': {
      base: {
        alignItems: 'flex-start',
        textAlign: 'start',
        border: '2px solid var(--color-border)',
        padding: 'var(--spacing-6)',
      },
    },
    // komunikat jak w makiecie budżetu: ramka 2 px, szare tło, tekst bazowy
    'banner-frame': { base: { border: '2px solid var(--color-text-primary)' } },
    banner: {
      base: { fontSize: 'var(--text-body-size)' },
      'status:info': { backgroundColor: 'var(--color-background-muted)', color: 'var(--color-text-primary)' },
    },
    // bez cieni (propozycja A) popover odcina się od treści ramką jak komunikat
    popover: { base: { border: '2px solid var(--color-text-primary)' } },
    'empty-state-title':{ base: { alignSelf: 'flex-start', textAlign: 'start' } },
    'empty-state-description': { base: { alignSelf: 'flex-start', textAlign: 'start' } },
  },
});
