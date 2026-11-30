<script lang="ts">
  import { tick } from 'svelte';
  import logo from '../../assets/logoBicho_Tec.webp';

  let recovery = $state(false);
  let email = $state('');
  let notice = $state('');
  let heading: HTMLHeadingElement;

  async function changeView(next: boolean) {
    recovery = next;
    notice = '';
    await tick();
    heading.focus();
  }

  function submit(event: SubmitEvent) {
    event.preventDefault();
    notice = recovery
      ? 'El envío de correos de recuperación está pendiente de conectar.'
      : 'El acceso con correo y contraseña está pendiente de conectar.';
  }
</script>

<div class="computer">
  <div class="bezel">
    <div class="screen">
      <header>
        <img src={logo} alt="" width="36" height="36" />
        <span>Bicho Technologies</span>
      </header>
      <h1 id="acceso-titulo" tabindex="-1" bind:this={heading}>
        {recovery ? 'Recuperar contraseña' : 'Iniciar sesión'}
      </h1>
      <form onsubmit={submit}>
        <label>Correo electrónico
          <input type="email" name="email" autocomplete="email" placeholder="tu@negocio.com" bind:value={email} required />
        </label>
        {#if !recovery}
          <label>Contraseña
            <input type="password" name="password" autocomplete="current-password" required />
          </label>
        {/if}
        <button class="primary" type="submit">{recovery ? 'Solicitar enlace' : 'Entrar'} <span aria-hidden="true">→</span></button>
      </form>

      {#if recovery}
        <button class="text-button" type="button" onclick={() => changeView(false)}>← Volver a iniciar sesión</button>
      {:else}
        <button class="text-button" type="button" onclick={() => changeView(true)}>Olvidé mi contraseña</button>
        <button type="button" class="google" onclick={() => (notice = 'El inicio de sesión con Google está pendiente de conectar.')}>
          <svg viewBox="0 0 24 24" width="19" height="19" aria-hidden="true">
            <path fill="#4285f4" d="M22 12.2c0-.7-.1-1.4-.2-2.1H12v4h5.6a4.8 4.8 0 0 1-2.1 3.2v2.6h3.4c2-1.8 3.1-4.5 3.1-7.7z"/>
            <path fill="#34a853" d="M12 22c2.8 0 5.1-.9 6.9-2.5l-3.4-2.6c-1 .7-2.2 1-3.5 1a6 6 0 0 1-5.6-4.1H2.9v2.7A10 10 0 0 0 12 22z"/>
            <path fill="#fbbc05" d="M6.4 13.8a6 6 0 0 1 0-3.6V7.5H2.9a10 10 0 0 0 0 9z"/>
            <path fill="#ea4335" d="M12 6.1c1.6 0 3 .5 4 1.6l3-2.9A10 10 0 0 0 2.9 7.5l3.5 2.7A6 6 0 0 1 12 6.1z"/>
          </svg>
          Continuar con Google
        </button>
      {/if}
      {#if notice}<p class="notice" role="status">{notice}</p>{/if}
    </div>
    <div class="monitor-base" aria-hidden="true"><span></span></div>
  </div>
  <div class="stand" aria-hidden="true"></div>
</div>

<style>
  .computer { color: var(--text-main); }
  .bezel { padding: 13px 13px 0; border: 1px solid #6091a1; border-radius: 23px 23px 17px 17px; background: linear-gradient(145deg,#42657c,#253d56 70%); box-shadow: 0 5px 0 #152d42, 4px 5px 0 #091726; }
  .screen { padding: clamp(16px, 4vw, 26px); border: 1px solid #081b2e; border-radius: 13px; background: radial-gradient(ellipse at top,#193d5a,#091726 76%); box-shadow: inset 0 0 14px #050f1a, 0 1px 0 #527187; }
  header { display: flex; justify-content: center; align-items: center; gap: 7px; color: var(--accent-mint); }
  header img { object-fit: contain; border-radius: 7px; }
  h1 { text-align: center; color: var(--text-main); font-size: clamp(1.7rem, 6vw, 2.2rem); line-height: 1.05; margin: 7px 0 16px; }
  form { display: grid; gap: 9px; }
  label { display: grid; gap: 3px; color: var(--text-muted); font-size: 1rem; }
  input { min-height: 43px; padding: 7px 10px; width: 100%; border: 1px solid var(--border-subtle); border-radius: 7px; color: var(--text-main); background: #0d2238; font-size: 1rem; }
  input::placeholder { color: #a5b6c7; }
  button { min-height: 42px; cursor: pointer; font-size: 1rem; }
  .primary { display: flex; align-items: center; justify-content: space-between; border: 0; border-radius: 7px; background: var(--accent-mint); padding: 7px 12px; color: var(--bg-sunken); margin-top: 4px; }
  .text-button { display: block; margin: 2px auto; border: 0; background: transparent; color: var(--accent-cyan); }
  .text-button:hover { text-decoration: underline; }
  .google { display: flex; align-items: center; justify-content: center; gap: 8px; width: 100%; border: 1px solid #7f9ab1; border-radius: 7px; background: #f7fafc; color: #11283b; padding: 6px 10px; }
  .notice { color: var(--highlight-yellow); margin: 8px 0 0; font-size: .93rem; }
  .monitor-base { height: 27px; display: flex; align-items: center; justify-content: end; padding-right: 8px; }
  .monitor-base span { height: 5px; width: 13px; border-radius: 3px; background: var(--accent-mint); box-shadow: 0 0 7px #6ae5c97a; }
  .stand { height: 17px; width: 38%; margin: 5px auto 2px; border: 1px solid #567b8f; border-radius: 0 0 9px 9px; background: linear-gradient(#375972,#203b53); }
  @media (max-height: 620px) { .screen { padding-block: 12px; } h1 { margin-bottom: 9px; } .stand { height: 10px; } }
</style>
