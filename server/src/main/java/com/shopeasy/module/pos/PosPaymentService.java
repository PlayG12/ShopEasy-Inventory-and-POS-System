package com.shopeasy.module.pos;

import com.shopeasy.common.BizException;
import com.shopeasy.module.inventory.InventoryService;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.member.Member;
import com.shopeasy.module.member.mapper.MemberMapper;
import com.shopeasy.module.pos.dto.PosCashPaymentRequest;
import com.shopeasy.module.pos.dto.PosCashPaymentResponse;
import com.shopeasy.module.pos.dto.PosMemberPaymentRequest;
import com.shopeasy.module.pos.dto.PosPaymentItem;
import com.shopeasy.module.pos.dto.PosPaymentResponse;
import com.shopeasy.module.product.Product;
import com.shopeasy.module.product.mapper.ProductMapper;
import com.shopeasy.module.sale.SaleOrderItem;
import com.shopeasy.module.sale.SaleOrderService;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PosPaymentService {

    private static final String WALK_IN_CUSTOMER = "散客";

    private final ProductMapper productMapper;
    private final MemberMapper memberMapper;
    private final OperationLogService operationLogService;
    private final SaleOrderService saleOrderService;
    private final InventoryService inventoryService;

    @Transactional
    public PosPaymentResponse pay(PosMemberPaymentRequest request) {
        LoginUser user = CurrentUser.get();
        if (user.storeId() == null) {
            throw new BizException("当前账号未绑定门店");
        }
        Long storeId = user.storeId();

        Member member = memberMapper.selectById(request.getMemberId());
        boolean premium = member != null && "PREMIUM".equals(member.getMemberType());
        if (member == null || (!storeId.equals(member.getStoreId()) && !premium)) {
            throw new BizException("会员不存在或不属于本店");
        }

        PricedItems priced = priceItems(storeId, request.getItems());
        BigDecimal subtotal = priced.subtotal();
        BigDecimal discount = member.getDiscount() == null ? BigDecimal.ONE : member.getDiscount();
        BigDecimal payable = subtotal.multiply(discount).setScale(2, RoundingMode.HALF_UP);

        BigDecimal balanceAmount = nvl(request.getBalanceAmount());
        BigDecimal cashAmount = nvl(request.getCashAmount());
        BigDecimal memberBalance = nvl(member.getBalance());
        BigDecimal cashChange = BigDecimal.ZERO;

        String payType = request.getPayType().toUpperCase(Locale.ROOT);
        switch (payType) {
            case "BALANCE" -> {
                if (balanceAmount.compareTo(payable) != 0 || cashAmount.signum() != 0) {
                    throw new BizException("余额支付金额不正确");
                }
                if (memberBalance.compareTo(payable) < 0) {
                    throw new BizException("会员余额不足");
                }
                cashAmount = BigDecimal.ZERO;
            }
            case "CASH" -> {
                if (balanceAmount.signum() != 0) {
                    throw new BizException("现金支付不能同时使用余额");
                }
                if (cashAmount.compareTo(payable) < 0) {
                    throw new BizException("现金支付金额不足");
                }
                cashChange = cashAmount.subtract(payable);
                balanceAmount = BigDecimal.ZERO;
            }
            case "MIXED" -> {
                if (balanceAmount.signum() <= 0) {
                    throw new BizException("混合支付需填写余额支付金额");
                }
                if (balanceAmount.add(cashAmount).compareTo(payable) != 0) {
                    throw new BizException("余额与现金合计需等于应收金额");
                }
                if (memberBalance.compareTo(balanceAmount) < 0) {
                    throw new BizException("会员余额不足");
                }
            }
            default -> throw new BizException("不支持的支付方式");
        }

        if (balanceAmount.signum() > 0) {
            member.setBalance(memberBalance.subtract(balanceAmount));
            memberMapper.updateById(member);
            memberBalance = member.getBalance();
        }

        String billNo = saleOrderService.createBill(
                storeId,
                member.getId(),
                member.getName(),
                member.getPhone(),
                payType,
                subtotal,
                subtotal.subtract(payable),
                payable,
                balanceAmount,
                cashAmount,
                cashChange,
                priced.items());

        inventoryService.deductForSale(billNo, priced.items());

        operationLogService.recordCurrent(
                storeId,
                "收银台",
                "会员支付",
                "会员「" + member.getName() + "」，应收 ¥" + payable.toPlainString()
                        + "，余额 ¥" + balanceAmount.toPlainString()
                        + "，现金 ¥" + cashAmount.toPlainString()
                        + (cashChange.signum() > 0 ? "，找零 ¥" + cashChange.toPlainString() : "")
                        + "，账单 " + billNo);

        return new PosPaymentResponse(
                subtotal,
                discount,
                payable,
                balanceAmount,
                cashAmount,
                cashChange,
                memberBalance,
                billNo);
    }

    @Transactional
    public PosCashPaymentResponse payCash(PosCashPaymentRequest request) {
        LoginUser user = CurrentUser.get();
        if (user.storeId() == null) {
            throw new BizException("当前账号未绑定门店");
        }
        Long storeId = user.storeId();

        PricedItems priced = priceItems(storeId, request.getItems());
        BigDecimal subtotal = priced.subtotal();
        BigDecimal cashAmount = nvl(request.getCashAmount());
        if (cashAmount.compareTo(subtotal) < 0) {
            throw new BizException("现金支付金额不足");
        }
        BigDecimal cashChange = cashAmount.subtract(subtotal);

        String billNo = saleOrderService.createBill(
                storeId,
                null,
                WALK_IN_CUSTOMER,
                null,
                "CASH",
                subtotal,
                BigDecimal.ZERO,
                subtotal,
                BigDecimal.ZERO,
                cashAmount,
                cashChange,
                priced.items());

        inventoryService.deductForSale(billNo, priced.items());

        operationLogService.recordCurrent(
                storeId,
                "收银台",
                "普通结算",
                "应收 ¥" + subtotal.toPlainString()
                        + "，现金 ¥" + cashAmount.toPlainString()
                        + (cashChange.signum() > 0 ? "，找零 ¥" + cashChange.toPlainString() : "")
                        + "，账单 " + billNo);

        return new PosCashPaymentResponse(subtotal, subtotal, cashAmount, cashChange, billNo);
    }

    /**
     * 校验商品并生成账单明细，同时汇总商品总额。
     */
    private PricedItems priceItems(Long storeId, List<PosPaymentItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        List<SaleOrderItem> lines = new ArrayList<>();
        for (PosPaymentItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            if (product == null || !storeId.equals(product.getStoreId())
                    || product.getStatus() == null || product.getStatus() != 1) {
                throw new BizException("商品不存在或已下架");
            }
            if (product.getStock() == null || product.getStock() < item.getQuantity()) {
                throw new BizException("商品「" + product.getName() + "」库存不足");
            }
            BigDecimal amount = product.getSalePrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(amount);

            SaleOrderItem line = new SaleOrderItem();
            line.setProductId(product.getId());
            line.setSku(product.getSku());
            line.setProductName(product.getName());
            line.setUnit(product.getUnit());
            line.setQuantity(item.getQuantity());
            line.setUnitPrice(product.getSalePrice());
            line.setPurchasePrice(product.getPurchasePrice());
            line.setAmount(amount);
            lines.add(line);
        }
        return new PricedItems(subtotal.setScale(2, RoundingMode.HALF_UP), lines);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record PricedItems(BigDecimal subtotal, List<SaleOrderItem> items) {
    }
}
