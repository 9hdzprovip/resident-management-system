package com.example.quanlydancu.baocao;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class SoThanhChuTest {

    @ParameterizedTest
    @CsvSource({
            "0,             Không đồng",
            "5,             Năm đồng",
            "15,            Mười lăm đồng",
            "21,            Hai mươi mốt đồng",
            "105,           Một trăm linh năm đồng",
            "6000,          Sáu nghìn đồng",
            "126000,        Một trăm hai mươi sáu nghìn đồng",
            "1000001,       Một triệu không trăm linh một đồng",
            "1024500,       Một triệu không trăm hai mươi tư nghìn năm trăm đồng",
            "2000000000,    Hai tỷ đồng",
            "1000000010,    Một tỷ không trăm mười đồng",
            "3015000000000, Ba nghìn không trăm mười lăm tỷ đồng",
    })
    void docDungSoTien(long so, String chu) {
        assertThat(SoThanhChu.dong(so)).isEqualTo(chu);
    }
}
