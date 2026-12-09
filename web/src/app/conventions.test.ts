import { expect, test } from 'vitest';

// Sprawdza reguły z docs/standards/frontend/components.md na kodzie źródłowym (bez renderowania).
const sources = import.meta.glob(['../app/**/*.{ts,tsx}', '../shared/**/*.{ts,tsx}', '../features/**/*.{ts,tsx}'], {
  query: '?raw',
  import: 'default',
  eager: true,
}) as Record<string, string>;
// Vite skraca ścieżki z app/ do „./…”; ujednolicone do ścieżek od src/
const files = Object.entries(sources).map(([path, code]) => ({ path: path.replace(/^\.\//, 'app/').replace(/^\.\.\//, ''), code }));
const components = files.filter(({ path }) => path.endsWith('.tsx') && !path.endsWith('.test.tsx'));

test('file and folder names are kebab-case with a role suffix', () => {
  const wrong = files.map(({ path }) => path).filter((path) => !/^([a-z0-9]+(-[a-z0-9]+)*\/)*[a-z0-9]+(-[a-z0-9]+)*(\.[a-z]+)*\.tsx?$/.test(path));
  expect(wrong).toEqual([]);
});

test('component props are typed with <Name>Props from its own .props.ts', () => {
  // przykład: export function OsrTable({ osr }: OsrTableProps), a OsrTableProps w osr-table.props.ts
  const wrong = components.flatMap(({ path, code }) => {
    const base = path.split('/').at(-1)!.replace(/\.tsx$/, '');
    // export function X(…) i export const X = (…) =>
    return [...code.matchAll(/export (?:function ([A-Z]\w*)|const ([A-Z]\w*) = )\(([^)]*(?:\([^)]*\)[^)]*)*)\)/g)]
      .map(([, fnName, constName, params]) => [fnName ?? constName, params] as const)
      .filter(([name, params]) => params.trim() && !(params.endsWith(`: ${name}Props`) && code.includes(`from './${base}.props'`)))
      .map(([name]) => `${path}: ${name}`);
  });
  expect(wrong).toEqual([]);
});

test('screens use shared Section and Table instead of bare <section> and <table>', () => {
  // shortcut: osr-table.tsx ma własną tabelę HTML (opis w pliku)
  const allowed = ['shared/section/section.tsx', 'features/laws/osr-table/osr-table.tsx'];
  const wrong = components
    .filter(({ path, code }) => !allowed.includes(path) && /<(section|table)[\s>]/.test(code))
    .map(({ path }) => path);
  expect(wrong).toEqual([]);
});
