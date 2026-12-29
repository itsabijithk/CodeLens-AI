import React from "react";
import type { FlowchartEdge, FlowchartNode } from "../shared/types";

const COLORS: Record<FlowchartNode["type"], string> = {
  start: "#34d399",
  end: "#60a5fa",
  decision: "#fbbf24",
  io: "#a78bfa",
  process: "#22d3ee",
};

export const FlowchartSvg: React.FC<{ nodes: FlowchartNode[]; edges: FlowchartEdge[] }> = ({
  nodes,
  edges,
}) => {
  const rowH = 78;
  const nodeW = 280;
  const nodeH = 44;
  const cx = 200;
  const height = Math.max(1, nodes.length) * rowH + 36;
  const pos = new Map<string, { x: number; y: number }>();
  nodes.forEach((n, i) => pos.set(n.id, { x: cx, y: 24 + i * rowH + nodeH / 2 }));

  return (
    <svg viewBox={`0 0 400 ${height}`} style={{ width: "100%", maxHeight: 540, background: "#090e14", borderRadius: 12, border: "1px solid #263547" }}>
      {edges.map((e, i) => {
        const a = pos.get(e.from);
        const b = pos.get(e.to);
        if (!a || !b) return null;
        if (b.y < a.y) {
          const sx = cx + nodeW / 2 + 24;
          return <path key={i} d={`M ${cx + nodeW / 2} ${a.y} L ${sx} ${a.y} L ${sx} ${b.y} L ${cx + nodeW / 2} ${b.y}`} fill="none" stroke="#fbbf24" strokeWidth="2" />;
        }
        return (
          <g key={i}>
            <line x1={a.x} y1={a.y + nodeH / 2} x2={b.x} y2={b.y - nodeH / 2} stroke="#22d3ee" strokeWidth="2" />
            {e.label && (
              <text x={a.x + 12} y={(a.y + b.y) / 2} fill="#fbbf24" fontSize="11" fontFamily="JetBrains Mono, monospace">
                {e.label}
              </text>
            )}
          </g>
        );
      })}
      {nodes.map((n) => {
        const c = pos.get(n.id)!;
        const accent = COLORS[n.type] || COLORS.process;
        const rx = n.type === "start" || n.type === "end" ? 22 : n.type === "decision" ? 4 : 10;
        return (
          <g key={n.id}>
            <rect x={c.x - nodeW / 2} y={c.y - nodeH / 2} width={nodeW} height={nodeH} rx={rx} fill={`${accent}22`} stroke={accent} strokeWidth="1.5" />
            <text x={c.x} y={c.y + 4} textAnchor="middle" fill="#ebf2f7" fontSize="11" fontFamily="JetBrains Mono, monospace">
              {`${n.type.toUpperCase()}: ${n.label}`.slice(0, 36)}
            </text>
          </g>
        );
      })}
    </svg>
  );
};
