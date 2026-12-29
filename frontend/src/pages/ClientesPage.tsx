import { useEffect, useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Building2, Plus, Search } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import { PREVIEW_EMPRESAS } from '../lib/demoPreviewData'
import type { Empresa, EmpresaCreateRequest, PagedModel } from '../types/api'
import { Badge } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Modal } from '../components/ui/Modal'
import { Skeleton } from '../components/ui/Skeleton'

function formatCnpj(value: string): string {
  const digits = value.replace(/\D/g, '')
  if (digits.length !== 14) return value
  return digits.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5')
}

export function ClientesPage() {
  const { hasRole, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()
  const canWrite = hasRole('ADMIN', 'GESTOR', 'RECRUTADOR')

  const [searchInput, setSearchInput] = useState('')
  const [nome, setNome] = useState('')
  const [page, setPage] = useState(0)
  const [createOpen, setCreateOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [errorMsg, setErrorMsg] = useState<string | null>(null)

  const [form, setForm] = useState<EmpresaCreateRequest>({
    razaoSocial: '',
    nomeFantasia: '',
    cnpj: '',
    emailContato: '',
    telefone: '',
    cidade: '',
    uf: 'SP',
    ativa: true,
  })

  useEffect(() => {
    const t = window.setTimeout(() => {
      setNome(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(t)
  }, [searchInput])

  const query = useQuery<PagedModel<Empresa>>({
    queryKey: ['empresas', page, nome, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_EMPRESAS.filter(
          (e) =>
            !nome ||
            e.nomeFantasia.toLowerCase().includes(nome.toLowerCase()) ||
            e.razaoSocial.toLowerCase().includes(nome.toLowerCase()),
        )
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (nome) params.set('nome', nome)
      return apiRequest<PagedModel<Empresa>>(`/empresas?${params.toString()}`)
    },
  })

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setErrorMsg(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        await apiRequest('/empresas', { method: 'POST', body: form })
        await Promise.all([
          queryClient.invalidateQueries({ queryKey: ['empresas'] }),
          queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
        ])
      }
      setCreateOpen(false)
      setForm({
        razaoSocial: '',
        nomeFantasia: '',
        cnpj: '',
        emailContato: '',
        telefone: '',
        cidade: '',
        uf: 'SP',
        ativa: true,
      })
      notify({ tone: 'success', title: 'Cliente cadastrado', description: `${form.nomeFantasia} adicionado com sucesso.` })
    } catch (error) {
      setErrorMsg(error instanceof Error ? error.message : 'Erro ao cadastrar cliente.')
    } finally {
      setSaving(false)
    }
  }

  const rows = query.data?.content ?? []
  const totalPages = query.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative w-full sm:w-[320px]">
          <Search
            className="w-3.5 h-3.5 text-ink-muted absolute left-3 top-1/2 -translate-y-1/2"
            strokeWidth={1.75}
          />
          <input
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Buscar cliente por nome ou razão social..."
            className="w-full h-9 pl-8 pr-3 rounded-[6px] bg-surface border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle focus:outline-none focus:border-brand"
          />
        </div>
        {canWrite && (
          <Button variant="primary" size="sm" onClick={() => setCreateOpen(true)}>
            <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
            Novo cliente
          </Button>
        )}
      </div>

      <Card>
        {query.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={Building2}
            title="Nenhum cliente encontrado"
            description="Cadastre uma empresa cliente para abrir vagas e alocar profissionais."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Empresa</th>
                  <th className="py-3 px-4 font-medium">CNPJ</th>
                  <th className="py-3 px-4 font-medium">Contato</th>
                  <th className="py-3 px-4 font-medium">Localidade</th>
                  <th className="py-3 px-5 font-medium">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((emp) => (
                  <tr key={emp.id} className="hover:bg-canvas transition-colors">
                    <td className="py-3 px-5">
                      <p className="font-medium text-ink">{emp.nomeFantasia}</p>
                      <p className="text-[12px] text-ink-muted">{emp.razaoSocial}</p>
                    </td>
                    <td className="py-3 px-4 text-ink-secondary tabular-nums">
                      {formatCnpj(emp.cnpj)}
                    </td>
                    <td className="py-3 px-4 text-ink-secondary">{emp.emailContato}</td>
                    <td className="py-3 px-4 text-ink-secondary">
                      {emp.cidade}/{emp.uf}
                    </td>
                    <td className="py-3 px-5">
                      <Badge tone={emp.ativa ? 'available' : 'conflict'} dot>
                        {emp.ativa ? 'Ativa' : 'Inativa'}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {totalPages > 1 && (
          <div className="flex items-center justify-between px-5 py-3 border-t border-border-subtle text-[12px]">
            <span className="text-ink-muted tabular-nums">
              Página {page + 1} de {totalPages}
            </span>
            <div className="flex gap-2">
              <Button size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                Anterior
              </Button>
              <Button
                size="sm"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Próxima
              </Button>
            </div>
          </div>
        )}
      </Card>

      <Modal
        open={createOpen}
        title="Novo cliente"
        description="CNPJ é validado matematicamente pelo backend."
        onClose={() => setCreateOpen(false)}
      >
        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div className="space-y-1">
            <label htmlFor="cli-razao" className="text-[12px] font-medium text-ink-secondary">Razão social</label>
            <input
              id="cli-razao"
              name="razaoSocial"
              required
              value={form.razaoSocial}
              onChange={(e) => setForm((f) => ({ ...f, razaoSocial: e.target.value }))}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="cli-fantasia" className="text-[12px] font-medium text-ink-secondary">Nome fantasia</label>
              <input
                id="cli-fantasia"
                name="nomeFantasia"
                required
                value={form.nomeFantasia}
                onChange={(e) => setForm((f) => ({ ...f, nomeFantasia: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cli-cnpj" className="text-[12px] font-medium text-ink-secondary">CNPJ</label>
              <input
                id="cli-cnpj"
                name="cnpj"
                required
                value={form.cnpj}
                onChange={(e) => setForm((f) => ({ ...f, cnpj: e.target.value }))}
                placeholder="00.000.000/0001-00"
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cli-email" className="text-[12px] font-medium text-ink-secondary">E-mail de contato</label>
              <input
                id="cli-email"
                name="emailContato"
                required
                type="email"
                value={form.emailContato}
                onChange={(e) => setForm((f) => ({ ...f, emailContato: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cli-telefone" className="text-[12px] font-medium text-ink-secondary">Telefone</label>
              <input
                id="cli-telefone"
                name="telefone"
                value={form.telefone ?? ''}
                onChange={(e) => setForm((f) => ({ ...f, telefone: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cli-cidade" className="text-[12px] font-medium text-ink-secondary">Cidade</label>
              <input
                id="cli-cidade"
                name="cidade"
                required
                value={form.cidade}
                onChange={(e) => setForm((f) => ({ ...f, cidade: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="cli-uf" className="text-[12px] font-medium text-ink-secondary">UF</label>
              <input
                id="cli-uf"
                name="uf"
                required
                maxLength={2}
                value={form.uf}
                onChange={(e) => setForm((f) => ({ ...f, uf: e.target.value.toUpperCase() }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink uppercase"
              />
            </div>
          </div>

          {errorMsg && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {errorMsg}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setCreateOpen(false)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Salvando...' : 'Cadastrar cliente'}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
