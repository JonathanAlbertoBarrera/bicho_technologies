<script lang="ts">
  import { appPath } from '../appPath';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import { readTheme, saveTheme, type Theme } from './theme';
  import './access-theme.css';
  const signIn = import('./SignIn.svelte');
  let theme = $state(readTheme());
  function setTheme(value: Theme) {
    theme = value;
    saveTheme(value);
  }
  document.title = 'Iniciar sesión | Bicho Technologies';
</script>

<main class="access-page" data-theme={theme}>
  {#await signIn}
    <div class="access-loading"><Spinner size={96} mensaje="Cargando inicio de sesión…" /></div>
  {:then { default: SignIn }}
    <SignIn {theme} {setTheme} />
  {:catch}
    <div class="access-loading" role="alert">
      <h1>No se pudo cargar el acceso</h1>
      <a href={appPath('/acceso')}>Volver a intentar</a>
    </div>
  {/await}
</main>

<style>
  .access-loading { min-height: 100svh; display: grid; place-content: center; justify-items: center; padding: 16px; }
  a { color: var(--admin-accent); }
  .access-page :global(:focus-visible) { outline: 2px solid var(--admin-accent); outline-offset: 3px; }
</style>
