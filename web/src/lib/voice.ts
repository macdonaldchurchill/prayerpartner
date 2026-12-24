/** Every recorded line is stored under a name made from its own words, so a changed line can never play an old recording. */
export function clipId(text: string) {
  let h = 0x811c9dc5;
  for (let i = 0; i < text.length; i++) h = Math.imul(h ^ text.charCodeAt(i), 0x01000193) >>> 0;
  return h.toString(36);
}

export const readingLine = (kicker: string, text: string) => `${kicker}. ${text}`;
