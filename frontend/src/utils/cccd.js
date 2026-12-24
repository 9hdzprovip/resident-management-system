/** Tính tuổi từ ngày sinh (yyyy-MM-dd) */
export const calculateAge = (dateStr, today = new Date()) => {
  const birth = parseDate(dateStr);
  if (!birth) return null;
  let age = today.getFullYear() - birth.getFullYear();
  const m = today.getMonth() - birth.getMonth();
  if (m < 0 || (m === 0 && today.getDate() < birth.getDate())) {
    age -= 1;
  }
  return age;
};

export const parseDate = (dateStr) => {
  if (!dateStr) return null;
  const d = new Date(`${dateStr}T00:00:00`);
  return Number.isNaN(d.getTime()) ? null : d;
};

/**
 * Kiểm tra CCCD theo tuổi, khớp với NhanKhauService.validateCccdByAge ở backend:
 * dưới 14 tuổi phải để trống, từ 14 tuổi phải có đủ số, ngày cấp, nơi cấp.
 * @returns {Object} lỗi theo tên trường, rỗng nếu hợp lệ
 */
export const validateCccd = ({ ngaySinh, cmndCccd, ngayCap, noiCap }, today = new Date()) => {
  const errors = {};
  const birthDate = parseDate(ngaySinh);
  if (!birthDate) {
    errors.ngaySinh = "Ngày sinh không hợp lệ";
    return errors;
  }

  if (calculateAge(ngaySinh, today) < 14) {
    if (cmndCccd?.trim() || ngayCap || noiCap?.trim()) {
      const msg = "Người dưới 14 tuổi không được nhập thông tin CMND/CCCD";
      errors.cmndCccd = msg;
      errors.ngayCap = msg;
      errors.noiCap = msg;
    }
    return errors;
  }

  if (!cmndCccd?.trim()) {
    errors.cmndCccd = "Người từ 14 tuổi trở lên phải nhập CMND/CCCD";
  } else if (!/^\d{12}$/.test(cmndCccd)) {
    errors.cmndCccd = "CMND/CCCD phải gồm 12 chữ số";
  }

  const issuanceDate = parseDate(ngayCap);
  if (!ngayCap) {
    errors.ngayCap = "Người từ 14 tuổi trở lên phải nhập ngày cấp";
  } else if (!issuanceDate) {
    errors.ngayCap = "Ngày cấp không hợp lệ";
  } else {
    const minIssuance = new Date(birthDate);
    minIssuance.setFullYear(minIssuance.getFullYear() + 14);
    if (issuanceDate < minIssuance) {
      errors.ngayCap = `Ngày cấp phải sau ngày sinh ít nhất 14 năm (từ ${minIssuance.toLocaleDateString("vi-VN")})`;
    } else if (issuanceDate > today) {
      errors.ngayCap = "Ngày cấp không được lớn hơn hôm nay";
    }
  }

  if (!noiCap?.trim()) {
    errors.noiCap = "Người từ 14 tuổi trở lên phải nhập nơi cấp";
  }
  return errors;
};
