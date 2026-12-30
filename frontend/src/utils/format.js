const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2, minimumFractionDigits: 0 })
const dates = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })

export const money = (value) => rupees.format(value)
export const date = (value) => dates.format(new Date(value))
export const plural = (n, one, many = `${one}s`) => `${n} ${n === 1 ? one : many}`

/** Tomorrow as YYYY-MM-DD in local time, for date inputs. */
export const tomorrow = () => {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return [d.getFullYear(), d.getMonth() + 1, d.getDate()].map((n) => String(n).padStart(2, '0')).join('-')
}
