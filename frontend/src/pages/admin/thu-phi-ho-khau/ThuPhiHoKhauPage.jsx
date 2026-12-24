import { useState, useEffect, useMemo } from "react";
import { Link, useSearchParams } from "react-router-dom";
import {
  createThuPhiHoKhau,
  deleteThuPhiHoKhau,
  calculateThuPhi,
  getThuPhiOverview,
  getThuPhiByDot,
} from "../../../api/thuPhiHoKhauApi";
import { taiBienLai, xuatCongNo } from "../../../api/baoCaoApi";
import { getAllHoKhau } from "../../../api/hoKhauApi";
import { getAllDotThuPhi, phatHanhDotThuPhi } from "../../../api/dotThuPhiApi";
import { taoThanhToanOnline } from "../../../api/thanhToanApi";
import DataTable from "../../../components/ui/DataTable";
import DownloadButton from "../../../components/ui/DownloadButton";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Icon from "../../../components/ui/Icon";
import Modal from "../../../components/ui/Modal";
import PageHeader from "../../../components/ui/PageHeader";
import Segmented from "../../../components/ui/Segmented";
import StatusBadge from "../../../components/ui/StatusBadge";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { useFeedback } from "../../../components/ui/feedbackContext";
import { formatDate, formatMoney, formatNumber, formatPercent, normalizeText, todayIso } from "../../../utils/format";
import { FEE_TYPE_LABELS, paymentOf } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";
import { moTrangThanhToan } from "../../../utils/moTrangThanhToan";
import "./ThuPhiHoKhauPage.css";

const EMPTY_FORM = { hoKhauId: "", ngayThu: "", tongPhi: "", ghiChu: "" };

/** NOP_THUA cũng là đã nộp, chỉ còn phần dư cần xử lý. */
const trangThaiNop = (item) => (!item.id && !item.tongPhi ? "KHONG_PHAI_NOP" : item.trangThai);
const isPaid = (item) => item.trangThai !== "CHUA_NOP";

/** Khớp với các giá trị của bộ lọc trạng thái */
const nhomTrangThai = (item) => (isPaid(item) ? "DA_NOP" : trangThaiNop(item));

/** Đợt mở sẵn khi vào trang: đợt đang thu, không có thì đợt bắt đầu gần nhất. */
const pickDefaultDot = (dots) => {
  const today = todayIso();
  const newestFirst = [...dots].sort((a, b) => b.ngayBatDau.localeCompare(a.ngayBatDau));
  return newestFirst.find((d) => d.ngayBatDau <= today && today <= d.ngayKetThuc) ?? newestFirst[0];
};

