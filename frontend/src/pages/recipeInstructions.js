function cleanStep(step) {
  return step
    .replace(/\s+/g, ' ')
    .trim()
    .replace(/^[•●▪◦*-]\s*/, '')
    .replace(/^\d+[.)]\s*/, '');
}

function splitSentences(text) {
  return text
    .split(/\r?\n/)
    .flatMap((line) => line.split(/(?<=[\p{L}][.!?])\s*(?=\p{Lu})/u))
    .map(cleanStep)
    .filter(Boolean);
}

export function parseInstructions(instructions) {
  if (!instructions) {
    return [];
  }

  if (!/[<][a-z/][^>]*>/i.test(instructions)) {
    return splitSentences(instructions);
  }

  const parsedDocument = new DOMParser().parseFromString(instructions, 'text/html');
  parsedDocument.querySelectorAll('br').forEach((lineBreak) => {
    lineBreak.replaceWith(parsedDocument.createTextNode('\n'));
  });
  const listItems = Array.from(parsedDocument.querySelectorAll('ol, ul'))
    .flatMap((list) => Array.from(list.children)
      .filter((item) => item.tagName === 'LI'))
    .map((item) => cleanStep(item.textContent))
    .filter(Boolean);

  if (listItems.length > 0) {
    return listItems;
  }

  const paragraphs = Array.from(parsedDocument.querySelectorAll('p'))
    .map((paragraph) => paragraph.textContent)
    .flatMap(splitSentences);

  if (paragraphs.length > 0) {
    return paragraphs;
  }

  const bodyText = Array.from(parsedDocument.body.childNodes)
    .map((node) => node.textContent)
    .join(' ');
  return splitSentences(bodyText || instructions);
}
