const SPELLING: Record<string, string> = { rest: 'REST', api: 'API', apis: 'APIs', http: 'HTTP', sql: 'SQL' }

/** "rest-apis" becomes "REST APIs" and "databases" becomes "Databases". */
export function moduleName(id: string) {
  const text = id.split('-').map((word) => SPELLING[word] ?? word).join(' ')
  return text.charAt(0).toUpperCase() + text.slice(1)
}
