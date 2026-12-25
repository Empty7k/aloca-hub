const PALETTES = [
  'bg-[#EEF2F6] text-[#344B67] border-[#DDE4EC]',
  'bg-[#EFF5F3] text-[#3F6159] border-[#D5E4DF]',
  'bg-[#F3F4F6] text-[#374151] border-[#E5E7EB]',
  'bg-[#F1F5F9] text-[#334155] border-[#DCE4EC]',
]

function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '—'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

function getPaletteIndex(name: string): number {
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = (hash * 31 + name.charCodeAt(i)) | 0
  }
  return Math.abs(hash) % PALETTES.length
}

interface AvatarProps {
  name: string
  size?: 'sm' | 'md'
}

export function Avatar({ name, size = 'sm' }: AvatarProps) {
  const palette = PALETTES[getPaletteIndex(name)]
  const sizeClass = size === 'sm' ? 'w-7 h-7 text-[11px]' : 'w-8 h-8 text-[12px]'
  return (
    <span
      className={`inline-flex items-center justify-center rounded-[6px] border font-semibold shrink-0 select-none ${palette} ${sizeClass}`}
      aria-hidden="true"
    >
      {getInitials(name)}
    </span>
  )
}
