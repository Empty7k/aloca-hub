import { useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Database, Plus, Upload } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import {
  PREVIEW_CARGOS,
  PREVIEW_CURSOS,
  PREVIEW_INSTITUICOES,
  PREVIEW_LINGUAGENS,
  PREVIEW_TRILHAS,
} from '../lib/demoPreviewData'
import type {
  CatalogoItem,
  ImportacaoCsvStatus,
  Instituicao,
  PagedModel,
} from '../types/api'
import { Badge } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Skeleton } from '../components/ui/Skeleton'

type CatalogTab = 'cargos' | 'trilhas' | 'linguagens' | 'cursos' | 'instituicoes'

const TABS: Array<{ id: CatalogTab; label: string }> = [
  { id: 'cargos', label: 'Cargos' },
  { id: 'trilhas', label: 'Trilhas' },
  { id: 'linguagens', label: 'Linguagens' },
  { id: 'cursos', label: 'Cursos' },
  { id: 'instituicoes', label: 'Instituições & CSV' },
]

export function CatalogosPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()
  const canWrite = hasRole('ADMIN', 'RECRUTADOR')

  const [tab, setTab] = useState<CatalogTab>('cargos')
  const [novoNome, setNovoNome] = useState('')
  const [novaCidade, setNovaCidade] = useState('')
  const [novaUf, setNovaUf] = useState('')
  const [saving, setSaving] = useState(false)
  const [csvFile, setCsvFile] = useState<File | null>(null)
  const [uploading, setUploading] = useState(false)
  const [lastImport, setLastImport] = useState<ImportacaoCsvStatus | null>(null)

  const listQuery = useQuery<Array<CatalogoItem | Instituicao>>({
    queryKey: ['catalogos', tab, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        switch (tab) {
          case 'cargos': return PREVIEW_CARGOS
          case 'trilhas': return PREVIEW_TRILHAS
          case 'linguagens': return PREVIEW_LINGUAGENS
          case 'cursos': return PREVIEW_CURSOS
          case 'instituicoes': return PREVIEW_INSTITUICOES
        }
      }
      const res = await apiRequest<PagedModel<CatalogoItem | Instituicao>>(`/${tab}?page=0&size=50`)
      return res.content
    },
  })

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    if (!novoNome.trim()) return
    setSaving(true)
    try {
      if (!isPreviewMode) {
        const body =
          tab === 'instituicoes'
            ? { nome: novoNome.trim(), cidade: novaCidade.trim() || null, uf: novaUf.trim() || null }
            : { nome: novoNome.trim() }
        await apiRequest(`/${tab}`, { method: 'POST', body })
        await queryClient.invalidateQueries({ queryKey: ['catalogos', tab] })
      }
      setNovoNome('')
      setNovaCidade('')
      setNovaUf('')
      notify({ tone: 'success', title: 'Registro criado', description: `Adicionado em ${tab}.` })
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Não foi possível criar',
        description: error instanceof Error ? error.message : 'Verifique os dados informados.',
      })
    } finally {
      setSaving(false)
    }
  }

  async function handleUploadCsv(event: FormEvent) {
    event.preventDefault()
    if (!csvFile) return
    setUploading(true)
    try {
      if (isPreviewMode) {
        setLastImport({
          id: 1,
          nomeArquivo: csvFile.name,
          status: 'PENDENTE',
          dataRecebimento: new Date().toISOString(),
          dataInicio: null,
          dataFim: null,
          totalLinhas: null,
          totalSucesso: null,
          totalErros: null,
        })
      } else {
        const fd = new FormData()
        fd.append('arquivo', csvFile)
        const res = await apiRequest<ImportacaoCsvStatus>('/instituicoes/importacoes/assincrona', {
          method: 'POST',
          body: fd,
        })
        setLastImport(res)
      }
      setCsvFile(null)
      notify({ tone: 'success', title: 'Importação CSV agendada', description: 'Processamento assíncrono iniciado (202 Accepted).' })
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Falha no upload CSV',
        description: error instanceof Error ? error.message : 'Verifique o formato do arquivo.',
      })
    } finally {
      setUploading(false)
    }
  }

  const rows = listQuery.data ?? []

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap gap-1.5 border-b border-border-subtle pb-2">
        {TABS.map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setTab(t.id)}
            className={`h-8 px-3 rounded-[6px] text-[13px] font-medium transition-colors ${
              tab === t.id
                ? 'bg-brand-soft text-ink'
                : 'text-ink-muted hover:text-ink hover:bg-surface-subtle'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {canWrite && (
        <Card className="p-4">
          <form onSubmit={handleCreate} className="flex flex-wrap items-end gap-3">
            <div className="flex-1 min-w-[200px] space-y-1">
              <label htmlFor="cat-nome" className="text-[12px] font-medium text-ink-secondary">
                Novo registro em {tab}
              </label>
              <input
                id="cat-nome"
                name="nome"
                required
                value={novoNome}
                onChange={(e) => setNovoNome(e.target.value)}
                placeholder="Nome..."
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            {tab === 'instituicoes' && (
              <>
                <div className="w-[180px] space-y-1">
                  <label htmlFor="cat-cidade" className="text-[12px] font-medium text-ink-secondary">Cidade</label>
                  <input
                    id="cat-cidade"
                    name="cidade"
                    value={novaCidade}
                    onChange={(e) => setNovaCidade(e.target.value)}
                    className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
                  />
                </div>
                <div className="w-[80px] space-y-1">
                  <label htmlFor="cat-uf" className="text-[12px] font-medium text-ink-secondary">UF</label>
                  <input
                    id="cat-uf"
                    name="uf"
                    maxLength={2}
                    value={novaUf}
                    onChange={(e) => setNovaUf(e.target.value.toUpperCase())}
                    className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink uppercase"
                  />
                </div>
              </>
            )}
            <Button type="submit" variant="primary" size="sm" disabled={saving}>
              <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
              Adicionar
            </Button>
          </form>
        </Card>
      )}

      {tab === 'instituicoes' && canWrite && (
        <Card className="p-4 space-y-3">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="text-[13px] font-semibold text-ink">
                Importação CSV assíncrona (202 Accepted)
              </h2>
              <p className="text-[12px] text-ink-muted">
                Colunas esperadas: <code className="text-ink">nome,cidade,uf</code> (máx. 5 MB).
              </p>
            </div>
          </div>
          <form onSubmit={handleUploadCsv} className="flex flex-wrap items-center gap-3">
            <input
              id="cat-csv-file"
              name="file"
              aria-label="Arquivo CSV de instituições"
              type="file"
              accept=".csv,text/csv"
              onChange={(e) => setCsvFile(e.target.files?.[0] ?? null)}
              className="text-[12px] text-ink-secondary"
            />
            <Button type="submit" variant="secondary" size="sm" disabled={!csvFile || uploading}>
              <Upload className="w-3.5 h-3.5" strokeWidth={1.75} />
              {uploading ? 'Enviando...' : 'Importar CSV'}
            </Button>
          </form>
          {lastImport && (
            <div className="flex items-center gap-2 text-[12px] text-ink-secondary">
              <Badge tone="active">ID #{lastImport.id}</Badge>
              <span>{lastImport.nomeArquivo}</span>
              <Badge tone="partial">{lastImport.status}</Badge>
            </div>
          )}
        </Card>
      )}

      <Card>
        {listQuery.isLoading ? (
          <div className="p-5 space-y-2.5">
            <Skeleton className="h-9 w-full" />
            <Skeleton className="h-9 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={Database}
            title="Catálogo vazio"
            description="Nenhum item cadastrado nesta categoria."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium w-[90px]">ID</th>
                  <th className="py-3 px-4 font-medium">Nome</th>
                  {tab === 'instituicoes' && (
                    <th className="py-3 px-5 font-medium">Cidade / UF</th>
                  )}
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((item) => {
                  const inst = item as Instituicao
                  return (
                    <tr key={item.id} className="hover:bg-canvas">
                      <td className="py-2.5 px-5 text-ink-muted tabular-nums">#{item.id}</td>
                      <td className="py-2.5 px-4 font-medium text-ink">{item.nome}</td>
                      {tab === 'instituicoes' && (
                        <td className="py-2.5 px-5 text-ink-secondary">
                          {inst.cidade || inst.uf ? `${inst.cidade ?? ''}/${inst.uf ?? ''}` : '—'}
                        </td>
                      )}
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  )
}
