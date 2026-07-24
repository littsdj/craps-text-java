// Pip positions on a 3x3 grid (indices 0..8, left-to-right, top-to-bottom).
const PIP_LAYOUTS = {
  1: [4],
  2: [0, 8],
  3: [0, 4, 8],
  4: [0, 2, 6, 8],
  5: [0, 2, 4, 6, 8],
  6: [0, 2, 3, 5, 6, 8],
}

export default function Die({ value }) {
  const pips = PIP_LAYOUTS[value] ?? []
  return (
    <div className="die" role="img" aria-label={`die showing ${value}`}>
      {Array.from({ length: 9 }, (_, i) => (
        <span key={i} className={pips.includes(i) ? 'pip on' : 'pip'} />
      ))}
    </div>
  )
}
