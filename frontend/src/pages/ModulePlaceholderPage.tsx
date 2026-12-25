import { Link } from 'react-router-dom'
import { ArrowLeft, Layers } from 'lucide-react'
import { Card } from '../components/ui/Card'
import { EmptyState } from '../components/ui/EmptyState'
import { Button } from '../components/ui/Button'
import { Badge } from '../components/ui/Badge'

interface ModulePlaceholderPageProps {
  title: string
  phase: '10B' | '10C'
  description: string
}

export function ModulePlaceholderPage({
  title,
  phase,
  description,
}: ModulePlaceholderPageProps) {
  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2.5">
            <h2 className="text-[20px] font-semibold text-[#17202D] tracking-[-0.02em]">
              {title}
            </h2>
            <Badge tone="accent">Etapa {phase}</Badge>
          </div>
          <p className="text-[13px] text-[#778190] mt-0.5">{description}</p>
        </div>
      </div>

      <Card>
        <EmptyState
          icon={Layers}
          title={`Módulo previsto para a Etapa ${phase}`}
          description="A estrutura de navegação e o Design System já estão prontos. Após a revisão visual da Etapa 10A, este módulo será conectado aos endpoints existentes da API."
          action={
            <Link to="/">
              <Button variant="secondary" size="sm">
                <ArrowLeft className="w-3.5 h-3.5" />
                Voltar ao Dashboard
              </Button>
            </Link>
          }
        />
      </Card>
    </div>
  )
}
