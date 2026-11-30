// Banderitas: the paper pennants strung above Filipino fiestas.
const COLORS = ['#C62828', '#F2B01E', '#2E7D4F', '#1E5AA8', '#E4568A']

export default function Banderitas({ height = 30, className = '' }) {
  const w = 34
  const id = 'banderitas'
  return (
    <svg aria-hidden="true" width="100%" height={height} className={`block ${className}`}>
      <defs>
        <pattern id={id} width={w * COLORS.length} height={height} patternUnits="userSpaceOnUse">
          <line x1="0" y1="3" x2={w * COLORS.length} y2="3" stroke="#1F3B2D" strokeWidth="2" />
          {COLORS.map((c, i) => (
            <polygon key={c} points={`${i * w + 3},4 ${i * w + w - 3},4 ${i * w + w / 2},${height - 2}`} fill={c} />
          ))}
        </pattern>
      </defs>
      <rect width="100%" height={height} fill={`url(#${id})`} />
    </svg>
  )
}
