function PageHeader({ title, meta, children }) {
  return (
    <header className="page-header">
      <div>
        <h1>{title}</h1>
        {meta && <p>{meta}</p>}
      </div>
      {children && <div className="page-actions">{children}</div>}
    </header>
  );
}

export default PageHeader;
