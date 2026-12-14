import type { ReactNode } from 'react'
import { ObjectiveBreakdown, QuestionReview, ScoreHero } from '@/components/AttemptResultView'
import type { AttemptResult } from '@/types/api'

/** Shared by the student result page and the teacher attempt view. */
export function AttemptResultView({ r, actions, side, hiddenNotice }: {
  r: AttemptResult; actions?: ReactNode; side?: ReactNode; hiddenNotice?: ReactNode
}) {
  return (
    <div className="stagger space-y-6">
      <ScoreHero r={r} />
      {actions && <div className="flex flex-wrap justify-end gap-2">{actions}</div>}
      <div className="grid gap-6 lg:grid-cols-[1.5fr_1fr]">
        <div className="space-y-4">
          <h2 className="text-xl font-semibold">Question by question</h2>
          {hiddenNotice}
          <ol className="space-y-3">{r.questions.map((q, i) => <QuestionReview key={q.questionId} q={q} index={i} revealed={r.answersRevealed} />)}</ol>
        </div>
        <div className="space-y-6"><ObjectiveBreakdown r={r} />{side}</div>
      </div>
    </div>
  )
}
