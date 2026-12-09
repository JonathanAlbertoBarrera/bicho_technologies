<script lang="ts">
  import { appPath } from '../appPath';
  import { onMount, tick } from 'svelte';
  import logo from '../../assets/logoBicho_Tec.webp';
  import Spinner from '../common/components/BichoSpinner.svelte';
  import ThemePicker from './ThemePicker.svelte';
  import type { Theme } from './theme';
  import AdminWorkspace from './AdminWorkspace.svelte';
  import { canOpenAccess, canOpenCatalog, canOpenCompanies, canOpenSystemCatalogs, canOpenStudies } from './adminNavigation';
  import { AuthError, authControls, authPost, loadProfile, type Profile } from './client';

  let { theme, setTheme }: { theme: Theme; setTheme: (value: Theme) => void } = $props();

  type View = 'login' | 'register' | 'recovery' | 'reset';
  const titles: Record<View, string> = {
    login: 'Iniciar sesión', register: 'Crear cuenta', recovery: 'Recuperar contraseña', reset: 'Restablecer contraseña',
  };
  const actions: Record<View, string> = {
    login: 'Entrar', register: 'Crear cuenta', recovery: 'Solicitar enlace', reset: 'Guardar contraseña',
  };

  const resetToken = new URLSearchParams(location.hash.slice(1)).get('restablecer');
  const googleError = new URLSearchParams(location.search).get('google') === 'error';
  if (resetToken || googleError) history.replaceState(null, '', '/acceso');

  let view = $state<View>(resetToken ? 'reset' : 'login');
  let email = $state('');
  let password = $state('');
  let showPassword = $state(false);
  let notice = $state('');
  let errorMessage = $state('');
  let errorDialog: HTMLDialogElement;
  let invalidField: HTMLInputElement | undefined;
  let pending = $state(true);
  let googleEnabled = $state(false);
  let recoveryEnabled = $state(false);
  let profile = $state<Profile | null>(null);
  let heading = $state<HTMLHeadingElement>();

  onMount(async () => {
    if (googleError) showError('No se pudo iniciar sesión con Google. Si ya tienes una cuenta con ese correo, usa tu contraseña.');
    try {
      const controls = await authControls();
      googleEnabled = controls.googleEnabled;
      recoveryEnabled = controls.recoveryEnabled;
      if (!resetToken) profile = await loadProfile(true);
    } catch {
      notice = 'No se pudo conectar con el servicio de acceso.';
    } finally {
      pending = false;
    }
  });

  async function changeView(next: View, message = '') {
    view = next;
    password = '';
    showPassword = false;
    notice = message;
    await tick();
    heading?.focus();
  }

  function failure(error: unknown) {
    if (!(error instanceof AuthError)) return 'No se pudo conectar con el servicio de acceso.';
    if (error.status === 429) return 'Hay demasiados intentos. Vuelve a probar en unos minutos.';
    if (error.status === 401) return 'El correo o la contraseña no coinciden.';
    if (error.status === 400 && view === 'reset') return 'El enlace es inválido o venció. Solicita uno nuevo.';
    return error.status === 400 ? error.message : 'No se pudo completar la solicitud. Revisa tus datos o vuelve a intentar.';
  }

  function showError(message: string) {
    errorMessage = message;
    if (!errorDialog.open) errorDialog.showModal();
  }

  function invalid(event: Event, field: 'email' | 'password') {
    event.preventDefault();
    if (errorDialog.open) return;
    invalidField = event.currentTarget as HTMLInputElement;
    showError(field === 'email' ? 'Escribe un correo electrónico válido.'
      : invalidField.validity.valueMissing ? 'Escribe tu contraseña.' : 'Revisa la longitud de la contraseña.');
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (pending) return;
    pending = true;
    notice = '';
    try {
      if (view === 'login') {
        await authPost('login', { email: email.trim(), password });
        profile = await loadProfile();
        password = '';
      } else if (view === 'register') {
        await authPost('register', { email: email.trim(), password });
        await changeView('login', 'Puedes iniciar sesión con el correo y la contraseña que registraste.');
      } else if (view === 'recovery') {
        await authPost('recovery', { email: email.trim() });
        notice = 'Si el correo corresponde a una cuenta con contraseña, recibirás un enlace.';
      } else if (resetToken) {
        await authPost('reset', { token: resetToken, password });
        await changeView('login', 'Contraseña actualizada. Ya puedes iniciar sesión.');
      }
    } catch (error) {
      showError(failure(error));
    } finally {
      pending = false;
    }
  }

  async function logout() {
    pending = true;
    notice = '';
    try {
      await authPost('logout');
      profile = null;
      await changeView('login');
    } catch (error) {
      notice = failure(error);
    } finally {
      pending = false;
    }
  }
</script>


