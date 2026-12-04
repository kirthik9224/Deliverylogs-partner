import { ChevronLeft, ChevronRight } from 'lucide-react';

/** Reusable server-backed pagination footer rendered when pages > 0 or items exist. */
export default function PaginationBar({
  page = 0,
  totalPages = 0,
  totalElements = 0,
  onPageChange,
  disabled = false,
}) {
  if (totalPages <= 1) {
    return null;
  }

  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        gap: '10px',
        flexWrap: 'wrap',
        marginTop: '14px',
        paddingTop: '12px',
        borderTop: '1px solid var(--dl-border)',
        fontSize: '0.84rem',
      }}
    >
      <span style={{ color: 'var(--dl-text-muted)' }}>
        Page <strong>{page + 1}</strong> of <strong>{totalPages}</strong> ({totalElements} total)
      </span>
      <div style={{ display: 'flex', gap: '8px' }}>
        <button
          type="button"
          className="dl-btn dl-btn-outline dl-btn-sm"
          disabled={disabled || page <= 0}
          onClick={() => onPageChange(page - 1)}
        >
          <ChevronLeft size={15} /> Previous
        </button>
        <button
          type="button"
          className="dl-btn dl-btn-outline dl-btn-sm"
          disabled={disabled || page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next <ChevronRight size={15} />
        </button>
      </div>
    </div>
  );
}
