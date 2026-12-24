import Field from "./ui/Field";

/**
 * Các ô thông tin cá nhân và giấy tờ, dùng chung cho form nhân khẩu và chủ hộ mới.
 * Quy tắc CCCD theo tuổi nằm ở utils/cccd.js.
 */
function PersonFields({ value, onChange, errors, age }) {
  const under14 = age !== null && age < 14;
  const needsIdCard = age !== null && !under14;
  const bind = (name) => ({
    value: value[name],
    onChange: (e) => onChange({ [name]: e.target.value }),
  });

  return (
    <>
      <Field label="Ngày sinh" required error={errors.ngaySinh}>
        {(p) => <input {...p} type="date" {...bind("ngaySinh")} />}
      </Field>
      <Field label="Giới tính" required>
        {(p) => (
          <select {...p} {...bind("gioiTinh")}>
            <option value="Nam">Nam</option>
            <option value="Nữ">Nữ</option>
            <option value="Khác">Khác</option>
          </select>
        )}
      </Field>
      <Field label="Dân tộc" required>
        {(p) => <input {...p} type="text" {...bind("danToc")} />}
      </Field>
      <Field label="Quốc tịch" required>
        {(p) => <input {...p} type="text" {...bind("quocTich")} />}
      </Field>
      <Field label="Quê quán" required>
        {(p) => <input {...p} type="text" {...bind("queQuan")} />}
      </Field>
      <Field label="Nghề nghiệp">{(p) => <input {...p} type="text" {...bind("ngheNghiep")} />}</Field>

      <Field
        label="Số CMND/CCCD"
        required={needsIdCard}
        error={errors.cmndCccd}
        hint={under14 ? "Dưới 14 tuổi không cần nhập giấy tờ" : "Gồm 12 chữ số, bắt buộc từ 14 tuổi"}
        wide
      >
        {(p) => <input {...p} type="text" inputMode="numeric" disabled={under14} {...bind("cmndCccd")} />}
      </Field>
      <Field label="Ngày cấp" required={needsIdCard} error={errors.ngayCap}>
        {(p) => <input {...p} type="date" disabled={under14} {...bind("ngayCap")} />}
      </Field>
      <Field label="Nơi cấp" required={needsIdCard} error={errors.noiCap}>
        {(p) => <input {...p} type="text" disabled={under14} {...bind("noiCap")} />}
      </Field>
    </>
  );
}

export default PersonFields;
