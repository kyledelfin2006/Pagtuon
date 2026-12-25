import type { Option } from '../api/types'

type Props = {
  options: Option[]
  name: string
  value: string | null
  onChange: (id: string) => void
}

export function ChoiceInput({ options, name, value, onChange }: Props) {
  return (
    <div className="choices">
      {options.map((option) => (
        <label key={option.id}>
          <input
            type="radio"
            name={name}
            value={option.id}
            checked={value === option.id}
            onChange={() => onChange(option.id)}
          />
          <span>{option.text}</span>
        </label>
      ))}
    </div>
  )
}
