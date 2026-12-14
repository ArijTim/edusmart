import { LogOut, Menu, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { navigationFor } from './navigation'
import { NotificationBell } from './NotificationBell'
import { ThemeToggle } from './ThemeToggle'

export function Logo({ className }: { className?: string }) {
  return (
    <span className={cn('flex items-center gap-2.5', className)}>
      <svg viewBox="0 0 32 32" className="size-8" aria-hidden>
        <rect width="32" height="32" rx="8" className="fill-white/10" />
        <path d="M9 22V10h13M9 16h9M9 22h13" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" fill="none" />
        <circle cx="24" cy="22" r="2.4" className="fill-emerald" />
      </svg>
      <span className="font-display text-xl font-semibold tracking-tight">EduSmart</span>
    </span>
  )
}

function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const { user, logout } = useAuth()
  if (!user) return null
  return (
    <div className="ledger-grid flex h-full flex-col bg-navy-950 text-slate-200">
      <div className="px-6 pt-6 pb-8 text-white"><Logo /></div>
      <nav className="flex-1 space-y-7 overflow-y-auto px-3" aria-label="Main">
        {navigationFor(user.role).map((section) => (
          <div key={section.title}>
            <p className="eyebrow mb-2 px-3 !text-slate-400/80">{section.title}</p>
            <ul className="space-y-0.5">
              {section.items.map(({ to, label, icon: Icon, end }) => (
                <li key={to}>
                  <NavLink to={to} end={end} onClick={onNavigate}
                    className={({ isActive }) => cn(
                      'group relative flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition-colors',
                      isActive ? 'bg-white/10 font-semibold text-white' : 'text-slate-300 hover:bg-white/5 hover:text-white')}>
                    {({ isActive }) => (<>
                      <span className={cn('absolute top-2 bottom-2 -left-3 w-1 rounded-r bg-emerald transition-opacity', isActive ? 'opacity-100' : 'opacity-0')} aria-hidden />
                      <Icon className="size-4 shrink-0" />{label}
                    </>)}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
      <div className="m-3 rounded-xl bg-white/5 p-3">
        <p className="truncate text-sm font-semibold text-white">{user.fullName}</p>
        <p className="truncate text-xs text-slate-400">{user.email}</p>
        <div className="mt-2 flex items-center justify-between">
          <span className="eyebrow !text-emerald">{user.role.toLowerCase()}</span>
          <button onClick={() => logout()} className="flex items-center gap-1.5 text-xs text-slate-300 hover:text-white">
            <LogOut className="size-3.5" /> Sign out
          </button>
        </div>
      </div>
    </div>
  )
}

export function AppShell() {
  const [open, setOpen] = useState(false)
  const location = useLocation()
  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[17rem_1fr]">
      <aside className="sticky top-0 hidden h-screen lg:block"><Sidebar /></aside>
      {open && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-navy-950/50" onClick={() => setOpen(false)} />
          <aside className="absolute inset-y-0 left-0 w-72"><Sidebar onNavigate={() => setOpen(false)} /></aside>
        </div>
      )}
      <div className="min-w-0">
        <header className="sticky top-0 z-30 flex h-14 items-center justify-between border-b border-line bg-bg/85 px-4 backdrop-blur md:px-8">
          <Button variant="ghost" size="icon" className="lg:hidden" onClick={() => setOpen(!open)} aria-label="Toggle menu">
            {open ? <X /> : <Menu />}
          </Button>
          <div className="hidden lg:block" />
          <div className="flex items-center gap-1">
            <ThemeToggle />
            <NotificationBell />
          </div>
        </header>
        <main key={location.pathname} className="mx-auto w-full max-w-7xl px-4 py-8 md:px-8 md:py-10">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
