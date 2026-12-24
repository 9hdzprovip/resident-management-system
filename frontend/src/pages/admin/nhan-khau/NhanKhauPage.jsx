import { Fragment, useState, useEffect, useMemo } from "react";
import {
  getAllNhanKhau,
  createNhanKhau,
  updateNhanKhau,
  deleteNhanKhau,
  searchNhanKhau,
  registerTamTru,
  cancelTamTru,
  registerTamVang,
  cancelTamVang,
  registerKhaiTu,
} from "../../../api/nhanKhauApi";
import { getAllHoKhau, updateHoKhau } from "../../../api/hoKhauApi";
import PersonFields from "../../../components/PersonFields";
import DataTable from "../../../components/ui/DataTable";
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
import { calculateAge, validateCccd } from "../../../utils/cccd";
import { formatDate, formatNumber, todayIso } from "../../../utils/format";
import { RESIDENCY, residencyOf } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";
import "./NhanKhauPage.css";

const EMPTY_FORM = {
  hoTen: "",
  ngaySinh: "",
  gioiTinh: "Nam",
  danToc: "Kinh",
  quocTich: "Việt Nam",
  queQuan: "",
  ngheNghiep: "",
  cmndCccd: "",
  ngayCap: "",
  noiCap: "",
  quanHeChuHo: "Chủ hộ",
  ghiChu: "",
  hoKhauId: "",
};

const EMPTY_ACTION = { ngayBatDau: "", ngayKetThuc: "", lyDo: "" };

const ACTIONS = {
  tamtru: { title: "Đăng ký tạm trú", submit: "Đăng ký tạm trú", done: "Đã đăng ký tạm trú" },
  tamvang: { title: "Đăng ký tạm vắng", submit: "Đăng ký tạm vắng", done: "Đã đăng ký tạm vắng" },
  khaitu: { title: "Khai tử", submit: "Xác nhận khai tử", done: "Đã ghi nhận khai tử" },
};

