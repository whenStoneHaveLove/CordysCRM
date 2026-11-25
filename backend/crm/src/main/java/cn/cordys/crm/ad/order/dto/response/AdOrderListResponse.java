package cn.cordys.crm.ad.order.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 广告订单列表项（M2 pageList 映射）。
 * 字段别名与 mapper XML 中 SELECT 的 AS 保持一致（驼峰属性名）。
 */
@Data
public class AdOrderListResponse {

    @Schema(description = "订单id")
    private String id;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "订单名称")
    private String orderName;

    @Schema(description = "代理订单号")
    private String agentOrderNo;

    @Schema(description = "业务主体id")
    private String businessEntityId;

    @Schema(description = "业务主体名称")
    private String businessEntityName;

    @Schema(description = "上游代理id")
    private String upstreamAgentId;

    @Schema(description = "上游代理名称")
    private String upstreamAgentName;

    @Schema(description = "客户id")
    private String customerId;

    @Schema(description = "客户名称")
    private String customerName;

    @Schema(description = "订单类型:10框架合同/20单笔合同")
    private Integer orderType;

    @Schema(description = "订单类型标签")
    private String orderTypeLabel;

    @Schema(description = "主状态")
    private Integer status;

    @Schema(description = "主状态标签")
    private String statusLabel;

    @Schema(description = "订单金额")
    private BigDecimal totalAmount;

    @Schema(description = "应收金额")
    private BigDecimal receivableAmount;

    @Schema(description = "应付总额")
    private BigDecimal mediaPayableAmount;

    @Schema(description = "实际应付总额(返点后)")
    private BigDecimal actualMediaPayableAmount;

    @Schema(description = "应付返点(应付金额-实际应付)")
    private BigDecimal mediaRebateAmount;

    @Schema(description = "订单收入(实际应收-实际应付)")
    private BigDecimal orderIncomeAmount;

    @Schema(description = "返点金额")
    private BigDecimal rebateAmount;

    @Schema(description = "收款方式:10预收/20账期")
    private Integer receiptMethod;

    @Schema(description = "收款方式标签")
    private String receiptMethodLabel;

    @Schema(description = "账期天数")
    private Integer receiptAccountPeriodDays;

    @Schema(description = "收款截止日期")
    private Date receiptPrepayDeadline;

    @Schema(description = "付款方式:10预付/20后付")
    private Integer paymentMethod;

    @Schema(description = "付款方式标签")
    private String paymentMethodLabel;

    @Schema(description = "投放起始日")
    private Date deliveryStartDate;

    @Schema(description = "投放结束日")
    private Date deliveryEndDate;

    @Schema(description = "下单人")
    private String creatorId;

    @Schema(description = "创建人姓名")
    private String creatorName;

    @Schema(description = "创建时间")
    private Long createTime;

    @Schema(description = "收款状态:0待收/1已收")
    private Integer receiptDone;

    @Schema(description = "付款状态:0待付/1已付")
    private Integer paymentDone;

    @Schema(description = "付款进度:0未付/10部分付/20已付")
    private Integer mediaPaymentStatus;

    @Schema(description = "缺合同标记:0否/1是（LEFT JOIN ad_order_contract 计数）")
    private Integer missingContract;

    @Schema(description = "应收返点比例(%)")
    private BigDecimal receivableRebateRatio;

    @Schema(description = "应付返点比例(%)")
    private BigDecimal payableRebateRatio;
}
