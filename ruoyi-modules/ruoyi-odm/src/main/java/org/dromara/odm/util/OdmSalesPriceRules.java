package org.dromara.odm.util;

import org.dromara.common.core.exception.ServiceException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 销售商品构成价、阶梯档位校验与命中。金额一律用 BigDecimal，禁止 double。
 */
public final class OdmSalesPriceRules {
    public static final int AMOUNT_SCALE = 2;
    public static final int PRICE_SCALE = 4;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private OdmSalesPriceRules() {}

    public static BigDecimal lineAmount(BigDecimal quantity, BigDecimal unitPrice) {
        requirePositiveNumber("构成用量", quantity, false);
        requireNonNegative("构成单价", unitPrice);
        return quantity.multiply(unitPrice).setScale(PRICE_SCALE, ROUNDING);
    }

    public static BigDecimal composePrice(List<BigDecimal> lineAmounts) {
        BigDecimal sum = BigDecimal.ZERO;
        if (lineAmounts != null) {
            for (BigDecimal amount : lineAmounts) {
                if (amount != null) {
                    sum = sum.add(amount);
                }
            }
        }
        return sum.setScale(PRICE_SCALE, ROUNDING);
    }

    public static BigDecimal orderLineAmount(BigDecimal orderQty, BigDecimal unitPrice) {
        requirePositiveNumber("订单数量", orderQty, false);
        requireNonNegative("档位单价", unitPrice);
        return orderQty.multiply(unitPrice).setScale(AMOUNT_SCALE, ROUNDING);
    }

    public static void validateMoq(BigDecimal moq) {
        requirePositiveNumber("最小起订量", moq, true);
    }

    /**
     * 档位：至少一档；第一档下限等于 moq；按下限排序后连续、不重叠、不留空隙；
     * 仅最后一档上限可空（表示及以上）；每档下限小于上限；单价不为负。
     */
    public static List<Tier> validateTiers(BigDecimal moq, List<Tier> rawTiers) {
        validateMoq(moq);
        if (rawTiers == null || rawTiers.isEmpty()) {
            throw new ServiceException("至少需要一档阶梯价格");
        }
        List<Tier> tiers = new ArrayList<>(rawTiers);
        for (int i = 0; i < tiers.size(); i++) {
            Tier t = tiers.get(i);
            if (t == null || t.qtyFrom == null) {
                throw new ServiceException("第" + (i + 1) + "档数量下限不能为空");
            }
            requireNonNegative("第" + (i + 1) + "档单价", t.unitPrice);
            if (t.qtyTo != null && t.qtyFrom.compareTo(t.qtyTo) >= 0) {
                throw new ServiceException("第" + (i + 1) + "档数量下限必须小于上限");
            }
        }
        tiers.sort(Comparator.comparing(t -> t.qtyFrom));
        if (tiers.get(0).qtyFrom.compareTo(moq) != 0) {
            throw new ServiceException("第一档数量下限必须等于最小起订量");
        }
        for (int i = 0; i < tiers.size(); i++) {
            Tier t = tiers.get(i);
            boolean last = i == tiers.size() - 1;
            if (last) {
                // 仅最后一档允许 qty_to 为空
            } else if (t.qtyTo == null) {
                throw new ServiceException("仅最后一档数量上限可为空");
            }
            if (!last) {
                Tier next = tiers.get(i + 1);
                if (t.qtyTo.compareTo(next.qtyFrom) != 0) {
                    throw new ServiceException("阶梯价格必须连续且不留空隙、不重叠");
                }
            }
        }
        return tiers;
    }

    /** 左闭右开：qtyFrom &lt;= qty 且（qtyTo 为空或 qty &lt; qtyTo）。低于 moq 拒绝。 */
    public static Tier match(BigDecimal qty, BigDecimal moq, List<Tier> tiers) {
        validateMoq(moq);
        if (qty == null) {
            throw new ServiceException("数量不能为空");
        }
        if (qty.compareTo(moq) < 0) {
            throw new ServiceException("下单数量不能低于最小起订量");
        }
        List<Tier> valid = validateTiers(moq, tiers);
        for (Tier t : valid) {
            if (t.qtyFrom.compareTo(qty) <= 0 && (t.qtyTo == null || qty.compareTo(t.qtyTo) < 0)) {
                return t;
            }
        }
        throw new ServiceException("未匹配到阶梯价格，请检查档位设置");
    }

    private static void requirePositiveNumber(String label, BigDecimal val, boolean allowEqualScaleOnly) {
        if (val == null) {
            throw new ServiceException(label + "不能为空");
        }
        if (val.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(label + "必须大于0");
        }
    }

    private static void requireNonNegative(String label, BigDecimal val) {
        if (val == null) {
            throw new ServiceException(label + "不能为空");
        }
        if (val.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(label + "不能为负");
        }
    }

    public static final class Tier {
        public final BigDecimal qtyFrom;
        public final BigDecimal qtyTo;
        public final BigDecimal unitPrice;

        public Tier(BigDecimal qtyFrom, BigDecimal qtyTo, BigDecimal unitPrice) {
            this.qtyFrom = qtyFrom;
            this.qtyTo = qtyTo;
            this.unitPrice = unitPrice;
        }
    }
}
