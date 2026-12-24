import Icon from "./Icon";

function EmptyState({ icon = "search", title, children }) {
  return (
    <div className="empty">
      <Icon name={icon} size={28} />
      <h2>{title}</h2>
      {children}
    </div>
  );
}

export default EmptyState;
