/** Element helpers shared by the page entries, which build their DOM without a framework (D1). */

/** Creates an element with optional text (set with `textContent`, never parsed as HTML) and class. */
export function element<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  text?: string,
  className?: string,
): HTMLElementTagNameMap[K] {
  const node = document.createElement(tag);
  if (text !== undefined) node.textContent = text;
  if (className !== undefined) node.className = className;
  return node;
}

/** Creates a plain link. */
export function link(href: string, text: string): HTMLAnchorElement {
  const anchor = element('a', text);
  anchor.href = href;
  return anchor;
}

/**
 * Moves keyboard focus to a heading. Used when the focused control is about to
 * leave the page: focus would otherwise fall back to the start of the document.
 */
export function focusHeading(heading: HTMLHeadingElement): void {
  heading.tabIndex = -1;
  heading.focus();
}
