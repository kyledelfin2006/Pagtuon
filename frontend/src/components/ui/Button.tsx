import type { ButtonHTMLAttributes } from 'react'
import { Link, type LinkProps } from 'react-router'
import './Button.css'

/** Use primary once per screen, for the main thing to do there. */
type Look = { variant?: 'primary' | 'secondary' | 'quiet' }

export function Button({ variant = 'primary', type = 'button', ...props }: Look & Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'className'>) {
  return <button {...props} type={type} className={`btn btn-${variant}`} />
}

/** A link that looks like a button, for actions that open another page. */
export function ButtonLink({ variant = 'primary', ...props }: Look & Omit<LinkProps, 'className'>) {
  return <Link {...props} className={`btn btn-${variant}`} />
}
