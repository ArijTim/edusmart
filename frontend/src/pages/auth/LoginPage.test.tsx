import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'

const login = vi.fn()
vi.mock('@/auth/AuthContext', () => ({
  useAuth: () => ({ login, user: null, status: 'anonymous' }),
  homeFor: (role: string) => (role === 'STUDENT' ? '/dashboard' : '/teacher'),
}))

const { LoginPage } = await import('./LoginPage')
const renderPage = () => render(<MemoryRouter><LoginPage /></MemoryRouter>)

describe('LoginPage', () => {
  it('validates the form before calling the API', async () => {
    const user = userEvent.setup()
    renderPage()
    await user.click(screen.getByRole('button', { name: /sign in/i }))
    expect(screen.getByText('Enter a valid e-mail address')).toBeInTheDocument()
    expect(screen.getByText('Enter your password')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
  })

  it('shows a generic message on bad credentials', async () => {
    login.mockRejectedValueOnce({ isAxiosError: true, response: { status: 401, data: { message: 'Invalid credentials' } } })
    const user = userEvent.setup()
    renderPage()
    await user.type(screen.getByLabelText('E-mail'), 'sara@edusmart.dev')
    await user.type(screen.getByLabelText('Password'), 'nope')
    await user.click(screen.getByRole('button', { name: /sign in/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Incorrect e-mail or password.')
    expect(login).toHaveBeenCalledWith('sara@edusmart.dev', 'nope')
  })
})
