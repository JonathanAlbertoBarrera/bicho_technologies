import { mount } from 'svelte'
import '@fontsource/patrick-hand';
import './app.css'

const showcase = new URLSearchParams(location.search).has('componentes');
const { default: App } = showcase ? await import('./ComponentShowcase.svelte') : await import('./App.svelte');
mount(App, { target: document.getElementById('app')! });
