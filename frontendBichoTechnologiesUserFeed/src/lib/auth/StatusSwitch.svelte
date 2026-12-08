<script lang="ts">
  let { active, label, disabled = false, onclick }: {
    active: boolean; label: string; disabled?: boolean; onclick: () => void;
  } = $props();
</script>

<button class="company-switch" type="button" role="switch" aria-checked={active} aria-label={label} {disabled} {onclick}><span></span></button>

<style>
button.company-switch { position: relative; display: inline-flex; align-items: center; width: 44px; height: 44px; flex: none; padding: 0; background: transparent; border: 0; border-radius: 8px; }
.company-switch span { position: relative; width: 39px; height: 23px; border-radius: 20px; background: var(--admin-muted); }
.company-switch span::after { content: ''; position: absolute; width: 15px; height: 15px; background: white; border-radius: 50%; inset: 4px auto auto 4px; transition: transform 140ms ease; }
.company-switch[aria-checked="true"] span { background: var(--admin-button); }
.company-switch[aria-checked="true"] span::after { transform: translateX(16px); background: var(--admin-on-button); }
@media (prefers-reduced-motion: reduce) { .company-switch span::after { transition: none; } }
</style>
