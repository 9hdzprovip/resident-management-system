import { useState, useEffect, useMemo } from "react";
import { xuatHoKhau } from "../../../api/baoCaoApi";
import { getAllHoKhau, createHoKhau, updateHoKhau, deleteHoKhau, capTaiKhoanHo } from "../../../api/hoKhauApi";
import { createNhanKhau, getAllNhanKhau, updateNhanKhau } from "../../../api/nhanKhauApi";
import PersonFields from "../../../components/PersonFields";
import DataTable from "../../../components/ui/DataTable";
import DownloadButton from "../../../components/ui/DownloadButton";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Icon from "../../../components/ui/Icon";
import Modal from "../../../components/ui/Modal";
import PageHeader from "../../../components/ui/PageHeader";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { useFeedback } from "../../../components/ui/feedbackContext";
import { calculateAge, validateCccd } from "../../../utils/cccd";
import { formatDate, formatNumber, normalizeText } from "../../../utils/format";
import { apiErrorMessage } from "../../../utils/apiError";
import CapTaiKhoanModal from "./CapTaiKhoanModal";
import NhapExcelModal from "./NhapExcelModal";
import TachNhapHoModal from "./TachNhapHoModal";
import "./HoKhauPage.css";

const EMPTY_FORM = { soHoKhau: "", tenChuHo: "", diaChi: "" };

const EMPTY_CHU_HO = {
  ngaySinh: "",
  gioiTinh: "Nam",
  danToc: "Kinh",
  quocTich: "Việt Nam",
  queQuan: "",
  ngheNghiep: "",
  cmndCccd: "",
  ngayCap: "",
  noiCap: "",
  ghiChu: "",
};

