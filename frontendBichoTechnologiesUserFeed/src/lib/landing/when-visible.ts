export function whenVisible(node: HTMLElement, show?: () => void) {
  function reveal() {
    node.dataset.visible = '';
    show?.();
  }

  if (!('IntersectionObserver' in window)) {
    reveal();
    return;
  }

  const observer = new IntersectionObserver(([entry]) => {
    if (entry.isIntersecting) {
      reveal();
      observer.disconnect();
    }
  }, { rootMargin: '0px 0px -24px 0px' });

  observer.observe(node);
  return { destroy: () => observer.disconnect() };
}
