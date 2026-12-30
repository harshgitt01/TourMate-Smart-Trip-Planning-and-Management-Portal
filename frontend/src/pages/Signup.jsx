import { Link, useLocation, useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import AuthForm from '../components/AuthForm'
import { logIn } from '../utils/authUtils'

const Signup = () => {
  const navigate = useNavigate()
  const { state } = useLocation()

  const submit = async (values) => {
    const { data } = await api.post('/auth/register', values)
    logIn(data.accessToken)
    navigate(state?.from ?? '/dashboard', { replace: true })
  }

  return (
    <AuthForm
      title="Create an account"
      action="Create account"
      onSubmit={submit}
      footer={<>Already have an account? <Link to="/login" state={state}>Log in</Link></>}
    >
      <div className="pair">
        <label>First name<input name="firstName" autoComplete="given-name" required maxLength="60" /></label>
        <label>Last name<input name="lastName" autoComplete="family-name" required maxLength="60" /></label>
      </div>
      <label>Email<input name="email" type="email" autoComplete="email" required /></label>
      <label>
        Password
        <input name="password" type="password" autoComplete="new-password" required minLength="8" maxLength="72" />
        <small>At least 8 characters</small>
      </label>
    </AuthForm>
  )
}

export default Signup
