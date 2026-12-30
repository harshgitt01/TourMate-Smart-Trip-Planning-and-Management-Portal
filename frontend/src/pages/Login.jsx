import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import AuthForm from '../components/AuthForm'
import { logIn } from '../utils/authUtils'

const Login = () => {
  const navigate = useNavigate()
  const { state } = useLocation()
  const [params] = useSearchParams()

  const submit = async (values) => {
    const { data } = await api.post('/auth/login', values)
    logIn(data.accessToken)
    navigate(state?.from ?? '/dashboard', { replace: true })
  }

  return (
    <AuthForm
      title="Log in"
      action="Log in"
      onSubmit={submit}
      notice={params.has('expired') ? 'Your session has ended. Log in again to continue.' : ''}
      footer={<>New to TourMate? <Link to="/signup" state={state}>Create an account</Link></>}
    >
      <label>Email<input name="email" type="email" autoComplete="email" required /></label>
      <label>Password<input name="password" type="password" autoComplete="current-password" required /></label>
      <p><Link to="/forgot-password">Forgot your password?</Link></p>
    </AuthForm>
  )
}

export default Login
