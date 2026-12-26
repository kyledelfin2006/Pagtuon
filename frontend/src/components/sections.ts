/** The id of a lesson section, so that the list of sections can link to it. */
export function sectionId(title: string) {
  return `section-${title.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`
}

/** The titles of the sections of a lesson, in order. A "##" line inside a code block is not a title. */
export function sectionTitles(markdown: string) {
  const text = markdown.replace(/^```[\s\S]*?^```/gm, '')
  return [...text.matchAll(/^## +(.+?)\s*$/gm)].map((match) => match[1]!.replace(/[`*]/g, ''))
}
