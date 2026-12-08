<script lang="ts">
  import { groupPermissions } from './permissionCatalog';
  let { codes, query, assigned = [], toggle }: {
    codes: string[]; query: string; assigned?: string[]; toggle?: (code: string, checked: boolean) => void;
  } = $props();
  const groups = $derived(groupPermissions(codes, query));
</script>

<div class="permission-groups">
  {#each groups as group (group.name)}
    <details open={query.trim() ? true : undefined}>
      <summary>
        <svg viewBox="0 0 20 20" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true"><path d="m7 4 6 6-6 6" /></svg>
        <strong>{group.name}</strong>
        <small>{toggle ? group.entries.filter(({ code }) => assigned.includes(code)).length + ' / ' : ''}{group.entries.length}</small>
      </summary>
      <ul>
        {#each group.entries as entry (entry.code)}
          <li>
            {#if toggle}
              <label><input type="checkbox" checked={assigned.includes(entry.code)} onchange={(event) => toggle?.(entry.code, event.currentTarget.checked)} />
                <span><strong>{entry.label}</strong><code>{entry.code}</code></span>
              </label>
            {:else}
              <div class="permission-description">
                <strong>{entry.label}</strong><code>{entry.code}</code>
                {#if entry.code === 'GESTIONAR_IDENTIDAD'}<small>Permiso reservado al rol administrador.</small>{/if}
              </div>
            {/if}
          </li>
        {/each}
      </ul>
    </details>
  {:else}
    <p class="admin-empty">No hay permisos con ese filtro.</p>
  {/each}
</div>
