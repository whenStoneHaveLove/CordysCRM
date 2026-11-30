package cn.cordys.crm.ad.payout.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 付款单详情中的：每下游客户付款返点明细项。
 */
@Data
public class AdPayoutMediaDetailItem {

    @Schema(description = "明细id")
    private String id;

    @Schema(description = "订单-下游客户中间表id")
    private String orderDownstreamMediaId;

    @Schema(description = "下游客户id")
    private String mediaId;

    @Schema(description = "下游客户名称")
    private String mediaName;

    @Schema(description = "应付金额")
    private BigDecimal payableAmount;

    @Schema(description = "不记返金额")
    private BigDecimal noRebateAmount;

    @Schema(description = "返点方式:10-比例/20-固定金额")
    private Integer rebateMode;

    @Schema(description = "返点值")
    private BigDecimal rebateValue;

    @Schema(description = "返点金额")
    private BigDecimal rebateAmount;

    @Schema(description = "实际应付")
    private BigDecimal actualPayable;

    @Schema(description = "本次付款金额")
    private BigDecimal paidAmount;

    @Schema(description = "累计已付金额（该客户所有已付款单据明细之和）")
    private BigDecimal cumulativePaid;

    @Schema(description = "下游客户银行账户id")
    private String accountId;

    @Schema(description = "收款人全称")
    private String payeeName;

    @Schema(description = "开户行")
    private String bankName;

    @Schema(description = "银行账号")
    private String bankAccount;

    @Schema(description = "账户是否停用:0-启用/1-停用")
    private Integer accountDisabled;
}