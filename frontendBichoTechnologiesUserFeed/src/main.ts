import { mount } from 'svelte';
import '@fontsource/patrick-hand';
import './app.css';

const params = new URLSearchParams(location.search);
if (params.has('acceso')) {
  params.delete('acceso');
  const search = params.toString();
  history.replaceState(null, '', '/acceso' + (search ? '?' + search : '') + location.hash);
}

const { default: Page } = params.has('componentes')
  ? await import('./ComponentShowcase.svelte')
  : /^\/acceso\/?$/.test(location.pathname)
    ? await import('./lib/auth/SignInPage.svelte')
    : await import('./App.svelte');

mount(Page, { target: document.getElementById('app')! });
