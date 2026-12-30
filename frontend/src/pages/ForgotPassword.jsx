import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import AuthForm from '../components/AuthForm'

const ForgotPassword = () => {
  const [sent, setSent] = useState('')

  const submit = async (values) => {
    const { data } = await api.post('/auth/forgot-password', values)
    setSent(data.message)
  }

  return (
    <AuthForm
      title="Reset your password"
      notice={sent}
      action="Send reset link"
      onSubmit={submit}
      footer={<Link to="/login">Back to log in</Link>}
    >
      <label>Email<input name="email" type="email" autoComplete="email" required /></label>
    </AuthForm>
  )
}

export default ForgotPassword