function ThuPhiHoKhauPage() {
  const { notify, confirm } = useFeedback();
  const [searchParams, setSearchParams] = useSearchParams();
  const [dotThuPhis, setDotThuPhis] = useState([]);
  const [hoKhaus, setHoKhaus] = useState([]);
  const [overview, setOverview] = useState(null);
  const [thuPhiRecords, setThuPhiRecords] = useState([]);
  const [loadedDotId, setLoadedDotId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [searchTerm, setSearchTerm] = useState("");

  const [modalMode, setModalMode] = useState(""); // "collect" | "voluntary" | "detail"
  const [detailItem, setDetailItem] = useState(null);
  const [calculatedData, setCalculatedData] = useState(null);
  const [formData, setFormData] = useState(EMPTY_FORM);
  const [submitError, setSubmitError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const role = localStorage.getItem("role");
  const canEdit = role === "ADMIN" || role === "KETOAN";

  const selectedDot = useMemo(() => {
    const requested = Number(searchParams.get("dot"));
    return dotThuPhis.find((d) => d.id === requested) ?? pickDefaultDot(dotThuPhis);
  }, [dotThuPhis, searchParams]);
  const dotId = selectedDot?.id;
  const isBatBuoc = selectedDot?.loai === "BAT_BUOC";

  useEffect(() => {
    loadDotThuPhis();
    loadHoKhaus();
  }, []);

  useEffect(() => {
    if (!dotId) return;
    setStatusFilter("ALL");
    setSearchTerm("");
    loadDataForDot(dotId);
  }, [dotId]);

  const loadDotThuPhis = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await getAllDotThuPhi();
      setDotThuPhis(data || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách đợt thu phí"));
    } finally {
      setLoading(false);
    }
  };

  const loadHoKhaus = async () => {
    try {
      const data = await getAllHoKhau();
      setHoKhaus(data || []);
    } catch (err) {
      console.error("Không thể tải danh sách hộ khẩu", err);
    }
  };

  const loadDataForDot = async (id) => {
    try {
      setLoading(true);
      setError("");
      const [overviewData, recordsData] = await Promise.all([getThuPhiOverview(id), getThuPhiByDot(id)]);
      setOverview(overviewData);
      setThuPhiRecords(recordsData || []);
      setLoadedDotId(id);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải dữ liệu thu phí"));
    } finally {
      setLoading(false);
    }
  };

  const reload = () => (dotId ? loadDataForDot(dotId) : loadDotThuPhis());

  const isDateInPeriod = (date) => selectedDot.ngayBatDau <= date && date <= selectedDot.ngayKetThuc;

  const getDefaultDate = () => (isDateInPeriod(todayIso()) ? todayIso() : selectedDot.ngayBatDau);

  const periodHint =
    selectedDot && `Trong khoảng ${formatDate(selectedDot.ngayBatDau)} – ${formatDate(selectedDot.ngayKetThuc)}`;

  const openModal = (mode) => {
    setFormData({ ...EMPTY_FORM, ngayThu: getDefaultDate() });
    setSubmitError("");
    setModalMode(mode);
  };

  const handleCloseModal = () => {
    setModalMode("");
    setDetailItem(null);
    setCalculatedData(null);
  };

  const handleOpenCollect = async (item) => {
    try {
      setIsSubmitting(true);
      const calcData = await calculateThuPhi(item.hoKhauId, dotId);
      setCalculatedData({
        hoKhauId: item.hoKhauId,
        soHoKhau: item.soHoKhau,
        tenChuHo: item.tenChuHo,
        soNguoi: calcData.memberCount ?? 0,
        soThang: calcData.soThang ?? 0,
        dinhMuc: calcData.dinhMuc ?? 0,
        tongPhi: calcData.totalFee ?? 0,
      });
      openModal("collect");
    } catch (err) {
      notify(apiErrorMessage(err, "Không thể tính phí cho hộ khẩu này"), "error");
    } finally {
      setIsSubmitting(false);
    }
  };

  /** Chuyển sang trang của cổng thanh toán; trả xong trình duyệt quay về /thanh-toan/ket-qua. */
  const handlePayOnline = async (item) => {
    try {
      setIsSubmitting(true);
      moTrangThanhToan(await taoThanhToanOnline(item.hoKhauId, dotId));
    } catch (err) {
      notify(apiErrorMessage(err, "Không tạo được giao dịch online"), "error");
      setIsSubmitting(false);
    }
  };

  const handlePhatHanh = async () => {
    const accepted = await confirm({
      title: "Phát hành đợt thu?",
      message:
        "Số tiền phải nộp sẽ được chốt cho các hộ chưa có khoản thu trong đợt này. Nhân khẩu thay đổi sau đó không làm đổi số tiền đã chốt.",
      confirmLabel: "Phát hành",
      cancelLabel: "Để sau",
      danger: false,
    });
    if (!accepted) return;
    try {
      setIsSubmitting(true);
      const { soKhoanDaTao } = await phatHanhDotThuPhi(dotId);
      notify(
        soKhoanDaTao > 0
          ? `Đã chốt số tiền cho ${soKhoanDaTao} hộ`
          : "Mọi hộ có nhân khẩu đều đã được chốt số tiền"
      );
      loadDataForDot(dotId);
    } catch (err) {
      notify(apiErrorMessage(err, "Không thể phát hành đợt thu"), "error");
    } finally {
      setIsSubmitting(false);
    }
  };

  /** Hủy khoản đã chốt nhưng chưa nộp để tính lại theo nhân khẩu hiện tại. */
  const handleCancelCharge = async (item) => {
    const accepted = await confirm({
      title: `Hủy khoản đã chốt của hộ ${item.soHoKhau}?`,
      message: `Khoản ${formatMoney(item.tongPhi)} sẽ bị hủy và số tiền được tính lại theo nhân khẩu hiện tại.`,
      confirmLabel: "Hủy khoản",
    });
    if (!accepted) return;
    try {
      await deleteThuPhiHoKhau(item.id);
      notify("Đã hủy khoản đã chốt");
      loadDataForDot(dotId);
    } catch (err) {
      notify(apiErrorMessage(err, "Có lỗi xảy ra khi hủy"), "error");
    }
  };

  const handleOpenDetail = (item) => {
    setDetailItem(item);
    setModalMode("detail");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError("");

    if (!isDateInPeriod(formData.ngayThu)) {
      setSubmitError("Ngày thu phải nằm trong khoảng thời gian của đợt thu phí");
      return;
    }

    const payload = { dotThuPhiId: dotId, ngayThu: formData.ngayThu, ghiChu: formData.ghiChu || "" };
    if (isBatBuoc) {
      // Đợt bắt buộc: backend tự tính, không được gửi tongPhi
      payload.hoKhauId = calculatedData.hoKhauId;
    } else {
      payload.hoKhauId = Number(formData.hoKhauId);
      payload.tongPhi = Number(formData.tongPhi);
      if (!(payload.tongPhi > 0)) {
        setSubmitError("Vui lòng nhập số tiền hợp lệ lớn hơn 0");
        return;
      }
    }

    try {
      setIsSubmitting(true);
      await createThuPhiHoKhau(payload);
      notify(isBatBuoc ? `Đã thu phí hộ ${calculatedData.soHoKhau}` : "Đã thêm khoản thu");
      handleCloseModal();
      loadDataForDot(dotId);
    } catch (err) {
      setSubmitError(apiErrorMessage(err, "Có lỗi xảy ra khi thu phí"));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (item) => {
    const accepted = await confirm({
      title: "Xóa khoản thu?",
      message: `Khoản ${formatMoney(item.tongPhi)} của hộ ${item.soHoKhau} (${item.tenChuHo}) sẽ bị xóa${
        isBatBuoc ? " và hộ trở lại trạng thái chưa nộp" : ""
      }.`,
      confirmLabel: "Xóa khoản thu",
    });
    if (!accepted) return;
    try {
      await deleteThuPhiHoKhau(item.id);
      notify("Đã xóa khoản thu");
      handleCloseModal();
      loadDataForDot(dotId);
    } catch (err) {
      notify(apiErrorMessage(err, "Có lỗi xảy ra khi xóa"), "error");
    }
  };

  const bind = (name) => ({
    value: formData[name],
    onChange: (e) => setFormData({ ...formData, [name]: e.target.value }),
  });

  // ========== ĐỢT BẮT BUỘC ==========

  const renderBatBuoc = () => {
    const households = overview?.households || [];
    const paidCount = overview?.soHoDaNop || 0;
    const unpaidCount = overview?.soHoChuaNop || 0;
    const collected = Number(overview?.tongDaThu || 0);
    const expected = Number(overview?.tongDuKien || 0);

    const keyword = normalizeText(searchTerm);
    const visible = households.filter(
      (hk) =>
        (statusFilter === "ALL" || nhomTrangThai(hk) === statusFilter) &&
        (!keyword || normalizeText(hk.soHoKhau).includes(keyword) || normalizeText(hk.tenChuHo).includes(keyword))
    );

    const columns = [
      { header: "STT", className: "index", cell: (_, index) => index + 1 },
      { header: "Số hộ khẩu", cell: (hk) => <HouseholdNumber number={hk.soHoKhau} /> },
      { header: "Chủ hộ", className: "strong", cell: (hk) => hk.tenChuHo || "-" },
      { header: "Trạng thái", cell: (hk) => <StatusBadge status={paymentOf(trangThaiNop(hk))} /> },
      {
        header: "Phải nộp",
        className: "num nowrap",
        cell: (hk) => (
          <span>
            {formatMoney(hk.tongPhi)}
            {!hk.id && !!hk.tongPhi && <small className="muted"> tạm tính</small>}
            {!hk.id && hk.ghiChu && <small className="fee-note">{hk.ghiChu}</small>}
          </span>
        ),
      },
      { header: "Ngày thu", className: "nowrap", cell: (hk) => formatDate(hk.ngayThu) },
      canEdit && {
        header: "Thao tác",
        className: "actions",
        cell: (hk) => (
          <div className="row-actions">
            {isPaid(hk) ? (
              <>
                <button type="button" className="btn btn-quiet btn-sm" onClick={() => handleOpenDetail(hk)}>
                  Chi tiết
                </button>
                <DownloadButton
                  className="btn btn-quiet btn-sm"
                  icon={false}
                  onDownload={() => taiBienLai(hk.id)}
                  aria-label={`Tải biên lai hộ ${hk.soHoKhau}`}
                >
                  Biên lai
                </DownloadButton>
                <button type="button" className="btn btn-danger-quiet btn-sm" onClick={() => handleDelete(hk)}>
                  Xóa
                </button>
              </>
            ) : (
              trangThaiNop(hk) === "CHUA_NOP" && (
                <>
                  {hk.id && (
                    <button
                      type="button"
                      className="btn btn-danger-quiet btn-sm"
                      onClick={() => handleCancelCharge(hk)}
                      disabled={isSubmitting}
                    >
                      Hủy
                    </button>
                  )}
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => handlePayOnline(hk)}
                    disabled={isSubmitting}
                  >
                    Thu online
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => handleOpenCollect(hk)}
                    disabled={isSubmitting}
                  >
                    Thu phí
                  </button>
                </>
              )
            )}
          </div>
        ),
      },
    ].filter(Boolean);

    return (
      <>
        <section className="collection" aria-label="Tiến độ thu">
          <div className="collection-summary">
            <p className="collection-money">
              <strong>{formatMoney(collected)}</strong> đã thu trên {formatMoney(expected)}
            </p>
            <div
              className="collection-track"
              role="progressbar"
              aria-label="Tỉ lệ tiền đã thu"
              aria-valuenow={expected ? Math.round((collected / expected) * 100) : 0}
              aria-valuemin={0}
              aria-valuemax={100}
            >
              <span style={{ width: `${expected ? Math.min(100, (collected / expected) * 100) : 0}%` }} />
            </div>
            <p>
              {formatPercent(collected, expected)} số tiền, {formatNumber(paidCount)}/{formatNumber(overview?.tongHo)} hộ
              đã nộp
            </p>
          </div>

          {households.length > 0 && (
            <div className="household-grid">
              <p className="household-legend">
                <span className="household-key paid" /> Đã nộp
                <span className="household-key" /> Chưa nộp
                {households.some((hk) => nhomTrangThai(hk) === "KHONG_PHAI_NOP") && (
                  <>
                    <span className="household-key exempt" /> Không phải nộp
                  </>
                )}
              </p>
              <ul>
                {households.map((hk) => (
                  <li key={hk.hoKhauId}>
                    <button
                      type="button"
                      className={{ DA_NOP: "paid", KHONG_PHAI_NOP: "exempt" }[nhomTrangThai(hk)]}
                      onClick={() => {
                        setStatusFilter("ALL");
                        setSearchTerm(hk.soHoKhau);
                      }}
                      aria-label={`Hộ ${hk.soHoKhau}, ${hk.tenChuHo}, ${paymentOf(trangThaiNop(hk)).label}. Tìm hộ này trong bảng`}
                    >
                      {hk.soHoKhau}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </section>

        <div className="toolbar">
          <div className="search">
            <Icon name="search" />
            <input
              type="search"
              className="input"
              aria-label="Tìm hộ trong đợt thu"
              placeholder="Tìm số hộ khẩu hoặc chủ hộ"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>
          <Segmented
            label="Lọc theo trạng thái"
            value={statusFilter}
            onChange={setStatusFilter}
            options={[
              { value: "ALL", label: "Tất cả", count: households.length },
              { value: "CHUA_NOP", label: "Chưa nộp", count: unpaidCount },
              { value: "DA_NOP", label: "Đã nộp", count: paidCount },
            ]}
          />
        </div>

        <DataTable
          caption="Tình hình nộp phí của từng hộ"
          columns={columns}
          rows={visible}
          resetKey={`${dotId} ${statusFilter} ${searchTerm}`}
          rowKey={(hk) => hk.hoKhauId}
          empty={
            households.length === 0 ? (
              <EmptyState icon="home" title="Chưa có hộ khẩu nào để thu">
                <p>Thêm hộ khẩu trước, danh sách hộ cần nộp sẽ tự hiện ở đây.</p>
              </EmptyState>
            ) : (
              <EmptyState title="Không có hộ nào khớp điều kiện tìm">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setSearchTerm("");
                    setStatusFilter("ALL");
                  }}
                >
                  Bỏ tìm kiếm và bộ lọc
                </button>
              </EmptyState>
            )
          }
        />
      </>
    );
  };

  // ========== ĐỢT TỰ NGUYỆN ==========

  const renderTuNguyen = () => {
    const total = thuPhiRecords.reduce((sum, item) => sum + (item.tongPhi || 0), 0);
    const columns = [
      { header: "STT", className: "index", cell: (_, index) => index + 1 },
      { header: "Số hộ khẩu", cell: (item) => <HouseholdNumber number={item.soHoKhau} /> },
      { header: "Chủ hộ", className: "strong", cell: (item) => item.tenChuHo || "-" },
      { header: "Ngày thu", className: "nowrap", cell: (item) => formatDate(item.ngayThu) },
      { header: "Số tiền", className: "num nowrap", cell: (item) => formatMoney(item.tongPhi) },
      { header: "Ghi chú", cell: (item) => item.ghiChu || "-" },
      canEdit && {
        header: "Thao tác",
        className: "actions",
        cell: (item) => (
          <div className="row-actions">
            <DownloadButton
              className="btn btn-quiet btn-sm"
              icon={false}
              onDownload={() => taiBienLai(item.id)}
              aria-label={`Tải biên lai hộ ${item.soHoKhau}`}
            >
              Biên lai
            </DownloadButton>
            <button type="button" className="btn btn-danger-quiet btn-sm" onClick={() => handleDelete(item)}>
              Xóa
            </button>
          </div>
        ),
      },
    ].filter(Boolean);

    return (
      <>
        <section className="collection" aria-label="Kết quả thu">
          <div className="collection-summary">
            <p className="collection-money">
              <strong>{formatMoney(total)}</strong> đã thu
            </p>
            <p>{formatNumber(thuPhiRecords.length)} hộ đóng góp</p>
          </div>
        </section>
        <DataTable
          caption="Các khoản đóng góp tự nguyện"
          columns={columns}
          rows={thuPhiRecords}
          resetKey={dotId}
          rowKey={(item) => item.id}
          empty={
            <EmptyState icon="wallet" title="Chưa có khoản thu nào">
              <p>Khi có hộ đóng góp, ghi lại số tiền bằng nút Thêm khoản thu.</p>
            </EmptyState>
          }
        />
      </>
    );
  };

  // ========== HỘP THOẠI ==========

  const renderEquation = ({ soNguoi, dinhMuc, soThang, tongPhi }) => (
    <p className="equation">
      <span>
        {formatNumber(soNguoi)} người × {formatMoney(dinhMuc)} × {formatNumber(soThang)} tháng =
      </span>
      <strong>{formatMoney(tongPhi)}</strong>
    </p>
  );

  const renderHousehold = ({ soHoKhau, tenChuHo }) => (
    <div className="fee-household">
      <HouseholdNumber number={soHoKhau} large />
      <strong>{tenChuHo}</strong>
    </div>
  );

  const renderDetailModal = () => (
    <Modal title="Chi tiết khoản thu" closeOnBackdrop onClose={handleCloseModal}>
      <div className="modal-body">
        {renderHousehold(detailItem)}
        {renderEquation({ ...detailItem, dinhMuc: selectedDot.dinhMuc })}
        <dl className="facts">
          <dt>Trạng thái</dt>
          <dd>
            <StatusBadge status={paymentOf(detailItem.trangThai)} />
          </dd>
          <dt>Ngày thu</dt>
          <dd>{formatDate(detailItem.ngayThu)}</dd>
          <dt>Ghi chú</dt>
          <dd>{detailItem.ghiChu || "-"}</dd>
        </dl>
      </div>
      <div className="modal-footer">
        <button type="button" className="btn btn-danger-quiet push" onClick={() => handleDelete(detailItem)}>
          Xóa khoản thu
        </button>
        <button type="button" className="btn btn-secondary" data-autofocus onClick={handleCloseModal}>
          Đóng
        </button>
      </div>
    </Modal>
  );

  const renderCollectModal = () => (
    <Modal title={isBatBuoc ? "Thu phí" : "Thêm khoản thu"} onClose={handleCloseModal}>
      <form onSubmit={handleSubmit}>
        <div className="modal-body">
          {isBatBuoc && (
            <>
              {renderHousehold(calculatedData)}
              {renderEquation(calculatedData)}
            </>
          )}
          <div className="form-grid">
            {!isBatBuoc && (
              <Field label="Hộ khẩu" required wide>
                {(p) => (
                  <select {...p} {...bind("hoKhauId")}>
                    <option value="">Chọn hộ khẩu</option>
                    {hoKhaus.map((hk) => (
                      <option key={hk.id} value={hk.id}>
                        {hk.soHoKhau} – {hk.tenChuHo}
                      </option>
                    ))}
                  </select>
                )}
              </Field>
            )}
            <Field label="Ngày thu" required wide={isBatBuoc} hint={periodHint}>
              {(p) => (
                <input
                  {...p}
                  type="date"
                  min={selectedDot.ngayBatDau}
                  max={selectedDot.ngayKetThuc}
                  {...bind("ngayThu")}
                />
              )}
            </Field>
            {!isBatBuoc && (
              <Field label="Số tiền (đồng)" required>
                {(p) => <input {...p} type="number" inputMode="numeric" min="1" step="any" {...bind("tongPhi")} />}
              </Field>
            )}
            <Field label="Ghi chú" wide>
              {(p) => <textarea {...p} rows="2" {...bind("ghiChu")} />}
            </Field>
          </div>
        </div>
        <ErrorAlert message={submitError} />
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={handleCloseModal}>
            Hủy
          </button>
          <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
            {isSubmitting
              ? "Đang lưu..."
              : isBatBuoc
                ? `Xác nhận thu ${formatMoney(calculatedData.tongPhi)}`
                : "Thêm khoản thu"}
          </button>
        </div>
      </form>
    </Modal>
  );

  const hasData = dotId && loadedDotId === dotId;

  return (
    <div className="page">
      <PageHeader title="Thu phí hộ khẩu">
        <button type="button" className="btn btn-secondary" onClick={reload} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
        <DownloadButton onDownload={xuatCongNo}>Xuất công nợ mọi đợt</DownloadButton>
        {canEdit && isBatBuoc && (
          <button type="button" className="btn btn-primary" onClick={handlePhatHanh} disabled={isSubmitting}>
            <Icon name="check" />
            Phát hành đợt thu
          </button>
        )}
        {canEdit && selectedDot && !isBatBuoc && (
          <button type="button" className="btn btn-primary" onClick={() => openModal("voluntary")}>
            <Icon name="plus" />
            Thêm khoản thu
          </button>
        )}
      </PageHeader>

      {selectedDot && (
        <div className="period">
          <Field label="Đợt thu">
            {(p) => (
              <select {...p} value={dotId} onChange={(e) => setSearchParams({ dot: e.target.value })}>
                {dotThuPhis.map((dot) => (
                  <option key={dot.id} value={dot.id}>
                    {dot.tenDot} ({FEE_TYPE_LABELS[dot.loai]})
                  </option>
                ))}
              </select>
            )}
          </Field>
          <p>
            {formatDate(selectedDot.ngayBatDau)} – {formatDate(selectedDot.ngayKetThuc)}
            {isBatBuoc && `, định mức ${formatMoney(selectedDot.dinhMuc)}/người/tháng`}
          </p>
        </div>
      )}

      <ErrorAlert message={error} onRetry={reload} />

      {hasData && (isBatBuoc ? renderBatBuoc() : renderTuNguyen())}
      {!hasData && loading && <TableSkeleton />}
      {!loading && !error && dotThuPhis.length === 0 && (
        <div className="table-wrap">
          <EmptyState icon="calendar" title="Chưa có đợt thu phí nào">
            <p>Cần có đợt thu trước khi ghi nhận tiền của từng hộ.</p>
            <Link className="btn btn-secondary" to="/admin/dot-thu-phi">
              Tới trang Đợt thu phí
            </Link>
          </EmptyState>
        </div>
      )}

      {modalMode === "detail" && renderDetailModal()}
      {(modalMode === "collect" || modalMode === "voluntary") && renderCollectModal()}
    </div>
  );
}

export default ThuPhiHoKhauPage;
