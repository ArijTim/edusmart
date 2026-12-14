import { describe, expect, it } from 'vitest'
import { NAVIGATION, navigationFor } from './navigation'

const paths = (role: keyof typeof NAVIGATION) => navigationFor(role).flatMap((s) => s.items.map((i) => i.to))

describe('role navigation', () => {
  it('never shows teacher or admin areas to students', () => {
    const p = paths('STUDENT')
    expect(p.some((x) => x.startsWith('/teacher') || x.startsWith('/admin'))).toBe(false)
    expect(p).toContain('/learn/path')
  })

  it('gives teachers the AI generator and grading, but no admin area', () => {
    const p = paths('TEACHER')
    expect(p).toEqual(expect.arrayContaining(['/teacher/ai-quiz', '/teacher/grading']))
    expect(p.some((x) => x.startsWith('/admin'))).toBe(false)
  })

  it('gives admins user management and settings', () => {
    expect(paths('ADMIN')).toEqual(expect.arrayContaining(['/admin/users', '/admin/settings']))
  })

  it('has no duplicate entries within a role', () => {
    for (const role of Object.keys(NAVIGATION) as (keyof typeof NAVIGATION)[]) {
      const p = paths(role)
      expect(new Set(p).size).toBe(p.length)
    }
  })
})
