package cn.cordys.crm.ad.report.dto.request;

import cn.cordys.common.dto.BasePageRequest;
import cn.cordys.common.dto.ExportHeadDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 下游客户报表请求：按订单-下游客户明细维度分页/导出。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "下游客户报表请求")
public class AdDownstreamReportRequest extends BasePageRequest {

    @Schema(description = "订单名称（模糊）")
    private String orderName;

    @Schema(description = "订单编号（模糊）")
    private String orderNo;

    @Schema(description = "付款状态:0未支付/10部分支付/20已支付")
    private Integer mediaPaymentStatus;

    @Schema(description = "下游客户名称（模糊）")
    private String downstreamMediaName;

    @Schema(description = "下游客户类型（字典 media_type，多选）")
    private List<String> mediaTypeList;

    @Schema(description = "下单年份（订单起始投放时间 delivery_start_date 所在年份）")
    private Integer year;

    @Schema(description = "导出列（导出接口使用）")
    private List<ExportHeadDTO> headList;
}
