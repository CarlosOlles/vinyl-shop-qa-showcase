/**
 * Brings the shopper back to the place in the catalogue where they left it, after Back or
 * a reload loads the page again.
 *
 * The browser does this itself only while the page loads, and here the list arrives later:
 * the place does not exist yet, and the browser gives up at the top. So the page keeps the
 * position and scrolls when the records are there. When the browser restores the whole page
 * from its memory (back/forward cache), nothing here runs and its own position stays.
 */

const KEY_PREFIX = 'vinyl-shop.cataloguePosition.';

export interface CataloguePosition {
  /** The page starts waiting for the records. */
  waiting: () => void;
  /** The records are on the page. The first time, it returns to the kept position. */
  arrived: () => void;
}

export function cataloguePosition(): CataloguePosition {
  // Otherwise the browser could move the page too, and that would look like the shopper.
  // https://developer.mozilla.org/en-US/docs/Web/API/History/scrollRestoration
  history.scrollRestoration = 'manual';
  const key = KEY_PREFIX + visitId();
  let hasArrived = false;
  let waitingAt = 0;

  // `pagehide` and not `unload`, which would keep the page out of the browser's memory.
  // https://developer.mozilla.org/en-US/docs/Web/API/Window/pagehide_event
  window.addEventListener('pagehide', () => {
    // Without the records, the position is one of the short page, not a place in the list.
    if (hasArrived) keep(key, window.scrollY);
  });

  return {
    waiting() {
      waitingAt = window.scrollY;
    },
    arrived() {
      hasArrived = true;
      const kept = keptPosition(key);
      if (kept !== null && window.scrollY === waitingAt && !isControlFocused()) {
        window.scrollTo(0, kept);
      }
    },
  };
}

/**
 * Identifies this visit to the page. It is stored in the entry of the browser's history,
 * which Back and a reload bring back and a link to the same address does not.
 * https://developer.mozilla.org/en-US/docs/Web/API/History/state
 */
function visitId(): string {
  const state: unknown = history.state;
  if (typeof state === 'string') return state;
  // Not `randomUUID`, which only exists on HTTPS and localhost.
  const id = crypto.getRandomValues(new Uint32Array(2)).join('-');
  history.replaceState(id, '');
  return id;
}

/** Whether the shopper is using the form or a link, which must not go out of view. */
function isControlFocused(): boolean {
  return document.activeElement?.matches('a, button, input, select') ?? false;
}

// Merely reading `sessionStorage` throws when the browser blocks it. The catalogue works
// without the position, so it then starts at the top.
function keep(key: string, position: number): void {
  try {
    sessionStorage.setItem(key, String(position));
  } catch {
    // Nothing to recover: see above.
  }
}

function keptPosition(key: string): number | null {
  try {
    const kept = sessionStorage.getItem(key);
    return kept === null ? null : Number(kept);
  } catch {
    return null;
  }
}
