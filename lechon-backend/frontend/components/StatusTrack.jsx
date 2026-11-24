import { FLOW, STATUS_LABEL } from '@/lib/format';

/** Order progress rail. Off-path states (declined/expired) are shown as a note instead of a step. */
export default function StatusTrack({ status }) {
  const idx = FLOW.indexOf(status);
  const off = idx === -1;
  return (
    <div>
      <ol className="rail" aria-label="Order progress">
        {FLOW.map((s, i) => (
          <li key={s} className={!off && i < idx ? 'done' : !off && i === idx ? 'now' : ''} aria-current={!off && i === idx ? 'step' : undefined}>
            <span>{STATUS_LABEL[s]}</span>
          </li>
        ))}
      </ol>
      {off && <p className="error">{STATUS_LABEL[status] || status}</p>}
    </div>
  );
}