function HoKhauPage() {
  const { notify, confirm } = useFeedback();
  const [hoKhaus, setHoKhaus] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [searchTerm, setSearchTerm] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [editingItem, setEditingItem] = useState(null);
  const [formData, setFormData] = useState(EMPTY_FORM);
  const [chuHoData, setChuHoData] = useState(EMPTY_CHU_HO);
  const [validationErrors, setValidationErrors] = useState({});
  const [submitError, setSubmitError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [taiKhoanMoi, setTaiKhoanMoi] = useState(null);
  const [hoTachNhap, setHoTachNhap] = useState(null);
  const [dangNhapExcel, setDangNhapExcel] = useState(false);
  const role = localStorage.getItem("role");
  const canEdit = role === "ADMIN" || role === "TOTRUONG";

  const chuHoAge = useMemo(() => calculateAge(chuHoData.ngaySinh), [chuHoData.ngaySinh]);
  const chuHoUnder14 = chuHoAge !== null && chuHoAge < 14;

  const visibleHoKhaus = useMemo(() => {
    const keyword = normalizeText(searchTerm);
    if (!keyword) return hoKhaus;
    return hoKhaus.filter((hk) =>
      [hk.soHoKhau, hk.tenChuHo, hk.diaChi].some((text) => normalizeText(text).includes(keyword))
    );
  }, [hoKhaus, searchTerm]);

  useEffect(() => {
    loadHoKhaus();
  }, []);

  const loadHoKhaus = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await getAllHoKhau();
      setHoKhaus(data || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách hộ khẩu"));
    } finally {
      setLoading(false);
    }
  };

  const handleOpenModal = (item = null) => {
    setEditingItem(item);
    setFormData(
      item
        ? { soHoKhau: item.soHoKhau || "", tenChuHo: item.tenChuHo || "", diaChi: item.diaChi || "" }
        : EMPTY_FORM
    );
    setChuHoData(EMPTY_CHU_HO);
    setValidationErrors({});
    setSubmitError("");
    setShowModal(true);
  };

  const handleCloseModal = () => {
    setShowModal(false);
    setEditingItem(null);
  };

  // Dưới 14 tuổi: tự xóa các trường CCCD và xóa lỗi liên quan
  useEffect(() => {
    if (!chuHoUnder14) return;
    setChuHoData((prev) => ({ ...prev, cmndCccd: "", ngayCap: "", noiCap: "" }));
    setValidationErrors({});
  }, [chuHoUnder14]);

  const updateExisting = async () => {
    await updateHoKhau(editingItem.id, formData);

    // Tên chủ hộ đổi thì cập nhật cả nhân khẩu là chủ hộ
    if (editingItem.tenChuHo !== formData.tenChuHo) {
      try {
        const allNhanKhaus = await getAllNhanKhau();
        const chuHo = allNhanKhaus.find((nk) => nk.hoKhauId === editingItem.id && nk.quanHeChuHo === "Chủ hộ");
        if (chuHo) await updateNhanKhau(chuHo.id, { ...chuHo, hoTen: formData.tenChuHo });
      } catch (err) {
        console.error("Không thể cập nhật tên nhân khẩu:", err);
        notify("Đã lưu hộ khẩu nhưng chưa đổi được tên trong hồ sơ nhân khẩu của chủ hộ", "error");
        return;
      }
    }
    notify("Đã cập nhật hộ khẩu");
  };

  /** Tạo hộ rồi tạo nhân khẩu chủ hộ; bước sau lỗi thì xoá hộ vừa tạo. */
  const createWithChuHo = async () => {
    const created = await createHoKhau(formData);
    const hoKhauId = Number(created?.id ?? created?.hoKhauId);
    try {
      if (!hoKhauId) throw new Error("Không xác định được ID hộ khẩu vừa tạo");
      await createNhanKhau({
        ...chuHoData,
        hoTen: formData.tenChuHo,
        hoKhauId,
        quanHeChuHo: "Chủ hộ",
        ngaySinh: chuHoData.ngaySinh || null,
        cmndCccd: chuHoUnder14 ? null : chuHoData.cmndCccd.trim() || null,
        ngayCap: chuHoUnder14 ? null : chuHoData.ngayCap || null,
        noiCap: chuHoUnder14 ? null : chuHoData.noiCap.trim() || null,
        queQuan: chuHoData.queQuan.trim(),
      });
    } catch (err) {
      try {
        if (hoKhauId) await deleteHoKhau(hoKhauId);
      } catch (rollbackErr) {
        console.error("Rollback hộ khẩu thất bại:", rollbackErr);
      }
      throw new Error(
        apiErrorMessage(err, "Không thể thêm nhân khẩu chủ hộ. Hộ khẩu chưa được lưu. Vui lòng thử lại."),
        { cause: err }
      );
    }
    notify("Đã tạo hộ khẩu và chủ hộ");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (isSubmitting) return;
    setSubmitError("");

    if (!editingItem) {
      if (!chuHoData.queQuan.trim()) {
        setSubmitError("Vui lòng nhập quê quán của chủ hộ");
        return;
      }
      const errors = validateCccd(chuHoData);
      setValidationErrors(errors);
      if (Object.keys(errors).length > 0) {
        setSubmitError("Thông tin chủ hộ chưa hợp lệ, vui lòng kiểm tra các ô báo đỏ.");
        return;
      }
    }

    setIsSubmitting(true);
    try {
      await (editingItem ? updateExisting() : createWithChuHo());
      handleCloseModal();
      loadHoKhaus();
    } catch (err) {
      setSubmitError(err.cause ? err.message : apiErrorMessage(err));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (hk) => {
    const members = hk.soThanhVien || 0;
    const accepted = await confirm({
      title: `Xóa hộ khẩu ${hk.soHoKhau}?`,
      message:
        members > 0
          ? `Hộ của ${hk.tenChuHo} và ${members} nhân khẩu trong hộ sẽ bị xóa khỏi danh sách.`
          : `Hộ của ${hk.tenChuHo} sẽ bị xóa khỏi danh sách.`,
      confirmLabel: "Xóa hộ khẩu",
    });
    if (!accepted) return;
    try {
      await deleteHoKhau(hk.id);
      notify("Đã xóa hộ khẩu");
      loadHoKhaus();
    } catch (err) {
      notify(apiErrorMessage(err), "error");
    }
  };

  const handleCapTaiKhoan = async (hk) => {
    const accepted = await confirm({
      title: `Cấp tài khoản cho hộ ${hk.soHoKhau}?`,
      message: `${hk.tenChuHo} sẽ dùng tài khoản này để xem và nộp phí. Nếu hộ đã có tài khoản, mật khẩu đang dùng sẽ mất hiệu lực và được thay bằng mật khẩu tạm mới.`,
      confirmLabel: "Cấp tài khoản",
      cancelLabel: "Hủy",
      danger: false,
    });
    if (!accepted) return;
    try {
      setTaiKhoanMoi(await capTaiKhoanHo(hk.id));
    } catch (err) {
      notify(apiErrorMessage(err), "error");
    }
  };

  const columns = [
    { header: "STT", className: "index", cell: (_, index) => index + 1 },
    { header: "Số hộ khẩu", cell: (hk) => <HouseholdNumber number={hk.soHoKhau} /> },
    { header: "Chủ hộ", className: "strong", cell: (hk) => hk.tenChuHo || "-" },
    { header: "Địa chỉ", cell: (hk) => hk.diaChi || "-" },
    { header: "Thành viên", className: "num", cell: (hk) => hk.soThanhVien || 0 },
    { header: "Ngày tạo", className: "muted nowrap", cell: (hk) => formatDate(hk.ngayTao) },
    canEdit && {
      header: "Thao tác",
      className: "actions",
      cell: (hk) => (
        <div className="row-actions">
          {role === "ADMIN" && (
            <button type="button" className="btn btn-quiet btn-sm" onClick={() => handleCapTaiKhoan(hk)}>
              Cấp tài khoản
            </button>
          )}
          <button type="button" className="btn btn-quiet btn-sm" onClick={() => setHoTachNhap(hk)}>
            Tách, nhập
          </button>
          <button type="button" className="btn btn-quiet btn-sm" onClick={() => handleOpenModal(hk)}>
            Sửa
          </button>
          <button type="button" className="btn btn-danger-quiet btn-sm" onClick={() => handleDelete(hk)}>
            Xóa
          </button>
        </div>
      ),
    },
  ].filter(Boolean);

  const totalMembers = hoKhaus.reduce((sum, hk) => sum + (hk.soThanhVien || 0), 0);
  const firstLoad = loading && hoKhaus.length === 0;

  return (
    <div className="page">
      <PageHeader
        title="Hộ khẩu"
        meta={!firstLoad && `${formatNumber(hoKhaus.length)} hộ, ${formatNumber(totalMembers)} nhân khẩu`}
      >
        <button type="button" className="btn btn-secondary" onClick={loadHoKhaus} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
        <DownloadButton onDownload={xuatHoKhau}>Xuất Excel</DownloadButton>
        {canEdit && (
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setDangNhapExcel(true)}>
              <Icon name="upload" />
              Nhập Excel
            </button>
            <button type="button" className="btn btn-primary" onClick={() => handleOpenModal()}>
              <Icon name="plus" />
              Thêm hộ khẩu
            </button>
          </>
        )}
      </PageHeader>

      <ErrorAlert message={error} onRetry={loadHoKhaus} />

      <div className="toolbar">
        <div className="search">
          <Icon name="search" />
          <input
            type="search"
            className="input"
            aria-label="Tìm hộ khẩu"
            placeholder="Tìm số hộ, chủ hộ hoặc địa chỉ"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>
      </div>

      {firstLoad ? (
        <TableSkeleton />
      ) : (
        !(error && hoKhaus.length === 0) && (
          <DataTable
            caption="Danh sách hộ khẩu"
            columns={columns}
            rows={visibleHoKhaus}
            resetKey={searchTerm}
            rowKey={(hk) => hk.id}
            empty={
              hoKhaus.length === 0 ? (
                <EmptyState icon="home" title="Chưa có hộ khẩu nào">
                  <p>Tạo hộ đầu tiên cùng thông tin chủ hộ, sau đó thêm các thành viên ở trang Nhân khẩu.</p>
                </EmptyState>
              ) : (
                <EmptyState title={`Không có hộ nào khớp “${searchTerm.trim()}”`}>
                  <button type="button" className="btn btn-secondary" onClick={() => setSearchTerm("")}>
                    Xóa từ khóa
                  </button>
                </EmptyState>
              )
            }
          />
        )
      )}

      {dangNhapExcel && (
        <NhapExcelModal
          onClose={() => setDangNhapExcel(false)}
          onDone={(message) => {
            setDangNhapExcel(false);
            notify(message);
            loadHoKhaus();
          }}
        />
      )}

      {hoTachNhap && (
        <TachNhapHoModal
          hoKhau={hoTachNhap}
          hoKhaus={hoKhaus}
          onClose={() => setHoTachNhap(null)}
          onDone={(message) => {
            setHoTachNhap(null);
            notify(message);
            loadHoKhaus();
          }}
        />
      )}

      {taiKhoanMoi && <CapTaiKhoanModal taiKhoan={taiKhoanMoi} onClose={() => setTaiKhoanMoi(null)} />}

      {showModal && (
        <Modal
          title={editingItem ? `Sửa hộ khẩu ${editingItem.soHoKhau}` : "Thêm hộ khẩu"}
          variant={editingItem ? undefined : "lg"}
          onClose={handleCloseModal}
        >
          <form onSubmit={handleSubmit}>
            <div className="modal-body">
              <fieldset className="form-section">
                {!editingItem && <legend>Hộ khẩu</legend>}
                <div className="form-grid">
                  <Field
                    label="Số hộ khẩu"
                    required
                    wide={!!editingItem}
                    hint={editingItem ? "Không đổi được số hộ khẩu sau khi tạo" : undefined}
                  >
                    {(p) => (
                      <input
                        {...p}
                        type="text"
                        value={formData.soHoKhau}
                        onChange={(e) => setFormData({ ...formData, soHoKhau: e.target.value })}
                        disabled={!!editingItem}
                      />
                    )}
                  </Field>
                  <Field label="Họ tên chủ hộ" required wide={!!editingItem}>
                    {(p) => (
                      <input
                        {...p}
                        type="text"
                        value={formData.tenChuHo}
                        onChange={(e) => setFormData({ ...formData, tenChuHo: e.target.value })}
                      />
                    )}
                  </Field>
                  <Field label="Địa chỉ" required wide>
                    {(p) => (
                      <textarea
                        {...p}
                        rows="2"
                        value={formData.diaChi}
                        onChange={(e) => setFormData({ ...formData, diaChi: e.target.value })}
                      />
                    )}
                  </Field>
                </div>
              </fieldset>

              {!editingItem && (
                <fieldset className="form-section">
                  <legend>Thông tin chủ hộ</legend>
                  <div className="form-grid">
                    <PersonFields
                      value={chuHoData}
                      onChange={(patch) => setChuHoData((prev) => ({ ...prev, ...patch }))}
                      errors={validationErrors}
                      age={chuHoAge}
                    />
                    <Field label="Ghi chú" wide>
                      {(p) => (
                        <textarea
                          {...p}
                          rows="2"
                          value={chuHoData.ghiChu}
                          onChange={(e) => setChuHoData({ ...chuHoData, ghiChu: e.target.value })}
                        />
                      )}
                    </Field>
                  </div>
                </fieldset>
              )}
            </div>
            <ErrorAlert message={submitError} />
            <div className="modal-footer">
              <button type="button" className="btn btn-secondary" onClick={handleCloseModal}>
                Hủy
              </button>
              <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
                {isSubmitting ? "Đang lưu..." : editingItem ? "Lưu thay đổi" : "Tạo hộ khẩu"}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

export default HoKhauPage;
