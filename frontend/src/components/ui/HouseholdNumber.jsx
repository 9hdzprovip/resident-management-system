/** Số hộ khẩu. `large`: dùng ở đầu hộp thoại và trang kết quả. */
function HouseholdNumber({ number, large = false }) {
  if (!number || number === "-") return <span className="muted">-</span>;
  return <span className={`household-number${large ? " household-number-lg" : ""}`}>{number}</span>;
}

export default HouseholdNumber;
