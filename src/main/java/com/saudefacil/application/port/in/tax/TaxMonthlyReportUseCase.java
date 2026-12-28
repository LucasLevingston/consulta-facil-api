package com.saudefacil.application.port.in.tax;

import com.saudefacil.api.dto.tax.TaxReportDTO;

public interface TaxMonthlyReportUseCase {
    TaxReportDTO execute(int year, int month);
}
