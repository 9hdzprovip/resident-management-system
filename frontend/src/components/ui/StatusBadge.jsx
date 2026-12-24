import Icon from "./Icon";

/** @param status mục trong các bảng nhãn ở utils/labels.js: { label, icon, tone } */
function StatusBadge({ status }) {
  return (
    <span className={`badge${status.tone ? ` badge-${status.tone}` : ""}`}>
      <Icon name={status.icon} size={14} />
      {status.label}
    </span>
  );
}

export default StatusBadge;
