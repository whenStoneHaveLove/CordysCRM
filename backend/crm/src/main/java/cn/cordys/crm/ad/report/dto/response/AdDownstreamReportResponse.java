package cn.cordys.crm.ad.report.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 下游客户报表行：订单-下游客户明细维度。
 */
@Data
@Schema(description = "下游客户报表行")
public class AdDownstreamReportResponse {

    @Schema(description = "明细id")
    private String id;

    @Schema(description = "订单id")
    private String orderId;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "付款状态:0未支付/10部分支付/20已支付")
    private Integer mediaPaymentStatus;

    @Schema(description = "累计已付（下游客户维度）")
    private BigDecimal cumulativePaid;

    @Schema(description = "投放时间（订单起始投放时间）")
    private Date deliveryStartDate;

    @Schema(description = "上游代理")
    private String upstreamAgentName;

    @Schema(description = "客户")
    private String customerName;

    @Schema(description = "订单名称")
    private String orderName;

    @Schema(description = "下游客户")
    private String downstreamMediaName;

    @Schema(description = "下游客户类型")
    private String mediaType;

    @Schema(description = "应付金额")
    private BigDecimal payableAmount;

    @Schema(description = "不记返金额")
    private BigDecimal noRebateAmount;

    @Schema(description = "返点方式:10比例/20固定金额")
    private Integer rebateMode;

    @Schema(description = "返点值")
    private BigDecimal rebateValue;

    @Schema(description = "返点金额")
    private BigDecimal rebateAmount;

    @Schema(description = "实际应付")
    private BigDecimal actualPayable;
}
