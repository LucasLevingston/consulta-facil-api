package com.consultafacil.application.service.billing;

import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.Invoice;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListMyInvoicesServiceTest {

    private final InvoiceRepositoryPort invoiceRepository = mock(InvoiceRepositoryPort.class);
    private final ListMyInvoicesService service = new ListMyInvoicesService(invoiceRepository, new InvoiceMapper());

    @Test
    void execute_returnsOnlyThePayerInvoices() {
        Invoice invoice = Invoice.builder()
                .id("inv-1").invoiceNumber("INV-1")
                .payment(BillingPayment.builder().id("pay-1").build())
                .build();
        when(invoiceRepository.findByPayerId("u-1")).thenReturn(List.of(invoice));

        assertThat(service.execute("u-1")).singleElement()
                .satisfies(dto -> assertThat(dto.getPaymentId()).isEqualTo("pay-1"));
    }
}
