import { mount } from 'svelte';
import '@fontsource/patrick-hand';
import './app.css';

const params = new URLSearchParams(location.search);
const { default: Page } = params.has('componentes')
  ? await import('./ComponentShowcase.svelte')
  : params.has('acceso')
    ? await import('./lib/auth/SignInPage.svelte')
    : await import('./App.svelte');

mount(Page, { target: document.getElementById('app')! });
