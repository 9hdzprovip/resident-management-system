import { useState } from "react";
import { nhapHo, tachHo } from "../../../api/hoKhauApi";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import Modal from "../../../components/ui/Modal";
import Segmented from "../../../components/ui/Segmented";
import { CHU_HO, QUAN_HE } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";

/** Lý do một người không tách ra được; rỗng là tách được. Backend kiểm tra lại. */
const lyDoOLai = (nk) => {
  if (nk.quanHeChuHo === CHU_HO) return "Chủ hộ phải ở lại";
  if (nk.trangThaiHienTai === "KHAI_TU") return "Đã khai tử";
  return "";
};

/**
 * Tách một số người ra lập hộ mới, hoặc nhập cả hộ vào hộ khác.
 * onDone nhận câu thông báo sau khi lưu xong.
 */
function TachNhapHoModal({ hoKhau, hoKhaus, onClose, onDone }) {
  const thanhVien = hoKhau.listNhanKhau || [];
  const [kieu, setKieu] = useState(thanhVien.some((nk) => !lyDoOLai(nk)) ? "tach" : "nhap");
  const [soHoKhau, setSoHoKhau] = useState("");
  const [diaChi, setDiaChi] = useState(hoKhau.diaChi || "");
  const [hoDichId, setHoDichId] = useState("");
  const [daChon, setDaChon] = useState([]);
  const [quanHe, setQuanHe] = useState({});
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  const laTach = kieu === "tach";
  const hoDich = hoKhaus.find((hk) => hk.id === Number(hoDichId));
  const nguoiChuyen = laTach ? thanhVien.filter((nk) => daChon.includes(nk.id)) : thanhVien;

  const doiKieu = (value) => {
    setKieu(value);
    setQuanHe({});
    setError("");
  };

  const chonNguoi = (id, checked) => setDaChon((ds) => (checked ? [...ds, id] : ds.filter((x) => x !== id)));

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (saving) return;
    if (laTach && nguoiChuyen.length === 0) {
      setError("Chọn ít nhất một người để tách.");
      return;
    }
    if (laTach && nguoiChuyen.filter((nk) => quanHe[nk.id] === CHU_HO).length !== 1) {
      setError("Hộ mới phải có đúng một chủ hộ.");
      return;
    }
    setError("");
    setSaving(true);
    const ds = nguoiChuyen.map((nk) => ({ nhanKhauId: nk.id, quanHeChuHo: quanHe[nk.id] }));
    try {
      if (laTach) {
        const moi = await tachHo(hoKhau.id, { soHoKhau, diaChi, thanhVien: ds });
        onDone(`Đã tách ${ds.length} người sang hộ ${moi.soHoKhau}`);
      } else {
        const dich = await nhapHo(hoKhau.id, { hoDichId: hoDich.id, thanhVien: ds });
        onDone(`Đã nhập hộ ${hoKhau.soHoKhau} vào hộ ${dich.soHoKhau}`);
      }
    } catch (err) {
      setError(apiErrorMessage(err));
      setSaving(false);
    }
  };

  return (
    <Modal title={`Tách, nhập hộ ${hoKhau.soHoKhau}`} variant="lg" onClose={onClose}>
      <form onSubmit={handleSubmit}>
        <div className="modal-body">
          <Segmented
            label="Việc cần làm"
            options={[
              { value: "tach", label: "Tách ra hộ mới" },
              { value: "nhap", label: "Nhập vào hộ khác" },
            ]}
            value={kieu}
            onChange={doiKieu}
          />

          <fieldset className="form-section split-target">
            <legend>{laTach ? "Hộ mới" : "Hộ nhận"}</legend>
            <div className="form-grid">
              {laTach ? (
                <>
                  <Field label="Số hộ khẩu mới" required>
                    {(p) => (
                      <input {...p} type="text" value={soHoKhau} onChange={(e) => setSoHoKhau(e.target.value)} />
                    )}
                  </Field>
                  <Field label="Địa chỉ" required>
                    {(p) => <input {...p} type="text" value={diaChi} onChange={(e) => setDiaChi(e.target.value)} />}
                  </Field>
                </>
              ) : (
                <Field label="Nhập vào hộ" required wide>
                  {(p) => (
                    <select {...p} value={hoDichId} onChange={(e) => setHoDichId(e.target.value)}>
                      <option value="">Chọn hộ khẩu</option>
                      {hoKhaus
                        .filter((hk) => hk.id !== hoKhau.id)
                        .map((hk) => (
                          <option key={hk.id} value={hk.id}>
                            {hk.soHoKhau} – {hk.tenChuHo}
                          </option>
                        ))}
                    </select>
                  )}
                </Field>
              )}
            </div>
          </fieldset>

          <fieldset className="form-section">
            <legend>{laTach ? "Người chuyển sang hộ mới" : "Quan hệ với chủ hộ nhận"}</legend>
            {thanhVien.length === 0 && <p className="account-note">Hộ này chưa có nhân khẩu nào.</p>}
            <ul className="split-members">
              {thanhVien.map((nk) => {
                const oLai = laTach ? lyDoOLai(nk) : "";
                const chuyen = !laTach || daChon.includes(nk.id);
                return (
                  <li key={nk.id}>
                    {laTach ? (
                      <label>
                        <input
                          type="checkbox"
                          checked={chuyen}
                          disabled={!!oLai}
                          onChange={(e) => chonNguoi(nk.id, e.target.checked)}
                        />
                        <span>
                          <strong>{nk.hoTen}</strong>
                          <small>{oLai || nk.quanHeChuHo || "-"}</small>
                        </span>
                      </label>
                    ) : (
                      <span>
                        <strong>{nk.hoTen}</strong>
                        <small>{nk.quanHeChuHo || "-"}</small>
                      </span>
                    )}
                    {chuyen && (
                      <select
                        className="input"
                        aria-label={`Quan hệ của ${nk.hoTen} với chủ hộ ${laTach ? "mới" : "nhận"}`}
                        required
                        value={quanHe[nk.id] || ""}
                        onChange={(e) => setQuanHe({ ...quanHe, [nk.id]: e.target.value })}
                      >
                        <option value="">Chọn quan hệ</option>
                        {QUAN_HE.filter((q) => laTach || q !== CHU_HO).map((q) => (
                          <option key={q}>{q}</option>
                        ))}
                      </select>
                    )}
                  </li>
                );
              })}
            </ul>
          </fieldset>

          <p className="account-note">
            {laTach
              ? "Khoản thu đã chốt của hộ cũ không đổi. Nếu có đợt đang thu, hộ mới vẫn hiện là chưa nộp, kế toán cần kiểm tra để không thu trùng."
              : `Hộ ${hoKhau.soHoKhau} sẽ được đóng và tài khoản cư dân của hộ mất hiệu lực. Nếu có đợt đang thu mà hộ này đã nộp, kế toán cần kiểm tra để không thu trùng.`}
          </p>
        </div>
        <ErrorAlert message={error} />
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Hủy
          </button>
          <button type="submit" className="btn btn-primary" disabled={saving || thanhVien.length === 0}>
            {saving ? "Đang lưu..." : laTach ? "Tách hộ" : `Nhập và đóng hộ ${hoKhau.soHoKhau}`}
          </button>
        </div>
      </form>
    </Modal>
  );
}

export default TachNhapHoModal;
