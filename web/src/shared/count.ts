const plural = new Intl.PluralRules('pl-PL');

/** Liczebnik z odmianą: „1 akt wykonawczy”, „3 akty wykonawcze”, „5 aktów wykonawczych”. */
export const count = (n: number, forms: Record<'one' | 'few' | 'many', string>) =>
  `${n} ${forms[plural.select(n) as 'one' | 'few' | 'many'] ?? forms.many}`;
