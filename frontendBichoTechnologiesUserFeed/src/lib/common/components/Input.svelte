<script lang="ts">
  interface Props {
    label: string;
    name: string;
    value?: string | number;
    type?: 'text' | 'email' | 'password' | 'number' | 'search';
    placeholder?: string;
    error?: string;
    ayuda?: string;
    required?: boolean;
    disabled?: boolean;
  }

  let {
    label,
    name,
    value = $bindable(''),
    type = 'text',
    placeholder = '',
    error = '',
    ayuda = '',
    required = false,
    disabled = false
  }: Props = $props();
</script>

<div class="campo-grupo">
  <label for={name}>
    {label}
    {#if required}
      <span class="requerido" aria-hidden="true">*</span>
    {/if}
  </label>

  <input
    id={name}
    {name}
    {type}
    {placeholder}
    {required}
    {disabled}
    bind:value
    class:con-error={Boolean(error)}
    aria-invalid={Boolean(error)}
  />

  {#if error}
    <span class="mensaje-error" role="alert">{error}</span>
  {:else if ayuda}
    <span class="mensaje-ayuda">{ayuda}</span>
  {/if}
</div>

<style>
  .campo-grupo {
    display: flex;
    flex-direction: column;
    gap: 6px;
    text-align: left;
    width: 100%;
  }

  label {
    font-size: 18px;
    color: var(--text-main);
    letter-spacing: 0.3px;
  }

  .requerido {
    color: var(--accent-mint);
    margin-left: 2px;
  }

  input {
    width: 100%;
    padding: 10px 14px;
    font-size: 18px;
    color: var(--text-main);
    background-color: rgba(15, 38, 62, 0.85);
    border: 2px solid var(--border-subtle);
    border-radius: 12px;
    outline: none;
    transition: border-color 0.15s ease, box-shadow 0.15s ease;
  }

  input::placeholder {
    color: rgba(255, 255, 255, 0.38);
  }

  input:focus {
    border-color: var(--accent-cyan);
    box-shadow: 3px 3px 0px var(--brand-blue);
  }

  input.con-error {
    border-color: var(--alert-coral);
  }

  input.con-error:focus {
    box-shadow: 3px 3px 0px rgba(255, 136, 130, 0.35);
  }

  input:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .mensaje-error {
    font-size: 15px;
    color: var(--alert-coral);
  }

  .mensaje-ayuda {
    font-size: 15px;
    color: var(--text-muted);
  }
</style>
