import { kiemTraGiaoDich } from "../../../api/thanhToanApi";
import KetQuaThanhToan from "../../../components/KetQuaThanhToan";

function KetQuaThanhToanPage() {
  return (
    <KetQuaThanhToan
      kiemTra={kiemTraGiaoDich}
      duongVe={(giaoDich) => `/admin/thu-phi-ho-khau${giaoDich ? `?dot=${giaoDich.dotThuPhiId}` : ""}`}
      nhanVe="Về trang thu phí"
      loiNhanNopThua="Khoản này đã được nộp trước đó nên bị nộp hai lần. Xem trang Đối soát để hoàn tiền."
      loiNhanCho="Chưa có kết quả. Hệ thống sẽ tự kiểm tra lại, xem trạng thái ở trang Đối soát."
    />
  );
}

export default KetQuaThanhToanPage;
