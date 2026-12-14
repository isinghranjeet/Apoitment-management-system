export default function LoadingState({ label = 'Loading your care details…', compact = false }) {
  return (
    <div className={`loading-state ${compact ? 'loading-compact' : ''}`} role="status">
      <span className="spinner" />
      <span>{label}</span>
    </div>
  );
}
