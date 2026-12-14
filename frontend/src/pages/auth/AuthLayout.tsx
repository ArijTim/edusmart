import type { ReactNode } from 'react'
import { Logo } from '@/components/layout/AppShell'

/** Split layout: the navy "ledger" panel explains the adaptive loop; the form sits on paper. */
export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-[1.1fr_1fr]">
      <section className="ledger-grid relative hidden overflow-hidden bg-navy-950 p-12 text-white lg:flex lg:flex-col">
        <Logo />
        <div className="my-auto max-w-lg">
          <p className="eyebrow !text-emerald mb-4">Adaptive learning platform</p>
          <h1 className="text-5xl leading-[1.05] font-semibold">
            Learn what you <em className="font-normal text-accent">don't</em> know yet.
          </h1>
          <p className="mt-5 text-lg text-slate-300">
            Every quiz answer updates your mastery of each learning objective. EduSmart then tells you, with reasons,
            what to study next.
          </p>
          <ol className="mt-10 space-y-4">
            {[
              ['Assess', 'Quizzes are tagged with learning objectives.'],
              ['Model', 'Mastery is tracked per objective, not per course.'],
              ['Recommend', 'Weak prerequisites come first — explained in plain words.'],
            ].map(([t, d], i) => (
              <li key={t} className="flex gap-4" style={{ animation: `rise .6s ${200 + i * 120}ms both` }}>
                <span className="numeric grid size-8 shrink-0 place-items-center rounded-full border border-white/20 text-sm">{i + 1}</span>
                <span><span className="font-semibold">{t}.</span> <span className="text-slate-300">{d}</span></span>
              </li>
            ))}
          </ol>
          <div className="mt-12 max-w-sm space-y-2 rounded-xl bg-white/5 p-4">
            <div className="flex justify-between text-xs text-slate-300"><span>OOP-3 · Polymorphism</span><span className="numeric">64%</span></div>
            <div className="relative h-2.5 rounded-full bg-white/10">
              <div className="h-full w-[64%] rounded-full bg-amber" />
              <span className="absolute -top-1 left-1/2 h-[18px] w-px bg-white/40" /><span className="absolute -top-1 left-[80%] h-[18px] w-px bg-white/40" />
            </div>
            <p className="text-[0.7rem] text-slate-400">Illustration: graduations mark the developing (50%) and proficient (80%) thresholds.</p>
          </div>
        </div>
      </section>
      <section className="flex items-center justify-center bg-bg px-6 py-12">
        <div className="w-full max-w-md animate-rise">{children}</div>
      </section>
    </div>
  )
}
