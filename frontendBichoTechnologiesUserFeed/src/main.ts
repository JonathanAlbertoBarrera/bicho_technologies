import { mount } from 'svelte';
import '@fontsource/patrick-hand';
import './app.css';
import { appPath } from './lib/appPath';

const params = new URLSearchParams(location.search);
if (params.has('acceso')) {
  params.delete('acceso');
  const search = params.toString();
  history.replaceState(null, '', appPath('/acceso') + (search ? '?' + search : '') + location.hash);
}

const { default: Page } = params.has('componentes')
  ? await import('./ComponentShowcase.svelte')
  : [appPath('/acceso'), appPath('/acceso/')].includes(location.pathname)
    ? await import('./lib/auth/SignInPage.svelte')
    : await import('./App.svelte');

mount(Page, { target: document.getElementById('app')! });
