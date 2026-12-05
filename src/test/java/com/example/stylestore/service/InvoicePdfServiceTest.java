package com.example.stylestore.service;

import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.OrderItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InvoicePdfService unit tests")
class InvoicePdfServiceTest {

    private final InvoicePdfService invoicePdfService = new InvoicePdfService();

    @Test
    @DisplayName("generateGstInvoice — produces valid non-empty PDF bytes starting with %PDF-")
    void generateGstInvoice_validPdf() {
        CustomerOrder order = new CustomerOrder();
        ReflectionTestUtils.setField(order, "id", 101L);
        order.setCustomerName("Aarav Mehta");
        order.setPhoneNumber("9876543210");
        order.setDeliveryAddress("12 Marine Drive, Mumbai 400001");
        order.setCouponCode("ATELIER10");
        order.setDiscountAmount(new BigDecimal("200.00"));
        order.setTotalAmount(new BigDecimal("1800.00"));

        OrderItem item = new OrderItem();
        item.setProductName("Oxford Shirt");
        item.setSize("M");
        item.setColor("White");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("2000.00"));
        order.addItem(item);

        byte[] pdf = invoicePdfService.generateGstInvoice(order);

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }
}