function NhanKhauPage() {
  const { notify, confirm } = useFeedback();
  const [nhanKhaus, setNhanKhaus] = useState([]);
  const [hoKhaus, setHoKhaus] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [searchTerm, setSearchTerm] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [showActionModal, setShowActionModal] = useState(false);
  const [showDetailModal, setShowDetailModal] = useState(false);
  const [actionType, setActionType] = useState(""); // "tamtru", "tamvang", "khaitu"
  const [selectedNhanKhau, setSelectedNhanKhau] = useState(null);
  const [detailNhanKhau, setDetailNhanKhau] = useState(null);
  const [editingItem, setEditingItem] = useState(null);
  const [formData, setFormData] = useState(EMPTY_FORM);
  const [actionFormData, setActionFormData] = useState(EMPTY_ACTION);
  const [actionError, setActionError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [validationErrors, setValidationErrors] = useState({});
  const [submitError, setSubmitError] = useState("");
  const role = localStorage.getItem("role");

  const age = useMemo(() => calculateAge(formData.ngaySinh), [formData.ngaySinh]);
  const isUnder14 = age !== null && age < 14;

  // Các hộ khẩu đã có chủ hộ (dùng để chặn chọn thêm "Chủ hộ")
  const hoKhauHasChuHo = useMemo(() => {
    const set = new Set();
    nhanKhaus.forEach((nk) => {
      if (nk.quanHeChuHo === "Chủ hộ" && nk.hoKhauId) {
        set.add(Number(nk.hoKhauId));
      }
    });
    return set;
  }, [nhanKhaus]);

  const canEdit = role === "ADMIN" || role === "TOTRUONG";


  useEffect(() => {
    loadHoKhaus();
  }, []);

  useEffect(() => {
    if (searchTerm) {
      const timer = setTimeout(() => {
        handleSearch();
      }, 500);
      return () => clearTimeout(timer);
    } else {
      loadNhanKhaus();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- chỉ tìm lại khi từ khoá đổi
  }, [searchTerm]);

  const loadNhanKhaus = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await getAllNhanKhau();
      setNhanKhaus(data || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách nhân khẩu"));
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

  const handleSearch = async () => {
    if (!searchTerm.trim()) {
      loadNhanKhaus();
      return;
    }
    try {
      setLoading(true);
      setError("");
      const data = await searchNhanKhau(searchTerm);
      setNhanKhaus(data || []);
    } catch {
      setError("Không thể tìm kiếm");
    } finally {
      setLoading(false);
    }
  };

  // Lấy số hộ khẩu từ ID
  const getSoHoKhau = (hoKhauId) => {
    const hoKhau = hoKhaus.find((hk) => hk.id === hoKhauId);
    return hoKhau?.soHoKhau;
  };

  const handleOpenModal = (item = null) => {
    if (item) {
      setEditingItem(item);
      setFormData({
        hoTen: item.hoTen || "",
        ngaySinh: item.ngaySinh ? item.ngaySinh.split("T")[0] : "",
        gioiTinh: item.gioiTinh || "Nam",
        danToc: item.danToc || "Kinh",
        quocTich: item.quocTich || "Việt Nam",
        queQuan: item.queQuan || "",
        ngheNghiep: item.ngheNghiep || "",
        cmndCccd: item.cmndCccd || "",
        ngayCap: item.ngayCap ? item.ngayCap.split("T")[0] : "",
        noiCap: item.noiCap || "",
        quanHeChuHo: item.quanHeChuHo || "Chủ hộ",
        ghiChu: item.ghiChu || "",
        hoKhauId: item.hoKhauId || "",
      });
    } else {
      setEditingItem(null);
      setFormData(EMPTY_FORM);
    }
    setShowModal(true);
  };

  const handleCloseModal = () => {
    setShowModal(false);
    setEditingItem(null);
    setValidationErrors({});
    setSubmitError("");
  };

  // Nếu người được chọn < 14 tuổi, tự xóa dữ liệu CCCD và xóa lỗi liên quan
  useEffect(() => {
    if (!isUnder14) return;
    setFormData((prev) => {
      if (!prev.cmndCccd && !prev.ngayCap && !prev.noiCap) return prev;
      return { ...prev, cmndCccd: "", ngayCap: "", noiCap: "" };
    });
    setValidationErrors((prev) => {
      if (!prev.cmndCccd && !prev.ngayCap && !prev.noiCap) return prev;
      const next = { ...prev };
      delete next.cmndCccd;
      delete next.ngayCap;
      delete next.noiCap;
      return next;
    });
  }, [isUnder14]);

  const handleOpenActionModal = (item, type) => {
    setSelectedNhanKhau(item);
    setActionType(type);
    setActionFormData(EMPTY_ACTION);
    setActionError("");
    setShowActionModal(true);
  };

  const handleCloseActionModal = () => {
    setShowActionModal(false);
    setSelectedNhanKhau(null);
    setActionType("");
  };

  const handleOpenDetailModal = (item) => {
    setDetailNhanKhau(item);
    setShowDetailModal(true);
  };

  const handleCloseDetailModal = () => {
    setShowDetailModal(false);
    setDetailNhanKhau(null);
  };

  const handleEditFromDetail = () => {
    if (!detailNhanKhau) return;
    handleCloseDetailModal();
    handleOpenModal(detailNhanKhau);
  };

  const handleActionFromDetail = (type) => {
    if (!detailNhanKhau) return;
    handleCloseDetailModal();
    handleOpenActionModal(detailNhanKhau, type);
  };

  const handleCancelTamTruFromDetail = () => {
    if (!detailNhanKhau) return;
    handleCloseDetailModal();
    handleCancelTamTru(detailNhanKhau);
  };

  const handleCancelTamVangFromDetail = () => {
    if (!detailNhanKhau) return;
    handleCloseDetailModal();
    handleCancelTamVang(detailNhanKhau);
  };

  const handleDeleteFromDetail = () => {
    if (!detailNhanKhau) return;
    handleCloseDetailModal();
    handleDelete(detailNhanKhau);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!formData.queQuan.trim()) {
      setSubmitError("Vui lòng nhập quê quán");
      return;
    }
    
    // Validate form
    const errors = validateCccd(formData);
    if (Object.keys(errors).length > 0) {
      setValidationErrors(errors);
      setSubmitError("Thông tin chưa hợp lệ, vui lòng kiểm tra các ô báo đỏ.");
      return;
    }
    setValidationErrors({});
    setSubmitError("");
    
    const selectedHoKhauHasChuHo = formData.hoKhauId
      ? hoKhauHasChuHo.has(Number(formData.hoKhauId))
      : false;
    const allowChuHoOption = editingItem?.quanHeChuHo === "Chủ hộ" || !selectedHoKhauHasChuHo;

    if (!allowChuHoOption && formData.quanHeChuHo === "Chủ hộ") {
      setSubmitError("Hộ khẩu này đã có chủ hộ, hãy chọn quan hệ khác.");
      return;
    }

    try {
      setIsSubmitting(true);
      const cleanedCmndCccd = formData.cmndCccd?.trim() || null;
      const cleanedNoiCap = formData.noiCap?.trim() || null;
      const cleanedQueQuan = formData.queQuan.trim();
      const submitData = {
        ...formData,
        cmndCccd: isUnder14 ? null : cleanedCmndCccd,
        noiCap: isUnder14 ? null : cleanedNoiCap,
        queQuan: cleanedQueQuan,
        hoKhauId: Number(formData.hoKhauId),
        ngaySinh: formData.ngaySinh || null,
        ngayCap: isUnder14 ? null : formData.ngayCap || null,
      };
      if (editingItem) {
        // Cập nhật nhân khẩu
        await updateNhanKhau(editingItem.id, submitData);
        
        // Nếu đây là chủ hộ và tên đã thay đổi, cập nhật tên chủ hộ trong hộ khẩu
        if (editingItem.quanHeChuHo === "Chủ hộ" && editingItem.hoTen !== formData.hoTen) {
          try {
            const hoKhau = hoKhaus.find((hk) => hk.id === Number(formData.hoKhauId));
            if (hoKhau) {
              await updateHoKhau(hoKhau.id, {
                ...hoKhau,
                tenChuHo: formData.hoTen,
              });
            }
          } catch (err) {
            console.error("Không thể cập nhật tên chủ hộ:", err);
            notify("Chưa đổi được tên chủ hộ ở hộ khẩu, vui lòng sửa lại ở trang Hộ khẩu", "error");
          }
        }
        
        notify("Đã cập nhật nhân khẩu");
      } else {
        await createNhanKhau(submitData);
        notify("Đã thêm nhân khẩu");
      }
      handleCloseModal();
      handleSearch();
    } catch (err) {
      const errorMsg = apiErrorMessage(err);
      setSubmitError(errorMsg);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleActionSubmit = async (e) => {
    e.preventDefault();
    setActionError("");
    try {
      setIsSubmitting(true);
      if (actionType === "tamtru") {
        await registerTamTru(selectedNhanKhau.id, actionFormData);
      } else if (actionType === "tamvang") {
        await registerTamVang(selectedNhanKhau.id, actionFormData);
      } else if (actionType === "khaitu") {
        await registerKhaiTu(selectedNhanKhau.id, { lyDo: actionFormData.lyDo });
      }
      notify(`${ACTIONS[actionType].done} cho ${selectedNhanKhau.hoTen}`);
      handleCloseActionModal();
      handleSearch();
    } catch (err) {
      setActionError(apiErrorMessage(err));
    } finally {
      setIsSubmitting(false);
    }
  };

  /** Hỏi lại rồi mới gọi API; dùng cho hủy tạm trú, hủy tạm vắng và xóa. */
  const runConfirmed = async (question, request, doneMessage) => {
    if (!(await confirm(question))) return;
    try {
      await request();
      notify(doneMessage);
      handleSearch();
    } catch (err) {
      notify(apiErrorMessage(err), "error");
    }
  };

  const handleCancelTamTru = ({ id, hoTen }) =>
    runConfirmed(
      {
        title: "Hủy đăng ký tạm trú?",
        message: `${hoTen} sẽ không còn ở trạng thái tạm trú.`,
        confirmLabel: "Hủy tạm trú",
      },
      () => cancelTamTru(id),
      "Đã hủy đăng ký tạm trú"
    );

  const handleCancelTamVang = ({ id, hoTen }) =>
    runConfirmed(
      {
        title: "Hủy đăng ký tạm vắng?",
        message: `${hoTen} sẽ được tính lại là đang có mặt trong hộ.`,
        confirmLabel: "Hủy tạm vắng",
      },
      () => cancelTamVang(id),
      "Đã hủy đăng ký tạm vắng"
    );

  const handleDelete = ({ id, hoTen }) =>
    runConfirmed(
      {
        title: "Xóa nhân khẩu?",
        message: `Hồ sơ của ${hoTen} sẽ bị xóa khỏi danh sách và không còn được tính vào hộ.`,
        confirmLabel: "Xóa nhân khẩu",
      },
      () => deleteNhanKhau(id),
      "Đã xóa nhân khẩu"
    );

  const bind = (name) => ({
    value: formData[name],
    onChange: (e) => setFormData({ ...formData, [name]: e.target.value }),
  });

  const bindAction = (name) => ({
    value: actionFormData[name],
    onChange: (e) => setActionFormData({ ...actionFormData, [name]: e.target.value }),
  });

  const handleHoKhauChange = (e) => {
    const value = e.target.value;
    const hasChuHo = value ? hoKhauHasChuHo.has(Number(value)) : false;
    setFormData((prev) => ({
      ...prev,
      hoKhauId: value,
      quanHeChuHo: hasChuHo && prev.quanHeChuHo === "Chủ hộ" ? "Vợ/Chồng" : prev.quanHeChuHo,
    }));
  };

  const statusOf = (nk) => nk.trangThaiHienTai || "THUONG_TRU";
  const visibleNhanKhaus =
    statusFilter === "ALL" ? nhanKhaus : nhanKhaus.filter((nk) => statusOf(nk) === statusFilter);
  const statusOptions = [
    { value: "ALL", label: "Tất cả", count: nhanKhaus.length },
    ...Object.entries(RESIDENCY).map(([value, { label }]) => ({
      value,
      label,
      count: nhanKhaus.filter((nk) => statusOf(nk) === value).length,
    })),
  ];

  const columns = [
    { header: "STT", className: "index", cell: (_, index) => index + 1 },
    { header: "Họ tên", className: "strong", cell: (nk) => nk.hoTen || "-" },
    { header: "Hộ khẩu", cell: (nk) => <HouseholdNumber number={getSoHoKhau(nk.hoKhauId)} /> },
    { header: "Quan hệ", cell: (nk) => nk.quanHeChuHo || "-" },
    { header: "Ngày sinh", className: "nowrap", cell: (nk) => formatDate(nk.ngaySinh) },
    { header: "Giới tính", cell: (nk) => nk.gioiTinh || "-" },
    { header: "Dân tộc", cell: (nk) => nk.danToc || "-" },
    { header: "Quốc tịch", cell: (nk) => nk.quocTich || "-" },
    { header: "Trạng thái", cell: (nk) => <StatusBadge status={residencyOf(nk)} /> },
    {
      header: "Thao tác",
      className: "actions",
      cell: (nk) => (
        <div className="row-actions">
          <button
            type="button"
            className="btn btn-quiet btn-sm"
            onClick={() => handleOpenDetailModal(nk)}
            aria-label={`Chi tiết ${nk.hoTen}`}
          >
            Chi tiết
          </button>
        </div>
      ),
    },
  ];

  const renderDetail = () => {
    const nk = detailNhanKhau;
    const status = statusOf(nk);
    const sections = [
      {
        title: "Thông tin cá nhân",
        facts: [
          ["Giới tính", nk.gioiTinh],
          ["Ngày sinh", formatDate(nk.ngaySinh)],
          ["Quê quán", nk.queQuan],
          ["Dân tộc", nk.danToc],
          ["Quốc tịch", nk.quocTich],
          ["Nghề nghiệp", nk.ngheNghiep],
        ],
      },
      {
        title: "Giấy tờ",
        facts: [
          ["Số CMND/CCCD", nk.cmndCccd],
          ["Ngày cấp", formatDate(nk.ngayCap)],
          ["Nơi cấp", nk.noiCap],
        ],
      },
      {
        title: "Cư trú",
        facts: [
          ["Tạm vắng", nk.tamVangTu && `${formatDate(nk.tamVangTu)} – ${formatDate(nk.tamVangDen)}`],
          ["Tạm trú", nk.tamTruTu && `${formatDate(nk.tamTruTu)} – ${formatDate(nk.tamTruDen)}`],
          ["Ghi chú", nk.ghiChu],
        ],
      },
    ];

    return (
      <Modal title={nk.hoTen || "Chi tiết nhân khẩu"} variant="drawer" closeOnBackdrop onClose={handleCloseDetailModal}>
        <div className="modal-body">
          <div className="person-summary">
            <HouseholdNumber number={getSoHoKhau(nk.hoKhauId)} large />
            <div>
              <strong>{nk.quanHeChuHo || "-"}</strong>
              <StatusBadge status={residencyOf(nk)} />
            </div>
          </div>
          {sections.map(({ title, facts }) => (
            <section key={title} className="person-section">
              <h3 className="section-title">{title}</h3>
              <dl className="facts">
                {facts.map(([label, value]) => (
                  <Fragment key={label}>
                    <dt>{label}</dt>
                    <dd>{value || "-"}</dd>
                  </Fragment>
                ))}
              </dl>
            </section>
          ))}
        </div>
        {canEdit && (
          <div className="modal-footer person-actions">
            <button type="button" className="btn btn-primary" onClick={handleEditFromDetail}>
              Sửa hồ sơ
            </button>
            {status !== "TAM_TRU" ? (
              <button type="button" className="btn btn-secondary" onClick={() => handleActionFromDetail("tamtru")}>
                Đăng ký tạm trú
              </button>
            ) : (
              <button type="button" className="btn btn-secondary" onClick={handleCancelTamTruFromDetail}>
                Hủy tạm trú
              </button>
            )}
            {status !== "TAM_VANG" ? (
              <button type="button" className="btn btn-secondary" onClick={() => handleActionFromDetail("tamvang")}>
                Đăng ký tạm vắng
              </button>
            ) : (
              <button type="button" className="btn btn-secondary" onClick={handleCancelTamVangFromDetail}>
                Hủy tạm vắng
              </button>
            )}
            {status !== "KHAI_TU" && (
              <button
                type="button"
                className="btn btn-danger-quiet"
                onClick={() => handleActionFromDetail("khaitu")}
              >
                Khai tử
              </button>
            )}
            <button type="button" className="btn btn-danger-quiet" onClick={handleDeleteFromDetail}>
              Xóa
            </button>
          </div>
        )}
      </Modal>
    );
  };

  const renderForm = () => {
    const chuHoTaken =
      editingItem?.quanHeChuHo !== "Chủ hộ" && !!formData.hoKhauId && hoKhauHasChuHo.has(Number(formData.hoKhauId));

    return (
      <Modal title={editingItem ? "Sửa nhân khẩu" : "Thêm nhân khẩu"} variant="lg" onClose={handleCloseModal}>
        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            <fieldset className="form-section">
              <legend>Hộ khẩu</legend>
              <div className="form-grid">
                <Field
                  label="Số hộ khẩu"
                  required
                  hint={editingItem ? "Không đổi được hộ khẩu khi sửa hồ sơ" : undefined}
                >
                  {(p) => (
                    <select {...p} value={formData.hoKhauId} onChange={handleHoKhauChange} disabled={!!editingItem}>
                      <option value="">Chọn hộ khẩu</option>
                      {hoKhaus.map((hk) => (
                        <option key={hk.id} value={hk.id}>
                          {hk.soHoKhau} – {hk.tenChuHo}
                        </option>
                      ))}
                    </select>
                  )}
                </Field>
                <Field label="Quan hệ với chủ hộ" hint={chuHoTaken ? "Hộ này đã có chủ hộ" : undefined}>
                  {(p) => (
                    <select {...p} {...bind("quanHeChuHo")}>
                      <option value="Chủ hộ" disabled={chuHoTaken}>
                        Chủ hộ
                      </option>
                      <option value="Vợ/Chồng">Vợ/Chồng</option>
                      <option value="Con">Con</option>
                      <option value="Bố/Mẹ">Bố/Mẹ</option>
                      <option value="Khác">Khác</option>
                    </select>
                  )}
                </Field>
              </div>
            </fieldset>
            <fieldset className="form-section">
              <legend>Thông tin cá nhân</legend>
              <div className="form-grid">
                <Field label="Họ tên" required wide>
                  {(p) => <input {...p} type="text" {...bind("hoTen")} />}
                </Field>
                <PersonFields
                  value={formData}
                  onChange={(patch) => setFormData((prev) => ({ ...prev, ...patch }))}
                  errors={validationErrors}
                  age={age}
                />
                <Field label="Ghi chú" wide>
                  {(p) => <textarea {...p} rows="2" {...bind("ghiChu")} />}
                </Field>
              </div>
            </fieldset>
          </div>
          <ErrorAlert message={submitError} />
          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={handleCloseModal}>
              Hủy
            </button>
            <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
              {isSubmitting ? "Đang lưu..." : editingItem ? "Lưu thay đổi" : "Thêm nhân khẩu"}
            </button>
          </div>
        </form>
      </Modal>
    );
  };

  const renderActionForm = () => {
    const { title, submit } = ACTIONS[actionType];
    const isKhaiTu = actionType === "khaitu";
    return (
      <Modal title={title} onClose={handleCloseActionModal}>
        <form onSubmit={handleActionSubmit}>
          <div className="modal-body">
            <div className="person-summary">
              <HouseholdNumber number={getSoHoKhau(selectedNhanKhau.hoKhauId)} />
              <strong>{selectedNhanKhau.hoTen}</strong>
            </div>
            <div className="form-grid">
              {!isKhaiTu && (
                <>
                  <Field label="Ngày bắt đầu" required>
                    {(p) => <input {...p} type="date" min={todayIso()} {...bindAction("ngayBatDau")} />}
                  </Field>
                  <Field label="Ngày kết thúc" required>
                    {(p) => (
                      <input
                        {...p}
                        type="date"
                        min={actionFormData.ngayBatDau || undefined}
                        {...bindAction("ngayKetThuc")}
                      />
                    )}
                  </Field>
                </>
              )}
              <Field
                label="Lý do"
                required
                wide
                hint={
                  isKhaiTu
                    ? "Sau khi khai tử, người này không còn được tính phí và không chuyển lại trạng thái cũ được."
                    : undefined
                }
              >
                {(p) => <textarea {...p} rows="3" {...bindAction("lyDo")} />}
              </Field>
            </div>
          </div>
          <ErrorAlert message={actionError} />
          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={handleCloseActionModal}>
              Quay lại
            </button>
            <button type="submit" className={`btn ${isKhaiTu ? "btn-danger" : "btn-primary"}`} disabled={isSubmitting}>
              {isSubmitting ? "Đang lưu..." : submit}
            </button>
          </div>
        </form>
      </Modal>
    );
  };

  const firstLoad = loading && nhanKhaus.length === 0 && !searchTerm;

  return (
    <div className="page">
      <PageHeader title="Nhân khẩu" meta={!firstLoad && `${formatNumber(visibleNhanKhaus.length)} người trong danh sách`}>
        <button type="button" className="btn btn-secondary" onClick={handleSearch} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={() => handleOpenModal()}>
            <Icon name="plus" />
            Thêm nhân khẩu
          </button>
        )}
      </PageHeader>

      <ErrorAlert message={error} onRetry={handleSearch} />

      <div className="toolbar">
        <div className="search">
          <Icon name="search" />
          <input
            type="search"
            className="input"
            aria-label="Tìm nhân khẩu theo tên"
            placeholder="Tìm theo họ tên"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>
        <Segmented label="Lọc theo trạng thái" options={statusOptions} value={statusFilter} onChange={setStatusFilter} />
      </div>

      {firstLoad ? (
        <TableSkeleton />
      ) : (
        !(error && nhanKhaus.length === 0) && (
          <DataTable
            caption="Danh sách nhân khẩu"
            columns={columns}
            rows={visibleNhanKhaus}
            rowKey={(nk) => nk.id}
            empty={
              searchTerm || statusFilter !== "ALL" ? (
                <EmptyState title="Không có người nào khớp điều kiện tìm">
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
              ) : (
                <EmptyState icon="users" title="Chưa có nhân khẩu nào">
                  <p>Chủ hộ được thêm cùng lúc khi tạo hộ khẩu. Các thành viên khác thêm tại đây.</p>
                </EmptyState>
              )
            }
          />
        )
      )}

      {showDetailModal && detailNhanKhau && renderDetail()}
      {showModal && renderForm()}
      {showActionModal && selectedNhanKhau && renderActionForm()}
    </div>
  );
}

export default NhanKhauPage;
