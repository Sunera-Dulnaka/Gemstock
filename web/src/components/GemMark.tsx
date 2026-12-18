/** A faceted gem drawn in the stone's colour, shown when there is no photo yet. */
export function GemMark({ hex = "#1d3b8b", size = 64 }: { hex?: string; size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true" className="gem-mark">
      <path fill={hex} d="M16 8h32l12 16-28 32L4 24z" />
      <path fill="#fff" opacity=".35" d="M16 8l6 16h20l6-16z" />
      <path fill="#fff" opacity=".18" d="M22 24h20L32 56z" />
      <path fill="#000" opacity=".12" d="M4 24h18l10 32zM60 24H42L32 56z" />
      <path fill="none" stroke="#000" strokeOpacity=".18" strokeWidth="1" d="M16 8h32l12 16-28 32L4 24zM4 24h56M22 24l-6-16M42 24l6-16M22 24l10 32 10-32" />
    </svg>
  );
}
