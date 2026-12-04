<script lang="ts">
  import Spinner from '../common/components/BichoSpinner.svelte';
  const signIn = import('./SignIn.svelte');
  document.title = 'Iniciar sesión | Bicho Technologies';
</script>

<main>
  <a class="back" href="./">← Volver a Bicho Technologies</a>
  <div class="workspace">
    {#await signIn}
      <Spinner size={96} mensaje="Cargando inicio de sesión…" />
    {:then { default: SignIn }}
      <SignIn />
    {:catch}
      <div role="alert">
        <h1>No se pudo cargar el acceso</h1>
        <a href="?acceso">Volver a intentar</a>
      </div>
    {/await}
  </div>
</main>

<style>
  main { min-height: 100svh; max-width: 1120px; margin: auto; padding: 20px 16px; display: grid; grid-template-rows: auto 1fr; }
  .back { justify-self: start; color: var(--accent-mint); text-decoration: none; padding: 5px 9px; border: 1px solid var(--border-subtle); border-radius: 8px; }
  .back:hover { text-decoration: underline; }
  .workspace { display: grid; place-items: center; width: min(100%, 450px); margin: auto; padding: 20px 0 32px; }
  .workspace :global(.computer) { width: 100%; }
  .workspace:has(:global(.admin-shell)) { width: 100%; place-items: stretch; align-self: start; margin-block: 0; }
  main:has(:global(.admin-shell)) { max-width: 1560px; }
  .workspace a { color: var(--accent-mint); }
  :global(:focus-visible) { outline: 2px solid var(--accent-cyan); outline-offset: 3px; }
</style>
