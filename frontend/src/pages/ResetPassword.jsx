import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { api } from '../api/client'
import AuthForm from '../components/AuthForm'

const ResetPassword = () => {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const token = params.get('token')

  const submit = async ({ newPassword, repeat }) => {
    if (newPassword !== repeat) throw new Error("The passwords don't match.")
    await api.post('/auth/reset-password', { token, newPassword })
    toast.success('Password updated')
    navigate('/login')
  }

  if (!token) {
    return (
      <div className="page form-page">
        <h1>This link isn't complete</h1>
        <p>Open the full link from your email, or <Link to="/forgot-password">request a new one</Link>.</p>
      </div>
    )
  }

  return (
    <AuthForm
      title="Choose a new password"
      action="Update password"
      onSubmit={submit}
      footer={<Link to="/forgot-password">Request a new link</Link>}
    >
      <label>New password<input name="newPassword" type="password" autoComplete="new-password" required minLength="8" maxLength="72" /></label>
      <label>Repeat new password<input name="repeat" type="password" autoComplete="new-password" required /></label>
    </AuthForm>
  )
}

export default ResetPassword
