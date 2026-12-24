package com.example.quanlydancu.enums;

public enum TrangThaiThuPhi {
    CHUA_NOP,
    DA_NOP,
    /** Có nhiều hơn một giao dịch thành công, kế toán cần xử lý phần dư. */
    NOP_THUA,
    /** Khoản bị huỷ, giữ lại để tra cứu và không xuất hiện trong danh sách. */
    DA_HUY;

    public boolean daThu() {
        return this == DA_NOP || this == NOP_THUA;
    }
}