{#if profile && (canOpenAccess(profile.permissions) || canOpenCompanies(profile.permissions) || canOpenCatalog(profile.permissions) || canOpenSystemCatalogs(profile.permissions) || canOpenStudies(profile.permissions))}
  <AdminWorkspace {profile} {pending} {logout} {notice} {theme} {setTheme} />
{:else}
<div class="login-layout">
  <div class="login-tools">
    {#if !profile}<a href={appPath('/')}>← Regresar</a>{/if}
    <ThemePicker {theme} onchange={setTheme} />
  </div>
<div class="computer">
  <div class="bezel">
    <div class="screen">
      <header>
        <img src={logo} alt="" width="36" height="36" />
        <span>Bicho Technologies</span>
      </header>
      <h1 id="acceso-titulo" tabindex="-1" bind:this={heading}>{profile ? 'Tu sesión' : titles[view]}</h1>
      {#if pending}<div class="busy"><Spinner size={44} mensaje="Cargando…" /></div>{/if}
      {#if profile}
        <p class="profile">{profile.email}</p>
        <button class="primary full" type="button" disabled={pending} onclick={logout}>Cerrar sesión</button>
      {:else}
      {#if view === 'login' || view === 'register'}
        <div class="google-options">
        <button type="button" class="google" disabled={pending || !googleEnabled} aria-describedby={!pending && !googleEnabled ? 'google-status' : undefined} onclick={() => location.assign(appPath('/oauth2/authorization/google'))}>
          <svg viewBox="0 0 24 24" width="19" height="19" aria-hidden="true">
            <path fill="#4285f4" d="M22 12.2c0-.7-.1-1.4-.2-2.1H12v4h5.6a4.8 4.8 0 0 1-2.1 3.2v2.6h3.4c2-1.8 3.1-4.5 3.1-7.7z"/>
            <path fill="#34a853" d="M12 22c2.8 0 5.1-.9 6.9-2.5l-3.4-2.6c-1 .7-2.2 1-3.5 1a6 6 0 0 1-5.6-4.1H2.9v2.7A10 10 0 0 0 12 22z"/>
            <path fill="#fbbc05" d="M6.4 13.8a6 6 0 0 1 0-3.6V7.5H2.9a10 10 0 0 0 0 9z"/>
            <path fill="#ea4335" d="M12 6.1c1.6 0 3 .5 4 1.6l3-2.9A10 10 0 0 0 2.9 7.5l3.5 2.7A6 6 0 0 1 12 6.1z"/>
          </svg>
          {view === 'register' ? 'Registrarme con Google' : 'Continuar con Google'}
        </button>
      {#if !pending && !googleEnabled}
        <small id="google-status">Google aún no está habilitado.</small>
      {/if}
        </div>
      {/if}
      <form onsubmit={submit}>
        {#if view !== 'reset'}
          <label>Correo electrónico
            <input type="email" name="email" autocomplete="email" placeholder="tu@negocio.com" bind:value={email} maxlength="254" required oninvalid={(event) => invalid(event, 'email')} />
          </label>
        {/if}
        {#if view !== 'recovery'}
          <div>
            <label for="access-password">{view === 'reset' ? 'Nueva contraseña' : 'Contraseña'}</label>
            <div class="password-field">
              <input id="access-password" type={showPassword ? 'text' : 'password'} name="password" autocomplete={view === 'login' ? 'current-password' : 'new-password'} bind:value={password} minlength={view === 'login' ? undefined : 8} maxlength="128" required oninvalid={(event) => invalid(event, 'password')} />
              <button class="password-toggle" type="button" aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'} aria-controls="access-password" onclick={() => (showPassword = !showPassword)}>
                <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M2 12s4-6 10-6 10 6 10 6-4 6-10 6S2 12 2 12Z"/>
                  <circle cx="12" cy="12" r="2.5"/>
                  {#if showPassword}<path d="m3 3 18 18"/>{/if}
                </svg>
              </button>
            </div>
          </div>
          {#if view !== 'login'}<small>Usa al menos 8 caracteres, una mayúscula, una minúscula y un símbolo de !@#%*_+=:.?-</small>{/if}
        {/if}
        <button class="primary" type="submit" disabled={pending || (view === 'recovery' && !recoveryEnabled)}>{actions[view]} <span aria-hidden="true">→</span></button>
      </form>
      {#if view === 'recovery' && !recoveryEnabled && !pending}
        <p class="notice">La recuperación por correo aún no está habilitada.</p>
      {/if}
      {#if view !== 'login'}
        <button class="text-button" type="button" disabled={pending} onclick={() => changeView('login')}>← Volver a iniciar sesión</button>
      {:else}
        <div class="alternatives">
          <button class="text-button" type="button" disabled={pending} onclick={() => changeView('register')}>Registrarme</button>
          <button class="text-button" type="button" disabled={pending} onclick={() => changeView('recovery')}>Olvidé mi contraseña</button>
        </div>
      {/if}

      {/if}
      {#if notice}<p class="notice" role="status">{notice}</p>{/if}
    </div>
    <div class="monitor-base" aria-hidden="true"><span></span></div>
  </div>
  <div class="stand" aria-hidden="true"></div>
</div>
</div>
{/if}

<dialog class="error-dialog" aria-labelledby="access-error-title" aria-describedby="access-error-message" bind:this={errorDialog} onclose={() => {
  invalidField?.focus();
  invalidField = undefined;
}}>
  <header>
    <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
      <circle cx="12" cy="12" r="9"/><path d="M12 7v6m0 2v2"/>
    </svg>
    <h2 id="access-error-title">Revisa tus datos</h2>
  </header>
  <p id="access-error-message">{errorMessage}</p>
  <form method="dialog"><button class="primary">Entendido</button></form>
</dialog>

<style>
  .login-layout { min-height: 100svh; display: grid; place-content: center; grid-template-columns: minmax(0, 450px); gap: 15px; padding: 20px 16px; }
  .login-tools { display: flex; align-items: center; gap: 8px; }
  .login-tools a { color: var(--admin-accent); font-weight: 600; text-decoration: none; }
  .login-tools a:hover { text-decoration: underline; }
  .computer { min-width: 0; color: var(--text-main); }
  .bezel { padding: 13px 13px 0; border: 1px solid #6091a1; border-radius: 23px 23px 17px 17px; background: linear-gradient(145deg, light-dark(#d6e7e9,#42657c), light-dark(#afcbd0,#253d56) 70%); box-shadow: 0 5px 0 light-dark(#91adb6,#152d42); }
  .screen { padding: clamp(16px, 4vw, 26px); border: 1px solid var(--admin-line); border-radius: 13px; background: radial-gradient(ellipse at top,var(--admin-selected),var(--admin-surface) 76%); box-shadow: inset 0 0 14px light-dark(#52718722,#050f1a); }
  header { display: flex; justify-content: center; align-items: center; gap: 7px; color: var(--accent-mint); }
  header img { object-fit: contain; border-radius: 7px; }
  h1 { text-align: center; color: var(--text-main); font-size: clamp(1.7rem, 6vw, 2.2rem); line-height: 1.05; margin: 7px 0 16px; }
  form { display: grid; gap: 9px; }
  label { display: grid; gap: 3px; color: var(--text-muted); font-size: 1rem; }
  input { min-height: 43px; padding: 7px 10px; width: 100%; border: 1px solid var(--admin-line); border-radius: 7px; color: var(--text-main); background: var(--admin-deep); font-size: 1rem; }
  input::placeholder { color: var(--admin-muted); }
  button { min-height: 42px; cursor: pointer; font-size: 1rem; }
  .primary { display: flex; align-items: center; justify-content: space-between; border: 0; border-radius: 7px; background: var(--admin-button); padding: 7px 12px; color: var(--admin-on-button); margin-top: 4px; }
  .text-button { display: block; margin: 2px auto; border: 0; background: transparent; color: var(--accent-cyan); }
  .text-button:hover { text-decoration: underline; }
  .google { display: flex; align-items: center; justify-content: center; gap: 8px; width: 100%; border: 1px solid #7f9ab1; border-radius: 7px; background: #f7fafc; color: #11283b; padding: 6px 10px; }
  .google-options { margin-bottom: 14px; }
  .password-field { position: relative; margin-top: 3px; }
  .password-field input { padding-right: 55px; }
  .password-toggle { position: absolute; display: grid; place-items: center; width: 44px; min-height: 0; top: 1px; right: 1px; bottom: 1px; border: 0; border-left: 1px solid var(--admin-line); border-radius: 0 6px 6px 0; color: var(--accent-cyan); background: var(--admin-selected); }
  .error-dialog { width: min(380px, calc(100% - 28px)); border: 1px solid var(--admin-danger); border-radius: 14px; background: var(--admin-surface); color: var(--text-main); padding: 18px; }
  .error-dialog::backdrop { background: #050e1bc2; }
  .error-dialog header { justify-content: flex-start; color: var(--admin-danger); }
  .error-dialog h2 { color: inherit; margin: 0; font-size: 1.4rem; }
  .error-dialog p { margin: 10px 0; }
  .error-dialog button { justify-content: center; }
  button:disabled { opacity: .6; cursor: default; }
  .alternatives { display: flex; justify-content: space-between; gap: 6px; flex-wrap: wrap; }
  .profile { text-align: center; overflow-wrap: anywhere; }
  .full { width: 100%; }
  .busy { display: grid; justify-items: center; margin: 5px 0; }
  small { color: var(--text-muted); }
  .notice { color: var(--admin-accent); margin: 8px 0 0; font-size: .93rem; }
  .monitor-base { height: 27px; display: flex; align-items: center; justify-content: end; padding-right: 8px; }
  .monitor-base span { height: 5px; width: 13px; border-radius: 3px; background: var(--accent-mint); box-shadow: 0 0 7px #6ae5c97a; }
  .stand { height: 17px; width: 38%; margin: 5px auto 2px; border: 1px solid #567b8f; border-radius: 0 0 9px 9px; background: linear-gradient(light-dark(#afcbd0,#375972),light-dark(#91adb6,#203b53)); }
  @media (max-height: 620px) { .screen { padding-block: 12px; } h1 { margin-bottom: 9px; } .stand { height: 10px; } }
</style>
