<script lang="ts">
  import type { Branch, Format, Product, QuestionType } from './types';

  let { title, description, branches, products, types, questions }: {
    title: string; description: string; branches: Branch[]; products: Product[]; types: QuestionType[];
    questions: { productoId: string; tipoId: string; texto: string; opciones: string[] }[];
  } = $props();
  let branch = $state('');
  const current = $derived(branches.find((row) => row.id === branch) ?? branches[0]);
  const visible = $derived(questions.filter((question) => !question.productoId ||
    products.some((product) => product.id === question.productoId && product.sucursales.includes(current?.id ?? ''))));
  const format = (id: string): Format | undefined => types.find((type) => type.id === id)?.formato;
</script>

<aside class="study-preview" aria-labelledby="study-preview-title">
  <header><h2 id="study-preview-title">Vista previa</h2><small>Así verá la encuesta el cliente</small></header>
  {#if branches.length > 1}
    <label>Sucursal de la vista previa
      <select value={current?.id ?? ''} onchange={(event) => branch = event.currentTarget.value}>
        {#each branches as row (row.id)}<option value={row.id}>{row.empresa} · {row.sucursal}</option>{/each}
      </select>
    </label>
  {/if}
  <section class="survey-preview">
    <header><h3>{title || 'Tu estudio de mercado'}</h3><p>{description}</p>
      {#if current}<small>{current.empresa} · {current.sucursal}</small>{/if}
    </header>
    {#each visible as question, index (question)}
      {@const kind = format(question.tipoId)}
      <fieldset disabled>
        <legend>{index + 1}. {question.texto.trim() || 'Escribe tu pregunta'}</legend>
        {#if question.productoId}<small>{products.find((p) => p.id === question.productoId)?.nombre}</small>{/if}
        {#if kind === 'SELECCION_UNICA' || kind === 'SELECCION_MULTIPLE'}
          {#each question.opciones as option, position (position)}
            <label><input type={kind === 'SELECCION_UNICA' ? 'radio' : 'checkbox'} /> {option.trim() || 'Opción ' + (position + 1)}</label>
          {/each}
        {:else if kind === 'TEXTO'}<textarea aria-label="Respuesta de ejemplo" rows="2"></textarea>
        {:else if kind === 'NUMERO' || kind === 'PRECIO'}
          <input type="number" aria-label="Respuesta numérica de ejemplo" placeholder={kind === 'PRECIO' ? 'MXN' : ''} />
        {:else}<small>Selecciona un tipo de pregunta.</small>{/if}
      </fieldset>
    {:else}<p>Esta sucursal aún no tiene preguntas aplicables.</p>{/each}
  </section>
</aside>

<style>
  .study-preview, .survey-preview { display: grid; gap: 12px; min-width: 0; }
  .study-preview { position: sticky; top: 12px; max-height: 76vh; overflow: auto; align-self: start; padding: 14px; border: 1px solid var(--admin-line); border-radius: 14px; background: var(--admin-deep); }
  h2, h3, p { margin: 0; overflow-wrap: anywhere; }
  h2 { font-size: 1.2rem; }
  small { color: var(--admin-muted); }
  select { width: 100%; }
  .survey-preview { padding: 12px; border: 1px solid var(--admin-line); border-radius: 10px; background: var(--admin-surface); }
  fieldset { display: grid; gap: 6px; min-width: 0; margin: 0; padding: 10px; border: 1px solid var(--admin-line); border-radius: 8px; }
  legend { overflow-wrap: anywhere; }
  fieldset label { display: flex; align-items: center; gap: 6px; }
  fieldset input:is([type='radio'], [type='checkbox']) { width: auto; min-height: auto; }
  @container (max-width: 699px) { .study-preview { position: static; max-height: none; } }
</style>
