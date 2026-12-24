import { useRef, useState } from "react";
import { TOI_DA_BYTE, kiemTraFileNhap, nhapFile, taiFileMau } from "../../../api/nhapLieuApi";
import DataTable from "../../../components/ui/DataTable";
import DownloadButton from "../../../components/ui/DownloadButton";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Modal from "../../../components/ui/Modal";
import { apiErrorMessage } from "../../../utils/apiError";
import { formatNumber } from "../../../utils/format";

const COT_LOI = [
  { header: "Sheet", className: "nowrap", cell: (l) => l.sheet },
  { header: "Dòng", className: "num", cell: (l) => l.dong },
  { header: "Cột", className: "nowrap", cell: (l) => l.cot || "-" },
  { header: "Lỗi", cell: (l) => l.noiDung },
];

const COT_HO = [
  { header: "Số hộ khẩu", cell: (h) => <HouseholdNumber number={h.soHoKhau} /> },
  { header: "Chủ hộ", className: "strong", cell: (h) => h.tenChuHo },
  { header: "Địa chỉ", cell: (h) => h.diaChi },
  { header: "Thêm", className: "num nowrap", cell: (h) => `${h.soNguoi} người${h.daCo ? " vào hộ đã có" : ""}` },
];

const moTa = ({ soHoMoi, soNguoi }) =>
  [soHoMoi > 0 && `${formatNumber(soHoMoi)} hộ mới`, `${formatNumber(soNguoi)} nhân khẩu`].filter(Boolean).join(", ");

/** Chọn file → backend đọc thử và chỉ ra ô sai → nhập. onDone nhận câu thông báo sau khi nhập xong. */
function NhapExcelModal({ onClose, onDone }) {
  const [file, setFile] = useState(null);
  const [ketQua, setKetQua] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState("");
  const lanChon = useRef(0); // chọn file khác khi đang kiểm tra thì bỏ kết quả của file trước

  const handleChon = async (e) => {
    const chon = e.target.files[0];
    if (!chon) return;
    const lan = ++lanChon.current;
    setFile(chon);
    setKetQua(null);
    setError("");
    if (chon.size > TOI_DA_BYTE) {
      setBusy("");
      setError("File quá lớn, chỉ nhận tối đa 1 MB. Vui lòng chia nhỏ file.");
      return;
    }
    setBusy("kiem-tra");
    try {
      const kq = await kiemTraFileNhap(chon);
      if (lan === lanChon.current) setKetQua(kq);
    } catch (err) {
      if (lan === lanChon.current) setError(apiErrorMessage(err, "Không kiểm tra được file. Vui lòng chọn lại file."));
    } finally {
      if (lan === lanChon.current) setBusy("");
    }
  };

  const handleNhap = async (e) => {
    e.preventDefault();
    setError("");
    setBusy("nhap");
    try {
      onDone(`Đã nhập ${moTa(await nhapFile(file))}`);
    } catch (err) {
      setKetQua(null);
      setError(apiErrorMessage(err, "Chưa nhập được. Nếu vừa sửa file, vui lòng chọn lại file."));
      setBusy("");
    }
  };

  const loi = ketQua?.loi ?? [];

  return (
    <Modal title="Nhập hộ khẩu từ Excel" variant="lg" onClose={onClose}>
      <form onSubmit={handleNhap}>
        <div className="modal-body import-body">
          <p>Điền theo file mẫu. File được kiểm tra trước, chưa có gì được lưu cho tới khi bạn bấm Nhập.</p>
          <DownloadButton onDownload={taiFileMau}>Tải file mẫu</DownloadButton>
          <Field label="File Excel" hint={file ? `Đang xem: ${file.name}` : "File .xlsx, tối đa 1 MB"}>
            {(p) => (
              <input
                {...p}
                type="file"
                accept=".xlsx"
                disabled={busy === "nhap"}
                // Xoá lựa chọn cũ để chọn lại đúng file vừa sửa vẫn được kiểm tra lại
                onClick={(e) => (e.target.value = "")}
                onChange={handleChon}
              />
            )}
          </Field>

          <div className="import-result" aria-live="polite">
            {busy === "kiem-tra" && <p>Đang kiểm tra file...</p>}
            {loi.length > 0 && (
              <>
                <h3 className="section-title">
                  {loi.length >= 200 ? "Ít nhất 200" : loi.length} chỗ cần sửa trong file
                </h3>
                <DataTable
                  caption="Các lỗi trong file"
                  columns={COT_LOI}
                  rows={loi}
                  rowKey={(l) => `${l.sheet}-${l.dong}-${l.cot}-${l.noiDung}`}
                />
              </>
            )}
            {ketQua && loi.length === 0 && (
              <>
                <h3 className="section-title">File hợp lệ: {moTa(ketQua)}</h3>
                <DataTable caption="Các hộ sẽ nhập" columns={COT_HO} rows={ketQua.ho} rowKey={(h) => h.soHoKhau} />
              </>
            )}
          </div>
        </div>
        <ErrorAlert message={error} />
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Hủy
          </button>
          <button type="submit" className="btn btn-primary" disabled={!ketQua || loi.length > 0 || busy !== ""}>
            {busy === "nhap" ? "Đang nhập..." : ketQua && loi.length === 0 ? `Nhập ${moTa(ketQua)}` : "Nhập"}
          </button>
        </div>
      </form>
    </Modal>
  );
}

export default NhapExcelModal;
