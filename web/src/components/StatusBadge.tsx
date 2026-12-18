import type { StoneStatus } from "../api/types";
import { statusLabel } from "../lib/format";

export function StatusBadge({ status }: { status: StoneStatus }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{statusLabel[status]}</span>;
}
