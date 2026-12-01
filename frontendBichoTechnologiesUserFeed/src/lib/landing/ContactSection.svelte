<script lang="ts">
  import { whenVisible } from './when-visible';
</script>

<section aria-labelledby="contacto" class="contact" use:whenVisible>
  <div>
    <h2 id="contacto">Contacto</h2>
    <p>Cuéntanos qué quieres descubrir sobre tu negocio.</p>
  </div>
  <a href="mailto:barrerajonathan866@gmail.com">
    <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="3"/><path d="m4 7 8 6 8-6"/></svg>
    <span>barrerajonathan866@gmail.com</span>
  </a>
</section>

<style>
  .contact { display: flex; align-items: center; justify-content: space-between; gap: 10px 20px; max-width: 960px; margin: 28px auto 10px; padding: 14px 0; border-block: 1px solid var(--border-subtle); }
  .contact:global([data-visible]) { animation: advance .4s ease-out both; }
  @keyframes advance { from { opacity: 0; transform: translateY(10px); } }
  h2 { color: var(--text-main); font-size: 1.43rem; line-height: 1.1; margin: 0; scroll-margin-top: 15px; }
  p { color: var(--text-muted); font-size: .99rem; margin: 4px 0 0; }
  a { display: inline-flex; align-items: center; gap: 7px; padding: 7px 10px; border-radius: 8px; color: var(--accent-mint); background: var(--bg-sunken); font-size: .96rem; }
  a:hover { text-decoration: underline; }
  a span { overflow-wrap: anywhere; }
  svg { flex: 0 0 20px; fill: none; stroke: currentColor; stroke-width: 1.5; stroke-linejoin: round; }
  @media (max-width: 600px) { .contact { flex-direction: column; text-align: center; } }
  @media (prefers-reduced-motion: reduce) { .contact:global([data-visible]) { animation: none; } }
</style>
