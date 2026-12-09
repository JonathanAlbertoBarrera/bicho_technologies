<script lang="ts">
  import { appPath } from '../appPath';
  import type { Articulo, Tipo } from './catalogo';
  let { item, tipo = 'PRODUCTO', preview }: { item?: Articulo; tipo?: Tipo; preview?: string } = $props();
  let failed = $state(false);
  const src = $derived(preview ?? (item?.imagen ? appPath('/api/catalogo/' + item.id + '/imagen') : ''));
  $effect(() => { if (src) failed = false; });
  const visibleType = $derived(item?.tipo ?? tipo);
</script>

<span class="catalog-art" class:service={visibleType === 'SERVICIO'} aria-hidden="true">
  {#if src && !failed}
    <img src={src} alt="" loading="lazy" onerror={() => failed = true} />
  {:else}
    <svg viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="49" cy="16" r="8" fill="currentColor" opacity=".16"/>
      <path d="M7 49c8-8 18-10 28-6s16 4 23 0M9 54c8-5 17-5 26-2" stroke="currentColor" opacity=".22" stroke-width="2" stroke-linecap="round"/>
      {#if visibleType === 'PRODUCTO'}
        <path d="M15 25 31 16l18 10v19L33 54 15 44V25Z" fill="currentColor" opacity=".24"/>
        <path d="m15 25 18 10 16-9M33 35v19M15 25 31 16l18 10v19L33 54 15 44V25Zm8-4 18 10v8" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/>
        <path d="M51 9v12m-6-6h12" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
      {:else}
        <path d="M17 40c0-10 6-17 15-17s15 7 15 17H17Z" fill="currentColor" opacity=".23"/>
        <path d="M17 40c0-10 6-17 15-17s15 7 15 17m-34 0h38l-5 7H18l-5-7Zm19-17v-5m20 2v10m-5-5h10M14 14v8m-4-4h8" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/>
      {/if}
    </svg>
  {/if}
</span>

<style>
  .catalog-art { display: grid; place-items: center; width: 56px; height: 56px; flex: none; overflow: hidden; border-radius: 14px; color: var(--admin-accent); background: var(--admin-selected); }
  .catalog-art.service { background: light-dark(#f4e9fa, #402c4a); color: light-dark(#683b79, #e4b3fa); }
  img { width: 100%; height: 100%; object-fit: cover; }
  svg { width: 100%; height: 100%; }
</style>
