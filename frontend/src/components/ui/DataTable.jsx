import { Fragment, useRef, useState } from "react";
import { SO_DONG, tongTrang } from "../../utils/phanTrang";
import Pager from "./Pager";

/**
 * Bảng dữ liệu dùng chung. Trên màn hình hẹp mỗi dòng xếp thành khối có nhãn cột (xem ui.css).
 *
 * @param columns  [{ header, cell(row, index), className? }]
 * @param groupOf  tuỳ chọn, trả về tiêu đề nhóm của dòng; dòng liền nhau cùng nhóm nằm chung một mục
 * @param empty    phần tử hiển thị khi không có dòng nào
 * @param resetKey đổi giá trị (từ khoá, bộ lọc) thì về trang 1; tải lại dữ liệu thì giữ nguyên trang
 * @param paging   { page, total, onChange, disabled? } khi máy chủ chia trang và `rows` chỉ là một trang;
 *                 không truyền thì bảng tự chia `rows`
 */
function DataTable({ caption, columns, rows, rowKey, groupOf, empty, resetKey, paging }) {
  const ref = useRef(null);
  const [local, setLocal] = useState({ resetKey, page: 1 });
  if (local.resetKey !== resetKey) setLocal({ resetKey, page: 1 });

  // Xoá bớt dòng ở trang cuối thì lùi về trang còn dữ liệu
  const page = paging?.page ?? Math.min(local.page, tongTrang(rows.length));
  const start = (page - 1) * SO_DONG;
  const visibleRows = paging ? rows : rows.slice(start, start + SO_DONG);

  const goTo = (next) => {
    if (paging) paging.onChange(next);
    else setLocal({ resetKey, page: next });
    // Đang ở cuối bảng thì đưa về đầu bảng để đọc trang mới từ dòng đầu
    if (ref.current.getBoundingClientRect().top < 0) ref.current.scrollIntoView();
  };

  if (rows.length === 0) return <div className="table-wrap">{empty}</div>;

  return (
    <div className="table-wrap" ref={ref}>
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
          {visibleRows.map((row, index) => {
            const group = groupOf?.(row);
            const startsGroup = groupOf && (index === 0 || groupOf(visibleRows[index - 1]) !== group);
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
                      {col.cell(row, start + index)}
                    </td>
                  ))}
                </tr>
              </Fragment>
            );
          })}
        </tbody>
      </table>
      <Pager
        label={caption}
        page={page}
        total={paging?.total ?? rows.length}
        disabled={paging?.disabled}
        onChange={goTo}
      />
    </div>
  );
}

export default DataTable;
