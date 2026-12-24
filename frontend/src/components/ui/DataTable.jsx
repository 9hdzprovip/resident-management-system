import { Fragment } from "react";

/**
 * Bảng dữ liệu dùng chung. Trên màn hình hẹp mỗi dòng xếp thành khối có nhãn cột (xem ui.css).
 *
 * @param columns  [{ header, cell(row, index), className? }]
 * @param groupOf  tuỳ chọn, trả về tiêu đề nhóm của dòng; dòng liền nhau cùng nhóm nằm chung một mục
 * @param empty    phần tử hiển thị khi không có dòng nào
 */
function DataTable({ caption, columns, rows, rowKey, groupOf, empty }) {
  if (rows.length === 0) return <div className="table-wrap">{empty}</div>;

  return (
    <div className="table-wrap">
      <table className="table">
        <caption className="visually-hidden">{caption}</caption>
        <thead>
          <tr>
            {columns.map((col) => (
              <th key={col.header} scope="col" className={col.className}>
                {col.className === "actions" ? <span className="visually-hidden">{col.header}</span> : col.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, index) => {
            const group = groupOf?.(row);
            const startsGroup = groupOf && (index === 0 || groupOf(rows[index - 1]) !== group);
            return (
              <Fragment key={rowKey(row)}>
                {startsGroup && (
                  <tr className="group-row">
                    <th colSpan={columns.length} scope="colgroup">
                      {group}
                    </th>
                  </tr>
                )}
                <tr>
                  {columns.map((col) => (
                    <td key={col.header} className={col.className} data-label={col.header}>
                      {col.cell(row, index)}
                    </td>
                  ))}
                </tr>
              </Fragment>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default DataTable;
