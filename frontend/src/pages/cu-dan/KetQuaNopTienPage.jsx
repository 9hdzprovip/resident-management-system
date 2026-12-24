import { kiemTraGiaoDichCuaToi } from "../../api/cuDanApi";
import KetQuaThanhToan from "../../components/KetQuaThanhToan";

function KetQuaNopTienPage() {
  return (
    <KetQuaThanhToan
      kiemTra={kiemTraGiaoDichCuaToi}
      duongVe={() => "/cu-dan"}
      nhanVe="Về trang chính"
      loiNhanNopThua="Khoản này đã được nộp trước đó nên bị nộp hai lần. Vui lòng liên hệ kế toán để nhận lại phần thừa."
      loiNhanCho="Chưa có kết quả. Nếu đã bị trừ tiền, bạn đừng nộp lại: khoản này sẽ tự chuyển sang Đã nộp khi ngân hàng xác nhận."
    />
  );
}

export default KetQuaNopTienPage;
