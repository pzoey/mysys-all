package org.dromara.odm.util;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.util.OdmSalesPriceRules.Tier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OdmSalesPriceRulesTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static List<Tier> sampleTiers() {
        return Arrays.asList(
            new Tier(d("100"), d("500"), d("10")),
            new Tier(d("500"), d("1000"), d("9")),
            new Tier(d("1000"), null, d("8"))
        );
    }

    @Test
    void composePriceSumsLineAmounts() {
        assertEquals(d("15.5000"), OdmSalesPriceRules.composePrice(Arrays.asList(d("10.25"), d("5.25"))));
    }

    @Test
    void boundaryQuantitiesHitExpectedTiers() {
        BigDecimal moq = d("100");
        List<Tier> tiers = sampleTiers();
        assertEquals(d("10"), OdmSalesPriceRules.match(d("100"), moq, tiers).unitPrice);
        assertEquals(d("10"), OdmSalesPriceRules.match(d("499.99"), moq, tiers).unitPrice);
        assertEquals(d("9"), OdmSalesPriceRules.match(d("500"), moq, tiers).unitPrice);
        assertEquals(d("9"), OdmSalesPriceRules.match(d("999.99"), moq, tiers).unitPrice);
        assertEquals(d("8"), OdmSalesPriceRules.match(d("1000"), moq, tiers).unitPrice);
        assertEquals(d("8"), OdmSalesPriceRules.match(d("10000"), moq, tiers).unitPrice);
    }

    @Test
    void belowMoqRejected() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> OdmSalesPriceRules.match(d("99.99"), d("100"), sampleTiers()));
        assertEquals("下单数量不能低于最小起订量", ex.getMessage());
    }

    @Test
    void illegalTiersRejected() {
        BigDecimal moq = d("100");
        assertThrows(ServiceException.class, () -> OdmSalesPriceRules.validateTiers(moq, Arrays.asList(
            new Tier(d("100"), d("400"), d("10")),
            new Tier(d("500"), null, d("9"))
        )));
        assertThrows(ServiceException.class, () -> OdmSalesPriceRules.validateTiers(moq, Arrays.asList(
            new Tier(d("100"), d("600"), d("10")),
            new Tier(d("500"), null, d("9"))
        )));
        assertThrows(ServiceException.class, () -> OdmSalesPriceRules.validateTiers(moq, Arrays.asList(
            new Tier(d("80"), d("500"), d("10")),
            new Tier(d("500"), null, d("9"))
        )));
        assertThrows(ServiceException.class, () -> OdmSalesPriceRules.validateTiers(moq, Arrays.asList(
            new Tier(d("100"), null, d("10")),
            new Tier(d("500"), null, d("9"))
        )));
    }

    @Test
    void orderLineAmountUsesScaleTwo() {
        assertEquals(d("4999.90"), OdmSalesPriceRules.orderLineAmount(d("499.99"), d("10")));
    }
}
