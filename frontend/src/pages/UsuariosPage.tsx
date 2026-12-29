import { useEffect, useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Search, ShieldCheck, Trash2 } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/ToastProvider'
import { apiRequest } from '../lib/api'
import { PREVIEW_USUARIOS } from '../lib/demoPreviewData'
import { PERFIL_LABELS } from '../lib/format'
import type {
  PagedModel,
  PerfilUsuario,
  UsuarioCreateRequest,
  UsuarioMe,
  UsuarioUpdateRequest,
} from '../types/api'
import { Avatar } from '../components/ui/Avatar'
import { Badge, type BadgeTone } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Modal } from '../components/ui/Modal'
import { Skeleton } from '../components/ui/Skeleton'

const PERFIL_TONE: Record<PerfilUsuario, BadgeTone> = {
  ADMIN: 'conflict',
  GESTOR: 'active',
  RECRUTADOR: 'accent',
  VISUALIZADOR: 'neutral',
}

export function UsuariosPage() {
  const { user: currentUser, isPreviewMode } = useAuth()
  const { notify } = useToast()
  const queryClient = useQueryClient()

  const [searchInput, setSearchInput] = useState('')
  const [nome, setNome] = useState('')
  const [perfilFilter, setPerfilFilter] = useState('')
  const [ativoFilter, setAtivoFilter] = useState('')
  const [page, setPage] = useState(0)

  // Create modal
  const [createOpen, setCreateOpen] = useState(false)
  const [createForm, setCreateForm] = useState<UsuarioCreateRequest>({
    nome: '',
    email: '',
    senha: '',
    perfil: 'VISUALIZADOR',
  })
  const [createError, setCreateError] = useState<string | null>(null)

  // Edit modal
  const [editing, setEditing] = useState<UsuarioMe | null>(null)
  const [editForm, setEditForm] = useState<UsuarioUpdateRequest>({
    nome: '',
    email: '',
    perfil: 'VISUALIZADOR',
    ativo: true,
  })
  const [editError, setEditError] = useState<string | null>(null)

  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState<UsuarioMe | null>(null)
  const [deleteBusy, setDeleteBusy] = useState(false)

  useEffect(() => {
    const t = window.setTimeout(() => {
      setNome(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(t)
  }, [searchInput])

  const usuariosQuery = useQuery<PagedModel<UsuarioMe>>({
    queryKey: ['usuarios', page, nome, perfilFilter, ativoFilter, isPreviewMode],
    queryFn: async () => {
      if (isPreviewMode) {
        const filtered = PREVIEW_USUARIOS.filter((u) => {
          if (nome && !u.nome.toLowerCase().includes(nome.toLowerCase())) return false
          if (perfilFilter && u.perfil !== perfilFilter) return false
          if (ativoFilter === 'true' && !u.ativo) return false
          if (ativoFilter === 'false' && u.ativo) return false
          return true
        })
        return {
          content: filtered,
          page: { size: 10, number: 0, totalElements: filtered.length, totalPages: 1 },
        }
      }
      const params = new URLSearchParams({ page: String(page), size: '10' })
      if (nome) params.set('nome', nome)
      if (perfilFilter) params.set('perfil', perfilFilter)
      if (ativoFilter) params.set('ativo', ativoFilter)
      return apiRequest<PagedModel<UsuarioMe>>(`/auth/usuarios?${params.toString()}`)
    },
  })

  function openEdit(usuario: UsuarioMe) {
    setEditing(usuario)
    setEditForm({
      nome: usuario.nome,
      email: usuario.email,
      perfil: usuario.perfil,
      ativo: usuario.ativo,
    })
    setEditError(null)
  }

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    if (createForm.senha.length < 8) {
      setCreateError('A senha deve possuir no mínimo 8 caracteres.')
      return
    }
    setCreateError(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        await apiRequest<UsuarioMe>('/auth/usuarios', {
          method: 'POST',
          body: {
            ...createForm,
            nome: createForm.nome.trim(),
            email: createForm.email.trim(),
          },
        })
        await queryClient.invalidateQueries({ queryKey: ['usuarios'] })
      }
      setCreateOpen(false)
      setCreateForm({ nome: '', email: '', senha: '', perfil: 'VISUALIZADOR' })
      notify({
        tone: 'success',
        title: 'Usuário cadastrado',
        description: `${createForm.email} criado com perfil ${createForm.perfil}.`,
      })
    } catch (error) {
      setCreateError(error instanceof Error ? error.message : 'Erro ao criar usuário.')
    } finally {
      setSaving(false)
    }
  }

  async function handleEdit(event: FormEvent) {
    event.preventDefault()
    if (!editing) return
    setEditError(null)
    setSaving(true)
    try {
      if (!isPreviewMode) {
        await apiRequest<UsuarioMe>(`/auth/usuarios/${editing.id}`, {
          method: 'PUT',
          body: {
            ...editForm,
            nome: editForm.nome.trim(),
            email: editForm.email.trim(),
          },
        })
        await queryClient.invalidateQueries({ queryKey: ['usuarios'] })
      }
      setEditing(null)
      notify({
        tone: 'success',
        title: 'Usuário atualizado',
        description: `Permissões de ${editForm.nome} salvas.`,
      })
    } catch (error) {
      setEditError(error instanceof Error ? error.message : 'Erro ao atualizar usuário.')
    } finally {
      setSaving(false)
    }
  }

  async function handleDelete() {
    if (!deleting) return
    setDeleteBusy(true)
    try {
      if (!isPreviewMode) {
        await apiRequest(`/auth/usuarios/${deleting.id}`, { method: 'DELETE' })
        await queryClient.invalidateQueries({ queryKey: ['usuarios'] })
      }
      setDeleting(null)
      notify({
        tone: 'success',
        title: 'Usuário excluído',
        description: `${deleting.email} removido logicamente.`,
      })
    } catch (error) {
      notify({
        tone: 'error',
        title: 'Falha ao excluir',
        description: error instanceof Error ? error.message : 'Não foi possível excluir o usuário.',
      })
    } finally {
      setDeleteBusy(false)
    }
  }

  const rows = usuariosQuery.data?.content ?? []
  const totalPages = usuariosQuery.data?.page.totalPages ?? 1

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-[13px] text-ink-muted">
          Administração de contas e perfis RBAC. Exclusão de si mesmo é bloqueada por segurança.
        </p>
        <Button
          variant="primary"
          size="sm"
          onClick={() => {
            setCreateError(null)
            setCreateOpen(true)
          }}
        >
          <Plus className="w-3.5 h-3.5" strokeWidth={1.75} />
          Novo usuário
        </Button>
      </div>

      <Card className="p-4">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <div className="relative">
            <Search
              className="w-3.5 h-3.5 text-ink-muted absolute left-3 top-1/2 -translate-y-1/2"
              strokeWidth={1.75}
            />
            <input
              id="usr-filter-nome"
              name="nome"
              aria-label="Buscar usuário por nome"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Buscar usuário por nome..."
              className="w-full h-9 pl-8 pr-3 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink placeholder:text-ink-subtle"
            />
          </div>
          <select
            id="usr-filter-perfil"
            name="perfil"
            aria-label="Filtrar por perfil"
            value={perfilFilter}
            onChange={(e) => {
              setPerfilFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os perfis</option>
            {(Object.keys(PERFIL_LABELS) as PerfilUsuario[]).map((p) => (
              <option key={p} value={p}>
                {PERFIL_LABELS[p]}
              </option>
            ))}
          </select>
          <select
            id="usr-filter-ativo"
            name="ativo"
            aria-label="Filtrar por status"
            value={ativoFilter}
            onChange={(e) => {
              setAtivoFilter(e.target.value)
              setPage(0)
            }}
            className="h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
          >
            <option value="">Todos os status</option>
            <option value="true">Ativos</option>
            <option value="false">Inativos</option>
          </select>
        </div>
      </Card>

      <Card>
        {usuariosQuery.isLoading ? (
          <div className="p-5 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
          </div>
        ) : rows.length === 0 ? (
          <EmptyState
            icon={ShieldCheck}
            title="Nenhum usuário encontrado"
            description="Ajuste os filtros para visualizar outras contas."
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-border-subtle text-[11px] uppercase tracking-[0.05em] text-ink-muted bg-canvas">
                  <th className="py-3 px-5 font-medium">Usuário</th>
                  <th className="py-3 px-4 font-medium">Perfil RBAC</th>
                  <th className="py-3 px-4 font-medium">Status</th>
                  <th className="py-3 px-5 font-medium text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border-subtle text-[13px]">
                {rows.map((u) => {
                  const isSelf = currentUser?.id === u.id
                  return (
                    <tr key={u.id} className="hover:bg-canvas transition-colors">
                      <td className="py-3 px-5">
                        <div className="flex items-center gap-3">
                          <Avatar name={u.nome} size="sm" />
                          <div className="min-w-0">
                            <div className="flex items-center gap-2">
                              <p className="font-medium text-ink truncate">{u.nome}</p>
                              {isSelf && <Badge tone="neutral">Você</Badge>}
                            </div>
                            <p className="text-[12px] text-ink-muted truncate">{u.email}</p>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 px-4">
                        <Badge tone={PERFIL_TONE[u.perfil]}>{PERFIL_LABELS[u.perfil]}</Badge>
                      </td>
                      <td className="py-3 px-4">
                        <Badge tone={u.ativo ? 'available' : 'conflict'} dot>
                          {u.ativo ? 'Ativo' : 'Inativo'}
                        </Badge>
                      </td>
                      <td className="py-3 px-5">
                        <div className="flex items-center justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="sm"
                            title="Editar usuário"
                            onClick={() => openEdit(u)}
                          >
                            <Pencil className="w-3.5 h-3.5 text-ink-secondary" strokeWidth={1.75} />
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            disabled={isSelf}
                            title={
                              isSelf
                                ? 'Você não pode excluir a própria conta'
                                : 'Excluir usuário'
                            }
                            aria-label={`Excluir ${u.nome}`}
                            onClick={() => setDeleting(u)}
                          >
                            <Trash2 className="w-3.5 h-3.5 text-state-conflict" strokeWidth={1.75} />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  )
                })}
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

      {/* Create Modal */}
      <Modal
        open={createOpen}
        title="Novo usuário"
        description="A senha é armazenada com BCrypt e nunca trafega em logs."
        onClose={() => setCreateOpen(false)}
      >
        <form onSubmit={handleCreate} className="space-y-3.5">
          <div className="space-y-1">
            <label htmlFor="usr-nome" className="text-[12px] font-medium text-ink-secondary">
              Nome
            </label>
            <input
              id="usr-nome"
              name="nome"
              autoComplete="name"
              required
              maxLength={100}
              value={createForm.nome}
              onChange={(e) => setCreateForm((f) => ({ ...f, nome: e.target.value }))}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            />
          </div>
          <div className="space-y-1">
            <label htmlFor="usr-email" className="text-[12px] font-medium text-ink-secondary">
              E-mail
            </label>
            <input
              id="usr-email"
              name="email"
              autoComplete="email"
              required
              type="email"
              maxLength={150}
              value={createForm.email}
              onChange={(e) => setCreateForm((f) => ({ ...f, email: e.target.value }))}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label htmlFor="usr-senha" className="text-[12px] font-medium text-ink-secondary">
                Senha inicial (mín. 8)
              </label>
              <input
                id="usr-senha"
                name="senha"
                autoComplete="new-password"
                required
                type="password"
                minLength={8}
                maxLength={72}
                value={createForm.senha}
                onChange={(e) => setCreateForm((f) => ({ ...f, senha: e.target.value }))}
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              />
            </div>
            <div className="space-y-1">
              <label htmlFor="usr-perfil" className="text-[12px] font-medium text-ink-secondary">
                Perfil RBAC
              </label>
              <select
                id="usr-perfil"
                name="perfil"
                value={createForm.perfil}
                onChange={(e) =>
                  setCreateForm((f) => ({ ...f, perfil: e.target.value as PerfilUsuario }))
                }
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(Object.keys(PERFIL_LABELS) as PerfilUsuario[]).map((p) => (
                  <option key={p} value={p}>
                    {PERFIL_LABELS[p]}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {createError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {createError}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setCreateOpen(false)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Criando...' : 'Criar usuário'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Edit Modal */}
      <Modal
        open={Boolean(editing)}
        title="Editar usuário"
        onClose={() => setEditing(null)}
      >
        <form onSubmit={handleEdit} className="space-y-3.5">
          <div className="space-y-1">
            <label htmlFor="usr-edit-nome" className="text-[12px] font-medium text-ink-secondary">
              Nome
            </label>
            <input
              id="usr-edit-nome"
              name="nome"
              autoComplete="name"
              required
              maxLength={100}
              value={editForm.nome}
              onChange={(e) => setEditForm((f) => ({ ...f, nome: e.target.value }))}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            />
          </div>
          <div className="space-y-1">
            <label htmlFor="usr-edit-email" className="text-[12px] font-medium text-ink-secondary">
              E-mail
            </label>
            <input
              id="usr-edit-email"
              name="email"
              autoComplete="email"
              required
              type="email"
              maxLength={150}
              value={editForm.email}
              onChange={(e) => setEditForm((f) => ({ ...f, email: e.target.value }))}
              className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 items-end">
            <div className="space-y-1">
              <label htmlFor="usr-edit-perfil" className="text-[12px] font-medium text-ink-secondary">
                Perfil RBAC
              </label>
              <select
                id="usr-edit-perfil"
                name="perfil"
                value={editForm.perfil}
                onChange={(e) =>
                  setEditForm((f) => ({ ...f, perfil: e.target.value as PerfilUsuario }))
                }
                className="w-full h-9 px-2.5 rounded-[6px] bg-canvas border border-border-subtle text-[13px] text-ink"
              >
                {(Object.keys(PERFIL_LABELS) as PerfilUsuario[]).map((p) => (
                  <option key={p} value={p}>
                    {PERFIL_LABELS[p]}
                  </option>
                ))}
              </select>
            </div>
            <label
              htmlFor="usr-edit-ativo"
              className="inline-flex items-center gap-2 h-9 px-3 rounded-[6px] border border-border-subtle bg-canvas text-[13px] text-ink cursor-pointer"
            >
              <input
                id="usr-edit-ativo"
                name="ativo"
                type="checkbox"
                checked={editForm.ativo}
                onChange={(e) => setEditForm((f) => ({ ...f, ativo: e.target.checked }))}
                className="accent-[var(--brand-primary)]"
              />
              <span>Conta ativa</span>
            </label>
          </div>

          {editError && (
            <p className="text-[12px] text-state-conflict bg-state-conflict-bg border border-state-conflict-border rounded-[6px] px-3 py-2">
              {editError}
            </p>
          )}

          <div className="flex justify-end gap-2 pt-2 border-t border-border-subtle">
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancelar
            </Button>
            <Button type="submit" variant="primary" disabled={saving}>
              {saving ? 'Salvando...' : 'Salvar alterações'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Delete Confirmation */}
      <Modal
        open={Boolean(deleting)}
        title="Excluir usuário"
        onClose={() => setDeleting(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setDeleting(null)} disabled={deleteBusy}>
              Cancelar
            </Button>
            <Button variant="danger" onClick={handleDelete} disabled={deleteBusy}>
              {deleteBusy ? 'Excluindo...' : 'Excluir'}
            </Button>
          </>
        }
      >
        <p className="text-[13px] text-ink-secondary">
          Confirma a exclusão lógica de <strong>{deleting?.nome}</strong> ({deleting?.email})?
        </p>
      </Modal>
    </div>
  )
}
