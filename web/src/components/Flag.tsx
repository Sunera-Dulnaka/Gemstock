import "flag-icons/css/flag-icons.min.css";

/** A real flag image (not an emoji, which Windows does not show). */
export function Flag({ code, className = "" }: { code?: string; className?: string }) {
  if (!code) return null;
  return <span className={`fi fi-${code.toLowerCase()} flag ${className}`} role="img" aria-label="" />;
}
