import Icon from "./Icon";

function ErrorAlert({ message, onRetry }) {
  if (!message) return null;
  return (
    <div className="alert" role="alert">
      <Icon name="alert" />
      <span>{message}</span>
      {onRetry && (
        <button type="button" className="btn btn-secondary btn-sm" onClick={onRetry}>
          Thử lại
        </button>
      )}
    </div>
  );
}

export default ErrorAlert;
