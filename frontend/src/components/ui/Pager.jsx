import { formatNumber } from "../../utils/format";
import { SO_DONG, cacSoTrang, tongTrang } from "../../utils/phanTrang";
import Icon from "./Icon";

/** Thanh chuyển trang. Không hiện khi chỉ có một trang. */
function Pager({ label, page, total, disabled = false, onChange }) {
  const pages = tongTrang(total);
  if (pages === 1) return null;
  const from = (page - 1) * SO_DONG + 1;

  return (
    <nav className="pager" aria-label={`Chuyển trang: ${label}`}>
      <p aria-live="polite">
        {formatNumber(from)}–{formatNumber(Math.min(from + SO_DONG - 1, total))} trên {formatNumber(total)}
      </p>
      <div>
        <button
          type="button"
          className="icon-btn pager-prev"
          aria-label="Trang trước"
          disabled={disabled || page === 1}
          onClick={() => onChange(page - 1)}
        >
          <Icon name="next" />
        </button>
        {cacSoTrang(page, pages).map((so, i) =>
          so === 0 ? (
            <span key={`bo-${i}`} aria-hidden="true">
              …
            </span>
          ) : (
            <button
              key={so}
              type="button"
              className="pager-number"
              aria-label={`Trang ${so}`}
              aria-current={so === page ? "page" : undefined}
              disabled={disabled}
              onClick={() => so !== page && onChange(so)}
            >
              {so}
            </button>
          )
        )}
        <span className="pager-compact">
          Trang {page}/{pages}
        </span>
        <button
          type="button"
          className="icon-btn"
          aria-label="Trang sau"
          disabled={disabled || page === pages}
          onClick={() => onChange(page + 1)}
        >
          <Icon name="next" />
        </button>
      </div>
    </nav>
  );
}

export default Pager;
