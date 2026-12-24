function TableSkeleton({ rows = 8 }) {
  return (
    <div className="skeleton" role="status" aria-label="Đang tải">
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} />
      ))}
    </div>
  );
}

export default TableSkeleton;
