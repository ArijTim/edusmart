import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { AttemptStart } from '@/types/api'
import { QuizPlayer, remainingSeconds, toSubmission } from './QuizPlayer'

const start = (expiresAt?: string): AttemptStart => ({
  attemptId: 1, attemptNumber: 1, startedAt: new Date().toISOString(), expiresAt,
  quiz: {
    id: 9, title: 'OOP', passingScore: 70,
    questions: [
      { id: 10, type: 'SINGLE_CHOICE', statement: 'Pick A', points: 1, options: [{ id: 100, text: 'Alpha' }, { id: 101, text: 'Beta' }] },
      { id: 11, type: 'MULTIPLE_SELECT', statement: 'Pick both', points: 2, options: [{ id: 110, text: 'Xray' }, { id: 111, text: 'Yankee' }, { id: 112, text: 'Zulu' }] },
      { id: 12, type: 'SHORT_ANSWER', statement: 'Type it', points: 1, options: [] },
    ],
  },
})

afterEach(() => vi.useRealTimers())

describe('QuizPlayer', () => {
  it('builds one submission entry per question, including unanswered ones', () => {
    const q = start().quiz.questions
    expect(toSubmission(q, { 10: { selected: [100], text: '' }, 12: { selected: [], text: 'final' } })).toEqual([
      { questionId: 10, selectedOptionIds: [100] },
      { questionId: 11, selectedOptionIds: [] },
      { questionId: 12, textAnswer: 'final' },
    ])
  })

  it('computes the remaining time and clamps at zero', () => {
    const now = Date.parse('2026-01-01T10:00:00Z')
    expect(remainingSeconds('2026-01-01T10:01:30Z', now)).toBe(90)
    expect(remainingSeconds('2026-01-01T09:59:00Z', now)).toBe(0)
    expect(remainingSeconds(undefined, now)).toBeNull()
  })

  it('lets the student answer and submit after confirmation', async () => {
    const onSubmit = vi.fn()
    const user = userEvent.setup()
    render(<QuizPlayer start={start()} onSubmit={onSubmit} />)

    await user.click(screen.getByText('Alpha'))
    await user.click(screen.getByRole('button', { name: /next/i }))
    await user.click(screen.getByText('Xray'))
    await user.click(screen.getByText('Zulu'))
    await user.click(screen.getByRole('button', { name: /next/i }))
    await user.type(screen.getByLabelText(/your answer/i), 'polymorphism')
    expect(screen.getByText('Answered 3/3')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /submit quiz/i }))
    await user.click(await screen.findByRole('button', { name: /submit now/i }))
    expect(onSubmit).toHaveBeenCalledWith([
      { questionId: 10, selectedOptionIds: [100] },
      { questionId: 11, selectedOptionIds: [110, 112] },
      { questionId: 12, textAnswer: 'polymorphism' },
    ])
  })

  it('auto-submits exactly once when the timer reaches zero', () => {
    vi.useFakeTimers()
    const onSubmit = vi.fn()
    render(<QuizPlayer start={start(new Date(Date.now() + 2000).toISOString())} onSubmit={onSubmit} />)
    expect(screen.getByRole('timer')).toHaveTextContent('00:02')
    act(() => { vi.advanceTimersByTime(5000) })
    expect(onSubmit).toHaveBeenCalledTimes(1)
  })

  it('never renders any notion of a correct answer', () => {
    const { container } = render(<QuizPlayer start={start()} onSubmit={() => {}} />)
    expect(container.innerHTML).not.toMatch(/correct/i)
  })
})
