import { useEffect, useRef } from 'react'

const radii = [300, 372, 452, 542, 644, 758, 884, 1000]

export function AuthBackdrop() {
  const layer = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const node = layer.current
    if (!node) return
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)')
    let frame = 0, x = 0, y = 0, targetX = 0, targetY = 0
    const draw = () => {
      x += (targetX - x) * .05
      y += (targetY - y) * .05
      node.style.transform = `translate(${x * -14}px, ${y * -10}px)`
      frame = Math.max(Math.abs(targetX - x), Math.abs(targetY - y)) > .001 ? requestAnimationFrame(draw) : 0
    }
    const move = (event: PointerEvent) => {
      targetX = Math.max(-1, Math.min(1, event.clientX / window.innerWidth * 2 - 1))
      targetY = Math.max(-1, Math.min(1, event.clientY / window.innerHeight * 2 - 1))
      if (!frame) frame = requestAnimationFrame(draw)
    }
    const stop = () => {
      window.removeEventListener('pointermove', move)
      cancelAnimationFrame(frame)
      frame = x = y = targetX = targetY = 0
      node.style.transform = ''
    }
    const configure = () => {
      stop()
      if (!reduced.matches) window.addEventListener('pointermove', move, { passive: true })
    }
    configure()
    reduced.addEventListener('change', configure)
    return () => { stop(); reduced.removeEventListener('change', configure) }
  }, [])

  return <div ref={layer} className="auth-orbits" aria-hidden="true"><svg viewBox="0 0 2000 2000" fill="none">
    <defs><linearGradient id="career-arc" gradientUnits="userSpaceOnUse" x1="300" y1="300" x2="1700" y2="1700"><stop stopColor="#02eeff" /><stop offset=".55" stopColor="#7fa0ff" /><stop offset="1" stopColor="#4b64bf" /></linearGradient></defs>
    {radii.map((radius, i) => <g key={radius}>
      <circle cx="1000" cy="1000" r={radius} stroke="#718cba" strokeOpacity=".18" />
      <circle className="auth-arc" cx="1000" cy="1000" r={radius} pathLength="100" strokeDasharray={`${9 + (i % 3) * 5} ${91 - (i % 3) * 5}`} strokeWidth="2" stroke="url(#career-arc)" style={{ animationDuration: `${38 + i * 12}s`, animationDelay: `${-i * 7.3}s`, animationDirection: i % 2 ? 'reverse' : 'normal' }} />
    </g>)}
    {[0, 1].map(i => <circle key={i} className="auth-wave" cx="1000" cy="1000" r="300" stroke="#86b6db" style={{ animationDelay: `${-i * 4}s` }} />)}
  </svg></div>
}
