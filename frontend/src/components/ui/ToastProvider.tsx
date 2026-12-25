import { createContext, useCallback, useContext, useState, type ReactNode } from 'react'
import { AlertCircle, CheckCircle2, Info, X } from 'lucide-react'

type ToastTone = 'success' | 'error' | 'info'

interface ToastItem {
  id: number
  title: string
  description?: string
  tone: ToastTone
}

interface ToastContextValue {
  notify: (input: { title: string; description?: string; tone?: ToastTone }) => void
}

const ToastContext = createContext<ToastContextValue | null>(null)

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([])

  const remove = useCallback((id: number) => {
    setToasts((prev) => prev.filter((item) => item.id !== id))
  }, [])

  const notify = useCallback(
    ({ title, description, tone = 'info' }: { title: string; description?: string; tone?: ToastTone }) => {
      const id = Date.now() + Math.floor(Math.random() * 1000)
      setToasts((prev) => [...prev.slice(-3), { id, title, description, tone }])
      window.setTimeout(() => remove(id), 4500)
    },
    [remove],
  )

  return (
    <ToastContext.Provider value={{ notify }}>
      {children}
      <div
        className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 w-full max-w-[360px] pointer-events-none"
        aria-live="polite"
      >
        {toasts.map((toast) => {
          const Icon =
            toast.tone === 'success' ? CheckCircle2 : toast.tone === 'error' ? AlertCircle : Info
          const iconColor =
            toast.tone === 'success'
              ? 'text-[#2F6F5E]'
              : toast.tone === 'error'
                ? 'text-[#B42318]'
                : 'text-[#344B67]'
          return (
            <div
              key={toast.id}
              className="pointer-events-auto flex items-start gap-3 bg-white border border-[#E8EBEF] rounded-[8px] px-3.5 py-3 shadow-[0_4px_12px_rgba(23,32,45,0.08)]"
            >
              <Icon className={`w-4 h-4 mt-0.5 shrink-0 ${iconColor}`} strokeWidth={1.75} />
              <div className="min-w-0 flex-1">
                <p className="text-[13px] font-medium text-[#17202D]">{toast.title}</p>
                {toast.description && (
                  <p className="text-[12px] text-[#778190] mt-0.5">{toast.description}</p>
                )}
              </div>
              <button
                type="button"
                onClick={() => remove(toast.id)}
                className="text-[#98A1AE] hover:text-[#17202D] transition-colors"
                aria-label="Fechar notificação"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          )
        })}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  const ctx = useContext(ToastContext)
  if (!ctx) throw new Error('useToast must be used within ToastProvider')
  return ctx
}
