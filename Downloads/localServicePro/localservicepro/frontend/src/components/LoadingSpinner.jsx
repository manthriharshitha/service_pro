export default function LoadingSpinner({ message = 'Loading…' }) {
  return (
    <div className="loading-wrap fade-in">
      <div className="spinner" />
      <p className="muted-text">{message}</p>
    </div>
  );
}
